package app.bookspeech.data.speech

import app.bookspeech.data.sha1
import app.bookspeech.domain.book.Block
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * One chunk to be spoken, and everything needed to speak it.
 *
 * It travels to the player as a URI ([toUri]) so the data source that turns it into
 * sound needs nothing but the URI — no shared state, no lookup of which book or chapter
 * it belongs to. The same text in the same voice on the same model is the same audio
 * wherever it occurs, which is what makes [key] a sound cache key.
 */
data class SpeechRequest(
    val text: String,
    /** The server's model name, so changing the model does not serve the old audio. */
    val model: String,
    /** The server's voice name. */
    val voice: String,
) {
    /** SHA-1 of everything that decides the audio, including the engine version. */
    val key: String by lazy {
        sha1("$ENGINE_VERSION|$model|$voice|$text")
    }

    fun toUri(): String =
        "$SCHEME://s?m=${URLEncoder.encode(model, "UTF-8")}&v=${URLEncoder.encode(voice, "UTF-8")}" +
            "&t=${URLEncoder.encode(text, "UTF-8")}"

    companion object {
        const val SCHEME = "speech"

        /**
         * Bumped whenever the server protocol or synthesis settings change, which retires the
         * cache. Never reset: a number used before would serve that engine's old audio.
         */
        const val ENGINE_VERSION = 10

        fun fromUri(uri: String): SpeechRequest? {
            if (!uri.startsWith("$SCHEME://")) return null
            val query = uri.substringAfter('?', "")
            val params = query.split('&').mapNotNull {
                val eq = it.indexOf('=')
                if (eq <= 0) null else it.substring(0, eq) to URLDecoder.decode(it.substring(eq + 1), "UTF-8")
            }.toMap()
            val model = params["m"] ?: return null
            val voice = params["v"] ?: return null
            val text = params["t"] ?: return null
            return SpeechRequest(text, model, voice)
        }
    }
}

private val URL_RE = Regex("""https?://[\w\-._~:/?#\[\]@!${'$'}&'*+,;=%]+""")
private val SPACES_RE = Regex("""\s+""")
private val BARE_BREAK_RE = Regex("""([^\s\p{P}])[ \t]*\n""")

/**
 * A layout space with Chinese on at least one side and Chinese or a dash, ellipsis or
 * curly quote (U+2010–U+206F) on the other: "押花。 ——大概". Between two Latin words, or
 * a quote and a Latin word, the space is a word break and stays.
 */
private val CJK_GAP_RE = Regex(
    """(?<=[一-鿿぀-ヿ　-〿＀-￯])\s+(?=[一-鿿぀-ヿ　-〿＀-￯\u2010-\u206F])""" +
        """|(?<=[\u2010-\u206F])\s+(?=[一-鿿぀-ヿ　-〿＀-￯])"""
)

/**
 * The text as the voice gets it: the book's own words and punctuation, untouched where
 * the server can make sense of them. Dashes, ellipses, quotation marks and brackets are
 * how a book marks a pause, a trailing-off or a voice changing, and deleting them ran
 * "他说——我不去" together as "他说我不去". So the pauses are the server's to judge, and
 * only three things change: a link and our own scene-break mark go (they are not words),
 * a paragraph that ends without punctuation gets a full stop, and layout spaces between
 * Chinese characters go.
 */
fun cleanForTts(text: String): String = text
    .replace(URL_RE, "")
    .replace(Block.SCENE_BREAK, "")
    // A chunk can span paragraphs, and one ending without punctuation (a heading, a
    // line of verse) would otherwise run straight into the next with no pause at all.
    .replace(BARE_BREAK_RE) { m ->
        val last = m.groupValues[1]
        last + if (last[0].code in 0x2E80..0x9FFF) "。" else ". "
    }
    .replace(SPACES_RE, " ")
    .trim()
    .replace(CJK_GAP_RE, "")

/** CJK characters count one each, Latin words four — about the time each takes to say. */
internal fun units(text: String): Int {
    var cjk = 0
    var words = 0
    var inWord = false
    for (c in text) {
        when {
            c.code in 0x3400..0x9FFF || c.code in 0x3040..0x30FF -> { cjk++; inWord = false }
            c.isLetterOrDigit() -> { if (!inWord) words++; inWord = true }
            else -> inWord = false
        }
    }
    return cjk + words * 4
}
