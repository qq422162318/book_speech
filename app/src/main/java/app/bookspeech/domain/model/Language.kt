package app.bookspeech.domain.model

/**
 * The only two languages BookSpeech supports. Guessed from a book's text on import and the
 * reader's to change; it decides the synthesis language and the translation direction.
 */
enum class Language(val code: String, val label: String) {
    ZH("zh", "中文"),
    EN("en", "English");

    companion object {
        fun fromTag(tag: String?): Language? = when {
            tag == null -> null
            tag.startsWith("zh") -> ZH
            tag.startsWith("en") -> EN
            else -> null
        }
    }
}
