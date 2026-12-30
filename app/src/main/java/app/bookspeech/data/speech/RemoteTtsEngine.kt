package app.bookspeech.data.speech

import android.util.Base64
import app.bookspeech.data.repository.SettingsStore
import app.bookspeech.domain.error.AppException
import app.bookspeech.domain.error.ErrorCode
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/** Receives 16-bit mono PCM at [RemoteTtsEngine.SAMPLE_RATE]. Return false to stop. */
fun interface PcmSink {
    fun onPcm(pcm: ByteArray, count: Int): Boolean
}

/**
 * Talks to the Xiaomi MiMo speech API directly, with no server of ours in between.
 *
 * MiMo's speech is a chat completion rather than an OpenAI audio endpoint: the passage
 * goes in as an assistant message beside `audio.voice` and `audio.format`, and the
 * synthesis comes back base64-encoded in `choices[0].message.audio.data`. Decoded, that
 * is raw 16-bit mono PCM at 24 kHz — what the player takes — handed to the sink whole,
 * because the API answers with the finished audio at once instead of streaming it.
 *
 * The key set in the app goes only to the address set there, and nothing else.
 */
@Singleton
class RemoteTtsEngine @Inject constructor(
    private val settings: SettingsStore,
) {
    @Volatile private var active: HttpURLConnection? = null

    /** Speaks one passage from the speech worker thread. True when finished, false when cancelled. */
    fun synthesize(text: String, model: String, voice: String, sink: PcmSink): Boolean {
        // The settings are flows; this runs on the dedicated speech worker, so a quick
        // blocking read of the current value is safe and keeps synthesize() non-suspending.
        val baseUrl = runBlocking { settings.ttsBaseUrl.first() }
        if (baseUrl.isNullOrBlank()) throw AppException(ErrorCode.TTS_SERVER_MISSING)
        val key = runBlocking { settings.ttsApiKey.first() }
        val connection = open(baseUrl, key)
        active = connection
        return try {
            connection.connect()
            connection.outputStream.use { out ->
                out.write(body(model, voice, text).toString().toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val reply = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.readBytes()?.toString(Charsets.UTF_8).orEmpty()
            if (code !in 200..299) throw AppException(ErrorCode.TTS_FAILED, "HTTP $code: ${reply.take(300)}")
            val pcm = decode(reply)
            pcm.isEmpty() || sink.onPcm(pcm, pcm.size - pcm.size % 2)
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

    private fun open(baseUrl: String, key: String?): HttpURLConnection {
        val trimmed = baseUrl.trimEnd('/')
        val url = URL(if (trimmed.endsWith("/chat/completions")) trimmed else "$trimmed/chat/completions")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        // The whole passage is made before the first byte comes back; a long paragraph
        // can take its time, so the read waits generously.
        connection.connectTimeout = 15_000
        connection.readTimeout = 120_000
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        if (!key.isNullOrBlank()) connection.setRequestProperty("Authorization", "Bearer $key")
        return connection
    }

    private fun body(model: String, voice: String, text: String): JSONObject = JSONObject()
        .put("model", apiModel(model))
        .put(
            "messages", JSONArray().put(
                // The API takes the passage to speak in an assistant message.
                JSONObject().put("role", "assistant").put("content", text)
            )
        )
        .put("audio", JSONObject().put("voice", apiVoice(voice)).put("format", "pcm"))

    private fun decode(reply: String): ByteArray {
        val data = runCatching {
            JSONObject(reply).optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optJSONObject("audio")?.optString("data").orEmpty()
        }.getOrDefault("")
        if (data.isBlank()) throw AppException(ErrorCode.TTS_FAILED, "no audio in the reply: ${reply.take(300)}")
        return stripWav(Base64.decode(data, Base64.DEFAULT))
    }

    /**
     * The API is asked for pcm and answers with raw PCM; should a reply ever arrive as
     * WAV anyway, the payload of its data chunk is what the player expects.
     */
    private fun stripWav(buf: ByteArray): ByteArray {
        if (!isAt(buf, 0, "RIFF") || !isAt(buf, 8, "WAVE")) return buf
        var i = 12
        while (i + 8 <= buf.size) {
            val size = le32(buf, i + 4)
            if (size < 0) return buf
            if (isAt(buf, i, "data")) {
                val start = i + 8
                val end = (start + size).coerceAtMost(buf.size)
                return if (end > start) buf.copyOfRange(start, end) else buf
            }
            i += 8 + size + (size % 2)
        }
        return buf
    }

    private fun isAt(buf: ByteArray, i: Int, s: String): Boolean {
        if (i < 0 || i + s.length > buf.size) return false
        for (k in s.indices) if (buf[i + k] != s[k].code.toByte()) return false
        return true
    }

    private fun le32(buf: ByteArray, i: Int): Int {
        var v = 0
        for (k in 7 downTo 0) v = (v shl 8) or (buf[i + k].toInt() and 0xFF)
        return v
    }

    companion object {
        /** The PCM sample rate the player is told to expect. */
        const val SAMPLE_RATE = 24_000

        /** Names the settings may still carry from before the API was called directly. */
        private val MODEL_ALIASES = mapOf(
            "mimo2.5-tts" to "mimo-v2.5-tts",
            "mimo-2.5-tts" to "mimo-v2.5-tts",
        )

        private fun apiModel(model: String): String =
            MODEL_ALIASES[model.trim()] ?: model.trim()

        private fun apiVoice(voice: String): String {
            val v = voice.trim()
            return if (v.isEmpty() || v == "alloy") "mimo_default" else v
        }
    }
}
