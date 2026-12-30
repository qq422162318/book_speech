package app.bookspeech.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bookspeech.BuildConfig
import app.bookspeech.data.repository.SettingsStore
import app.bookspeech.data.speech.SpeechCache
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Global settings: where speech comes from, the space spoken audio takes, and which
 * build this is. A book's language lives on that book; its speed and type size live
 * in the reader, where their effect can be heard and seen.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val cache: SpeechCache,
    private val settings: SettingsStore,
) : ViewModel() {

    /** Null until read: the mark would start on the wrong choice and slide to the right one. */
    val appearance: StateFlow<Appearance?> = settings.nightMode.map(Appearance::of)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val version: String = BuildConfig.VERSION_NAME

    /** What the reader asks of the speech server. */
    val ttsBaseUrl = settings.ttsBaseUrl
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val ttsModel = settings.ttsModel
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsStore.DEFAULT_TTS_MODEL)
    val ttsVoice = settings.ttsVoice
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsStore.DEFAULT_TTS_VOICE)
    val ttsApiKey = settings.ttsApiKey
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until measured: walking two gigabytes of small files is not instant. */
    private val _cacheBytes = MutableStateFlow<Long?>(null)
    val cacheBytes = _cacheBytes.asStateFlow()

    init { measure() }

    fun setTtsBaseUrl(value: String) { viewModelScope.launch { settings.setTtsBaseUrl(value) } }
    fun setTtsModel(value: String) { viewModelScope.launch { settings.setTtsModel(value) } }
    fun setTtsVoice(value: String) { viewModelScope.launch { settings.setTtsVoice(value) } }
    fun setTtsApiKey(value: String) { viewModelScope.launch { settings.setTtsApiKey(value) } }

    fun setAppearance(appearance: Appearance) {
        viewModelScope.launch { settings.setNightMode(appearance.mode) }
    }

    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { cache.clear() }
            measure()
        }
    }

    private fun measure() {
        viewModelScope.launch {
            _cacheBytes.value = withContext(Dispatchers.IO) { cache.sizeBytes() }
        }
    }
}
