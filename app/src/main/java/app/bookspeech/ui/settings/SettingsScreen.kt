package app.bookspeech.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bookspeech.R
import app.bookspeech.domain.model.Language
import app.bookspeech.domain.model.megabytes
import app.bookspeech.ui.design.CornerButtons
import app.bookspeech.ui.design.GlassAlert
import app.bookspeech.ui.design.GlassScaffold
import app.bookspeech.ui.design.LargeTitle
import app.bookspeech.ui.design.ListRow
import app.bookspeech.ui.design.PageInset
import app.bookspeech.ui.design.Section
import app.bookspeech.ui.design.SegmentedControl
import app.bookspeech.ui.design.TextAction
import app.bookspeech.ui.theme.Palette

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val ttsBaseUrl by viewModel.ttsBaseUrl.collectAsStateWithLifecycle()
    val ttsModel by viewModel.ttsModel.collectAsStateWithLifecycle()
    val ttsVoice by viewModel.ttsVoice.collectAsStateWithLifecycle()
    val ttsApiKey by viewModel.ttsApiKey.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SettingsContent(
        // What the screen is showing now, which is the system's choice until one is made here.
        appLanguage = AppLanguage.current(LocalConfiguration.current).takeIf { AppLanguage.switchable },
        onAppLanguage = { AppLanguage.set(context, it) },
        appearance = appearance,
        onAppearance = {
            viewModel.setAppearance(it)
            it.apply(context)
        },
        ttsBaseUrl = ttsBaseUrl,
        onTtsBaseUrl = viewModel::setTtsBaseUrl,
        ttsModel = ttsModel,
        onTtsModel = viewModel::setTtsModel,
        ttsVoice = ttsVoice,
        onTtsVoice = viewModel::setTtsVoice,
        ttsApiKey = ttsApiKey,
        onTtsApiKey = viewModel::setTtsApiKey,
        cacheBytes = cacheBytes,
        version = viewModel.version,
        onBack = onBack,
        onClearCache = viewModel::clearCache,
    )
}

/** The settings page as a function of its state, so it can be rendered without a device. */
@Composable
fun SettingsContent(
    /** Null where the phone cannot switch it (before Android 13): the system language applies. */
    appLanguage: Language?,
    onAppLanguage: (Language) -> Unit,
    /** Null for the moment before it is known. */
    appearance: Appearance?,
    onAppearance: (Appearance) -> Unit,
    /** The speech server's address; null or blank until one is set. */
    ttsBaseUrl: String?,
    onTtsBaseUrl: (String) -> Unit,
    ttsModel: String,
    onTtsModel: (String) -> Unit,
    ttsVoice: String,
    onTtsVoice: (String) -> Unit,
    ttsApiKey: String?,
    onTtsApiKey: (String) -> Unit,
    cacheBytes: Long?,
    version: String,
    onBack: () -> Unit,
    onClearCache: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        GlassAlert(
            title = stringResource(R.string.clear_cache_title),
            message = stringResource(R.string.clear_cache_message),
            confirm = stringResource(R.string.clear),
            onConfirm = onClearCache,
            onDismiss = { confirmClear = false },
        )
    }

    GlassScaffold(
        topBar = { CornerButtons(onBack) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 48.dp,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            item { LargeTitle(stringResource(R.string.settings), Modifier.padding(horizontal = PageInset)) }

            // First: a reader who cannot read the rest of the page has to find this.
            // Each option is written in its own language for the same reason.
            if (appLanguage != null) {
                item {
                    Section(header = stringResource(R.string.app_language)) {
                        SegmentedControl(
                            options = Language.entries.map { it.label },
                            selected = Language.entries.indexOf(appLanguage),
                            onSelect = { onAppLanguage(Language.entries[it]) },
                        )
                    }
                }
            }

            item {
                Section(header = stringResource(R.string.appearance)) {
                    if (appearance == null) Spacer(Modifier.height(44.dp))
                    else SegmentedControl(
                        options = Appearance.entries.map { stringResource(it.label) },
                        selected = appearance.ordinal,
                        onSelect = { onAppearance(Appearance.entries[it]) },
                    )
                }
            }

            // Where the voice comes from: an OpenAI-compatible speech server on the
            // network. Nothing can be heard until an address is here.
            item {
                Section(
                    header = stringResource(R.string.tts_server),
                    footer = stringResource(R.string.tts_server_footer),
                ) {
                    SettingsField(
                        title = stringResource(R.string.tts_base_url),
                        value = ttsBaseUrl.orEmpty(),
                        onValue = onTtsBaseUrl,
                        placeholder = "http://192.168.1.2:5000",
                    )
                    SettingsField(
                        title = stringResource(R.string.tts_model),
                        value = ttsModel,
                        onValue = onTtsModel,
                        placeholder = "mimo-v2.5-tts",
                    )
                    SettingsField(
                        title = stringResource(R.string.tts_voice),
                        value = ttsVoice,
                        onValue = onTtsVoice,
                        placeholder = "alloy",
                    )
                    SettingsField(
                        title = stringResource(R.string.tts_api_key),
                        value = ttsApiKey.orEmpty(),
                        onValue = onTtsApiKey,
                        placeholder = stringResource(R.string.tts_api_key_optional),
                    )
                }
            }

            item {
                Section(header = stringResource(R.string.storage)) {
                    ListRow(
                        title = stringResource(R.string.speech_cache),
                        value = cacheBytes?.let { "${it.megabytes} MB" } ?: "…",
                        trailing = {
                            TextAction(
                                stringResource(R.string.clear), { confirmClear = true },
                                enabled = (cacheBytes ?: 0) > 0,
                            )
                        },
                    )
                }
            }

            item {
                Section(header = stringResource(R.string.about)) {
                    ListRow(title = stringResource(R.string.version), value = version)
                }
            }
        }
    }
}

/**
 * One labelled line you type into. Flat, like the rest of the page: the title above,
 * the value on the line, the placeholder showing what belongs there when it is empty.
 */
@Composable
private fun SettingsField(
    title: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
) {
    // The field owns its text and caret while the reader types. `value` comes back
    // through a Flow (a disk write, then an emission); feeding that echo straight back
    // in replaced the string under a caret that still pointed where it used to, and the
    // caret landed at the front of the line. Only a change made elsewhere is adopted.
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var written by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value != written) {
            field = TextFieldValue(value, TextRange(value.length))
            written = value
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = Palette.SecondaryLabel,
            modifier = Modifier.padding(bottom = 2.dp),
        )
        BasicTextField(
            value = field,
            onValueChange = {
                field = it
                // The store trims on save; record what it will emit so the echo is not
                // mistaken for an outside change.
                written = it.text.trim()
                onValue(it.text)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Palette.Label),
            cursorBrush = SolidColor(Palette.Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (field.text.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Palette.SecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
    }
}
