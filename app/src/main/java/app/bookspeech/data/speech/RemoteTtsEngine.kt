package app.bookspeech.data.speech

import app.bookspeech.domain.error.AppException
import app.bookspeech.domain.error.ErrorCode
import app.bookspeech.data.repository.SettingsStore
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/** Receives 16-bit mono PCM at [RemoteTtsEngine.SAMPLE_RATE] as the server sends it. Return false to stop. */
fun interface PcmSink {
    fun onPcm(pcm: ByteArray, count: Int): Boolean
}

/**
 * A remote OpenAI-compatible text-to-speech engine.
 *
 * It speaks one passage at a time from the speech worker thread. The request is a plain
 * HTTP POST to `{baseUrl}/audio/speech`; the response body is raw PCM, which is streamed
 * straight into the player so a long paragraph can start before the whole file arrives.
 */
@Singleton
class RemoteTtsEngine @Inject constructor(
    private val settings: SettingsStore,
) {
    @Volatile private var active: HttpURLConnection? = null
    @Volatile private var carryByte: Byte = 0

    /** True when finished, false when cancelled. Throws when the reader has to be told something. */
    fun synthesize(text: String, model: String, voice: String, sink: PcmSink): Boolean {
        // The settings are flows; this runs on the dedicated speech worker, so a quick
        // blocking read of the current value is safe and keeps synthesize() non-suspending.
        val baseUrl = runBlocking { settings.ttsBaseUrl.first() }
        if (baseUrl.isNullOrBlank()) throw AppException(ErrorCode.TTS_SERVER_MISSING)
        val connection = open(baseUrl, model, voice, text)
        active = connection
        return try {
            connection.connect()
            connection.outputStream.use { out ->
                out.write(JSONObject()
                    .put("model", model)
                    .put("input", text)
                    .put("voice", voice)
                    .put("response_format", "pcm")
                    .toString()
                    .toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val err = connection.errorStream?.readBytes()?.toString(Charsets.UTF_8).orEmpty()
                throw AppException(ErrorCode.TTS_FAILED, "HTTP $code: $err")
            }
            connection.inputStream.use { streamPcm(it, sink) }
            true
        } catch (e: IOException) {
            throw AppException(ErrorCode.TTS_UNREACHABLE, e.message, e)
        } finally {
            active = null
            connection.disconnect()
        }
    }

    /** Stops the running request from any thread; the worker sees the closed stream and gives up. */
    fun cancel() {
        active?.disconnect()
    }

    private fun open(baseUrl: String, model: String, voice: String, text: String): HttpURLConnection {
        val trimmed = baseUrl.trimEnd('/')
        val url = URL(if (trimmed.endsWith("/audio/speech")) trimmed else "$trimmed/audio/speech")
        val connection = (if (url.protocol == "https") URL(url.toString()) else url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = 10_000
        connection.readTimeout = 60_000
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        val key = runBlocking { settings.ttsApiKey.first() }
        if (!key.isNullOrBlank()) connection.setRequestProperty("Authorization", "Bearer $key")
        return connection
    }

    private fun streamPcm(input: InputStream, sink: PcmSink): Boolean {
        val buffer = ByteArray(8192)
        var carry = 0
        while (true) {
            var n = input.read(buffer)
            if (n < 0) break
            if (carry == 1) {
                // A 16-bit sample may straddle two network reads: the carried byte is the
                // first half, so the fresh bytes shift right by one to make room for it.
                if (n > 0) System.arraycopy(buffer, 0, buffer, 1, n)
                buffer[0] = carryByte
                val m = n + 1
                if (!sink.onPcm(buffer, m - m % 2)) return false
                carry = m % 2
                if (carry == 1) carryByte = buffer[m - 1]
                continue
            }
            if (n % 2 == 1) {
                carryByte = buffer[n - 1]
                carry = 1
                n -= 1
            }
            if (n == 0) continue
            if (!sink.onPcm(buffer, n)) return false
        }
        return true
    }

    companion object {
        /** The PCM sample rate requested from the server. Most OpenAI-compatible TTS servers default to this. */
        const val SAMPLE_RATE = 24_000
    }
}