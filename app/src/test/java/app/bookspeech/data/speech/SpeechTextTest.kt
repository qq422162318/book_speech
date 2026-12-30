package app.bookspeech.data.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeechTextTest {

    @Test
    fun `a request survives the trip through its uri`() {
        val request = SpeechRequest("他说：“A&B = 100%?” 然后走了。", "mimo2.5-tts", "alloy")
        assertEquals(request, SpeechRequest.fromUri(request.toUri()))
    }

    @Test
    fun `foreign or broken uris are not requests`() {
        assertNull(SpeechRequest.fromUri("https://example.com/a.mp3"))
        assertNull(SpeechRequest.fromUri("speech://s?v=nobody&t=x"))
        assertNull(SpeechRequest.fromUri("speech://s?m=model&v=voice"))
    }

    @Test
    fun `the key depends on model, voice and text and nothing else`() {
        val a = SpeechRequest("你好。", "mimo2.5-tts", "alloy")
        assertEquals(a.key, SpeechRequest("你好。", "mimo2.5-tts", "alloy").key)
        assertNotEquals(a.key, a.copy(model = "other-model").key)
        assertNotEquals(a.key, a.copy(voice = "other-voice").key)
        assertNotEquals(a.key, a.copy(text = "你好！").key)
    }

    @Test
    fun `a paragraph ending without punctuation still gets a pause`() {
        assertEquals("第一章。他来了。", cleanForTts("第一章\n他来了。"))
        assertEquals("Chapter One. He came.", cleanForTts("Chapter One\nHe came."))
        assertEquals("他走了。她来了。", cleanForTts("他走了。\n她来了。"))
    }

    @Test
    fun `units weigh a latin word like four characters`() {
        assertEquals(3, units("你好吗？"))
        assertEquals(8, units("hello world"))
        assertEquals(6, units("我爱 Kotlin"))
    }

    @Test
    fun `punctuation reaches the voice as the book has it`() {
        // Dashes, ellipses, quotes and brackets are where the model pauses or changes voice.
        assertEquals("他说——我不去……", cleanForTts("他说——我不去……"))
        assertEquals("他说：“你好。”（笑）", cleanForTts("他说：“你好。”（笑）"))
        assertEquals("真的吗？？？", cleanForTts("真的吗？？？"))
        assertEquals("\"Well—\" she said.", cleanForTts("\"Well—\" she said."))
    }

    @Test
    fun `layout spaces go next to Chinese, word spaces stay`() {
        assertEquals("押花。——大概", cleanForTts("押花。 ——大概"))
        assertEquals("他说……好", cleanForTts("他说 …… 好"))
        assertEquals("“Yes,” she said. “No.”", cleanForTts("“Yes,” she said. “No.”"))
        assertEquals("a — b", cleanForTts("a — b"))
    }

    @Test
    fun `a link is not words`() {
        assertEquals("见网站。", cleanForTts("见 https://example.com/x?y=1 网站。"))
    }
}
