package app.bookspeech.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bookspeech.data.repository.BookRepository
import app.bookspeech.data.repository.ProgressStore
import app.bookspeech.data.repository.SettingsStore
import app.bookspeech.domain.error.AppException
import app.bookspeech.domain.error.ErrorCode
import app.bookspeech.domain.model.Book
import app.bookspeech.domain.model.Language
import app.bookspeech.domain.model.Star
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Shelf(
    val books: List<Book>,
    /** Book id to how far through the whole of it, 0 to 1, from where it resumes. */
    val progress: Map<String, Float>,
    /** In the order of the names, rather than the last one read first. */
    val byTitle: Boolean,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    progressStore: ProgressStore,
    private val settings: SettingsStore,
) : ViewModel() {

    /**
     * No speech server is set yet. The shelf says so first thing — it is the
     * first screen of a fresh install, and nothing can be heard until one is.
     */
    val needsServer: StateFlow<Boolean> = settings.ttsConfigured
        .map { !it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Null until all of it is read, so that opening the app never flashes an empty shelf,
     * the other order, or every book at 0%.
     */
    val shelf: StateFlow<Shelf?> =
        combine(bookRepository.observeBooks(), progressStore.observePositions(), settings.shelfByTitle) { books, positions, byTitle ->
            val progress = books.associate { book ->
                val at = book.lastChapterId?.let { positions[book.id]?.get(it) } ?: 0
                book.id to book.progressAt(at)
            }
            Shelf(books, progress, byTitle)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null while nothing is being imported. */
    private val _importing = MutableStateFlow<ImportProgress?>(null)
    val importing = _importing.asStateFlow()

    private val _notice = MutableStateFlow<ImportNotice?>(null)
    val notice = _notice.asStateFlow()

    init {
        // Books on disk without a row come back, and books cleaned by an older pipeline
        // are cleaned again, before the shelf is trusted.
        viewModelScope.launch { runCatching { bookRepository.refreshLibrary() } }
    }

    fun setStar(bookId: String, star: Star?) {
        viewModelScope.launch { bookRepository.setStar(bookId, star) }
    }

    fun setLanguage(bookId: String, language: Language) {
        viewModelScope.launch { bookRepository.setLanguage(bookId, language) }
    }

    fun delete(bookId: String) {
        viewModelScope.launch { bookRepository.deleteBook(bookId) }
    }

    fun setByTitle(byTitle: Boolean) {
        viewModelScope.launch { settings.setShelfByTitle(byTitle) }
    }

    /** One after another; a file that cannot be read does not keep the rest from the shelf. */
    fun import(uris: List<Uri>) {
        viewModelScope.launch {
            val failures = mutableListOf<ErrorCode>()
            for ((index, uri) in uris.withIndex()) {
                _importing.value = ImportProgress(index + 1, uris.size)
                try {
                    bookRepository.importBook(uri)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failures += (e as? AppException)?.code ?: ErrorCode.UNKNOWN
                    // The rest would not fit either.
                    if (failures.last() == ErrorCode.DISK_FULL) break
                }
            }
            _importing.value = null
            _notice.value = importNotice(failures, uris.size)
        }
    }

    fun clearNotice() { _notice.value = null }
}
