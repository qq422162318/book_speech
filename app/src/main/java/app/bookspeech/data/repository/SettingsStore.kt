package app.bookspeech.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Global settings only: things about this person and the speech server, not about a book.
 *
 * Anything about a particular book (its language) lives on the book. Written one
 * field at a time — there is deliberately no `save(wholeObject)`, which is how one
 * screen ends up clobbering another screen's field.
 */
@Singleton
class SettingsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    /** The page's type size; display only, never affects audio. */
    val fontSize: Flow<Int> = dataStore.data.map { it[K.FONT_SIZE] ?: DEFAULT_FONT_SIZE }.distinctUntilChanged()

    /** Applied by the player, not the voice: one recording serves every speed. */
    val speechRate: Flow<Float> = dataStore.data.map { it[K.SPEECH_RATE_PERMILLE] ?: 1000 }
        // 2× was offered once; a phone left on it gets the fastest there is now.
        .map { (it / 1000f).coerceAtMost(1.5f) }.distinctUntilChanged()

    /** The night mode chosen for the app, as the system numbers them; null until one is. */
    val nightMode: Flow<Int?> = dataStore.data.map { it[K.NIGHT_MODE] }.distinctUntilChanged()

    /** The shelf in the order of its books' names; otherwise the last one read comes first. */
    val shelfByTitle: Flow<Boolean> = dataStore.data.map { it[K.SHELF_BY_TITLE] ?: false }.distinctUntilChanged()

    /** Where the speech server lives, e.g. `http://192.168.1.5:5000/v1`. Blank until the reader sets one. */
    val ttsBaseUrl: Flow<String?> = dataStore.data.map { it[K.TTS_BASE_URL] }.distinctUntilChanged()

    /** The model name the server knows, e.g. `mimo2.5-tts`. */
    val ttsModel: Flow<String> = dataStore.data.map { it[K.TTS_MODEL] ?: DEFAULT_TTS_MODEL }.distinctUntilChanged()

    /** The voice name the server knows; its own list, not the app's. */
    val ttsVoice: Flow<String> = dataStore.data.map { it[K.TTS_VOICE] ?: DEFAULT_TTS_VOICE }.distinctUntilChanged()

    /** A bearer token, when the server asks for one. Blank for a server on the LAN. */
    val ttsApiKey: Flow<String?> = dataStore.data.map { it[K.TTS_API_KEY] }.distinctUntilChanged()

    /** False until a server address is in: nothing can be heard before that. */
    val ttsConfigured: Flow<Boolean> = ttsBaseUrl.map { !it.isNullOrBlank() }.distinctUntilChanged()

    suspend fun setShelfByTitle(byTitle: Boolean) = put(K.SHELF_BY_TITLE, byTitle)
    suspend fun setNightMode(mode: Int) = put(K.NIGHT_MODE, mode)
    suspend fun setFontSize(size: Int) = put(K.FONT_SIZE, size)
    /** Stored in permille, a whole number. */
    suspend fun setSpeechRate(rate: Float) = put(K.SPEECH_RATE_PERMILLE, (rate * 1000).toInt())

    suspend fun setTtsBaseUrl(url: String) = put(K.TTS_BASE_URL, url.trim())
    suspend fun setTtsModel(model: String) = put(K.TTS_MODEL, model.trim())
    suspend fun setTtsVoice(voice: String) = put(K.TTS_VOICE, voice.trim())
    suspend fun setTtsApiKey(key: String) = put(K.TTS_API_KEY, key.trim())

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    companion object {
        const val DEFAULT_FONT_SIZE = 17
        const val DEFAULT_TTS_MODEL = "mimo-v2.5-tts"
        const val DEFAULT_TTS_VOICE = "mimo_default"
    }

    private object K {
        val SPEECH_RATE_PERMILLE = intPreferencesKey("speech_rate_permille")
        val NIGHT_MODE = intPreferencesKey("night_mode")
        val FONT_SIZE = intPreferencesKey("font_size")
        val SHELF_BY_TITLE = booleanPreferencesKey("shelf_by_title")
        val TTS_BASE_URL = stringPreferencesKey("tts_base_url")
        val TTS_MODEL = stringPreferencesKey("tts_model")
        val TTS_VOICE = stringPreferencesKey("tts_voice")
        val TTS_API_KEY = stringPreferencesKey("tts_api_key")
    }
}
