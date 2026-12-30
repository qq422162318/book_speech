package app.bookspeech.ui.error

import androidx.annotation.StringRes
import app.bookspeech.R
import app.bookspeech.domain.error.AppException
import app.bookspeech.domain.error.ErrorCode

/**
 * The single place where an error code becomes something a person reads (the words
 * themselves are string resources, in the app's language). Each one says what the
 * reader can do about it, because a message that only names a failure leaves them
 * nowhere to go.
 */
@StringRes
fun ErrorCode.describe(): Int = when (this) {
    ErrorCode.TTS_SERVER_MISSING -> R.string.error_tts_server_missing
    ErrorCode.TTS_UNREACHABLE -> R.string.error_tts_unreachable
    ErrorCode.TTS_FAILED -> R.string.error_tts_failed
    ErrorCode.BOOK_DRM -> R.string.error_book_drm
    ErrorCode.BOOK_MALFORMED -> R.string.error_book_malformed
    ErrorCode.BOOK_UNSUPPORTED -> R.string.error_book_unsupported
    ErrorCode.BOOK_DUPLICATE -> R.string.error_book_duplicate
    ErrorCode.DISK_FULL -> R.string.error_disk_full
    ErrorCode.UNKNOWN -> R.string.error_unknown
}

/** Anything that is not an [AppException] still has to produce a next step. */
@StringRes
fun Throwable.describe(): Int = ((this as? AppException)?.code ?: ErrorCode.UNKNOWN).describe()
