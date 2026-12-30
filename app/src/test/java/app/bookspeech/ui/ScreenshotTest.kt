package app.bookspeech.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.bookspeech.R
import app.bookspeech.domain.error.ErrorCode
import app.bookspeech.domain.model.Book
import app.bookspeech.domain.model.Chapter
import app.bookspeech.domain.model.ChapterInfo
import app.bookspeech.domain.model.Language
import app.bookspeech.domain.model.Star
import app.bookspeech.domain.reader.Drawer
import app.bookspeech.domain.reader.ReaderState
import app.bookspeech.domain.text.ChapterText
import app.bookspeech.ui.design.GlassScaffold
import app.bookspeech.ui.design.GlassStyle
import app.bookspeech.ui.design.GlassTopBar
import app.bookspeech.ui.design.ListRow
import app.bookspeech.ui.design.Notice
import app.bookspeech.ui.design.PillButton
import app.bookspeech.ui.design.RowDivider
import app.bookspeech.ui.design.Section
import app.bookspeech.ui.design.SegmentedControl
import app.bookspeech.ui.design.Stepper
import app.bookspeech.ui.design.TextAction
import app.bookspeech.ui.design.panel
import app.bookspeech.ui.error.describe
import app.bookspeech.ui.library.BookDetails
import app.bookspeech.ui.library.ImportProgress
import app.bookspeech.ui.library.LibraryContent
import app.bookspeech.ui.reader.ChapterList
import app.bookspeech.ui.reader.ChapterRow
import app.bookspeech.ui.reader.ReaderContent
import app.bookspeech.ui.reader.ReaderUiState
import app.bookspeech.ui.reader.ReadingSettings
import app.bookspeech.ui.reader.SleepOption
import app.bookspeech.ui.settings.Appearance
import app.bookspeech.ui.settings.SettingsContent
import app.bookspeech.ui.theme.BookSpeechTheme
import app.bookspeech.ui.theme.Palette
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screens rendered on the JVM and written to `app/build/screenshots/`.
 *
 * Not a golden-image comparison: these exist so a change to the UI can be looked at —
 * by whoever is making it — before it reaches a phone. There is no backdrop, so panels are
 * their plain fallback, without the lens; layout, type, colour and edges are faithful.
 * Each in the dark and, as `_light`, in the light. In Chinese, the default; the `_en` shots show the same screens with English words.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "zh-w393dp-h852dp-xxhdpi", application = Application::class)
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun library() = shoot("library") {
        LibraryContent(
            books = Books,
            progress = Books.associate { it.id to 0.37f },
            importing = null,
            error = null,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    @Config(qualifiers = "+en")
    fun library_en() = shoot("library_en") {
        LibraryContent(
            books = Books,
            progress = Books.associate { it.id to 0.37f },
            importing = null,
            error = null,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_by_title() = shoot("library_by_title") {
        LibraryContent(
            books = Books, importing = ImportProgress(3, 12), error = null, byTitle = true,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_letters() = shoot("library_letters") {
        val names = listOf("白夜行", "Dracula", "斗破苍穹", "Frankenstein", "活着", "空之境界", "Moby Dick", "诡秘之主", "三体", "The Count of Monte Cristo", "围城", "1984")
        LibraryContent(
            books = names.map { book(it, it, "", 12, 0) }, importing = null, error = null, byTitle = true,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_star() = shoot("library_star") {
        LibraryContent(
            books = Books, importing = null, error = null, star = Star.GOLD,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_star_none() = shoot("library_star_none") {
        LibraryContent(
            books = Books, importing = null, error = null, star = Star.GREEN,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_search() = shoot("library_search") {
        LibraryContent(
            books = Books, importing = null, error = null, query = "三",
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_search_none() = shoot("library_search_none") {
        LibraryContent(
            books = Books, importing = null, error = null, query = "百年孤独",
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_large_font() = shoot("library_large_font", fontScale = 1.5f) {
        LibraryContent(
            books = Books,
            progress = Books.associate { it.id to 0.37f },
            importing = null,
            error = null,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun reader_large_font() = shoot("reader_large_font", fontScale = 1.5f) { Reader(ReaderFixture) }

    @Test
    fun library_empty() = shoot("library_empty") {
        LibraryContent(
            books = emptyList(), importing = null, error = null, needsServer = true,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun library_server_setup() = shoot("library_server_setup") {
        LibraryContent(
            books = Books, importing = null, error = null, needsServer = true,
            onImport = {}, onBookOpen = {}, onBookDetails = {}, onSettingsOpen = {}, onDismissError = {},
        )
    }

    @Test
    fun reader_playing() = shoot("reader_playing") { Reader(ReaderFixture) }

    @Test
    fun reader_english() = shoot("reader_english") {
        val text = ChapterText.of(
            listOf(
                "It was the best of times, it was the worst of times, it was the age of wisdom, it was the age of foolishness.",
                "It was the epoch of belief, it was the epoch of incredulity, it was the season of Light, it was the season of Darkness.",
                "We had everything before us, we had nothing before us, we were all going direct to Heaven, we were all going direct the other way.",
                "There were a king with a large jaw and a queen with a plain face, on the throne of England.",
            )
        )
        Reader(
            ReaderFixture.copy(
                bookTitle = "A Tale of Two Cities",
                language = Language.EN,
                chapter = Chapter("c1", "b1", "Book the First", 0, text, text.group(150)),
                reader = ReaderState(sentence = 2, playing = true),
            )
        )
    }

    @Test
    fun reader_no_server() = shoot("reader_no_server") {
        Reader(ReaderFixture.copy(needsServer = true, reader = ReaderState(sentence = 0)))
    }

    @Test
    fun reader_sleep_timer() = shoot("reader_sleep_timer") { Reader(ReaderFixture, sleepLeft = "23 分") }

    private val Chapters400 = List(400) { ChapterRow("c$it", "第${it + 1}章 夜行", it, 40, if (it < 119) 40 else if (it == 119) 12 else 0) }

    @Test
    fun chapters() = shoot("chapters") { Chapters("") }

    @Test
    fun chapters_found() = shoot("chapters_found") { Chapters("30") }

    @Test
    fun chapters_none() = shoot("chapters_none") { Chapters("无此章") }

    @Composable
    private fun Chapters(query: String) {
        Box(Modifier.fillMaxSize().background(Palette.Background), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.padding(8.dp).panel(style = GlassStyle.Thick)) {
                ChapterList(Chapters400, "c119", onOpen = {}, initialQuery = query)
            }
        }
    }

    @Test
    fun reader_chapters() = shoot("reader_chapters") { Reader(ReaderFixture, drawer = Drawer.Chapters) }

    @Test
    fun reader_settings() = shoot("reader_settings") { Reader(ReaderFixture, drawer = Drawer.Settings) }

    @Test
    @Config(qualifiers = "+en")
    fun reader_settings_en() = shoot("reader_settings_en") { Reader(ReaderFixture, drawer = Drawer.Settings) }

    @Test
    fun reader_settings_large_font() =
        shoot("reader_settings_large_font", fontScale = 1.5f) { Reader(ReaderFixture, drawer = Drawer.Settings) }

    @Test
    fun reader_error() = shoot("reader_error") {
        Reader(ReaderFixture.copy(reader = ReaderState(sentence = 4), error = R.string.error_tts_failed))
    }

    /** Every notice that can come up, since nobody can make most of them happen on purpose. */
    @Test
    fun errors() = shoot("errors") { Errors() }

    @Test
    @Config(qualifiers = "+en")
    fun errors_en() = shoot("errors_en") { Errors() }

    @Composable
    private fun Errors() {
        Column(
            Modifier.fillMaxSize().background(Palette.Background),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val words = ErrorCode.entries.map { it.describe() } +
                listOf(R.string.error_playback_unavailable, R.string.error_no_readable_chapters)
            words.forEach { Notice(stringResource(it)) }
            Notice(stringResource(R.string.import_left_out, 12, 2))
        }
    }

    /** The sheet's contents in a panel: the sheet itself needs a window Robolectric cannot draw. */
    @Test
    fun book_details() = shoot("book_details") {
        Box(Modifier.fillMaxSize().background(Palette.Background), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.padding(8.dp).panel(style = GlassStyle.Thick)) {
                BookDetails(Books[0], onStar = {}, onLanguage = {}, onDelete = {})
            }
        }
    }

    @Test
    fun settings() = shoot("settings") { Settings(Language.ZH) }

    @Test
    @Config(qualifiers = "+en")
    fun settings_en() = shoot("settings_en") { Settings(Language.EN) }

    @Test
    @Config(qualifiers = "+en")
    fun reader_en() = shoot("reader_en") { Reader(ReaderFixture) }

    @Composable
    private fun Settings(language: Language) {
        SettingsContent(
            appLanguage = language,
            onAppLanguage = {},
            appearance = Appearance.SYSTEM,
            onAppearance = {},
            ttsBaseUrl = "http://192.168.1.2:5000",
            onTtsBaseUrl = {},
            ttsModel = "mimo2.5-tts",
            onTtsModel = {},
            ttsVoice = "alloy",
            onTtsVoice = {},
            ttsApiKey = null,
            onTtsApiKey = {},
            cacheBytes = 312L * 1024 * 1024,
            version = "1.0 (abc1234)",
            onBack = {}, onClearCache = {},
        )
    }

    @Test
    fun components() = shoot("components") {
        GlassScaffold(topBar = {
            Column {
                GlassTopBar(title = "组件", subtitle = "样张", onBack = {})
                // Listening: the bar drawn in to the title alone.
                GlassTopBar(title = "魍魉之匣", subtitle = "第一章 · 8/163", onBack = {}, quiet = true)
            }
        }) { padding ->
            Column(Modifier.padding(padding)) {
                Section(header = "分段控件") {
                    SegmentedControl(listOf("中文", "English"), 0, {})
                }
                Section(header = "行", footer = "注释文字落在卡片下方。") {
                    ListRow("朗读服务", subtitle = "http://192.168.1.2:5000")
                    RowDivider()
                    ListRow("字号", value = "17", trailing = { Stepper({}, {}, true, true) })
                }
                Box(Modifier.padding(16.dp)) { PillButton("保存", {}) }
                Box(Modifier.padding(horizontal = 16.dp)) { TextAction("清除", {}) }
            }
        }
    }

    @Composable
    private fun Reader(state: ReaderUiState, sleepLeft: String? = null, drawer: Drawer? = null) {
        ReaderContent(
            state = if (drawer == null) state else state.copy(reader = state.reader.copy(open = drawer)), fontSize = 17, sleepLeft = sleepLeft,
            onBack = {}, chapters = Chapters400, onChapterOpen = {},
            settings = {
                ReadingSettings(17, {}, 1f, {}, SleepOption.OFF, {})
            },
            onSettings = {},
            onPlayPause = {}, onToggle = {}, onClose = {}, onTapChunk = {},
            onTouchDown = {}, onScrolledToChunk = {}, onScrub = {}, onTouchUp = {},
            onDismissError = {},
        )
    }

    /** [fontScale] stands in for the phone's font size setting, which Robolectric cannot set. */
    private fun shoot(name: String, fontScale: Float = 1f, content: @Composable () -> Unit) {
        var dark by mutableStateOf(true)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, density.fontScale * fontScale),
            ) {
                BookSpeechTheme(dark) { Box(Modifier.fillMaxSize()) { content() } }
            }
        }
        capture(name)
        dark = false
        capture("${name}_light")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        // Drawn straight from the view rather than through captureToImage, which waits
        // for a redraw signal Robolectric never sends.
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(System.getProperty("bookspeech.screenshots") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        fun book(id: String, title: String, author: String, chapters: Int, at: Int) = Book(
            id = id, title = title, author = author, coverImagePath = null,
            chapters = List(chapters) { ChapterInfo("$id-$it", "第 ${it + 1} 章", it, 40) },
            language = Language.ZH,
            lastChapterId = if (at > 0) "$id-${at - 1}" else null,
        )

        val Books = listOf(
            book("1", "月之珊瑚", "奈须蘑菇", 12, 3).copy(star = Star.PURPLE),
            book("2", "三体", "刘慈欣", 36, 0).copy(star = Star.RAINBOW),
            book("3", "A Tale of Two Cities: A Story of the French Revolution", "Charles Dickens", 45, 17),
            book("4", "活着", "余华", 10, 10).copy(star = Star.GOLD),
        )

        private val Text = ChapterText.of(
            listOf(
                "那是最美好的时代，那是最糟糕的时代；那是智慧的年头，那是愚昧的年头。",
                "那是信仰的时期，那是怀疑的时期；那是光明的季节，那是黑暗的季节。那是希望的春天，那是失望的冬天。",
                "我们拥有一切，我们一无所有；我们全都在直奔天堂，我们全都在直奔相反的方向。",
                "简而言之，那时跟现在非常相像，某些最喧嚣的权威坚持要用形容词的最高级来形容它。",
                "说它好，是最高级的；说它不好，也是最高级的。",
                "英格兰宝座上有一个大下巴的国王和一个容貌平庸的王后；法兰西宝座上有一个大下巴的国王和一个容貌姣好的王后。",
            )
        )

        val ReaderFixture = ReaderUiState(
            bookTitle = "双城记",
            chapter = Chapter("c1", "b1", "第一章 时代", 0, Text, Text.group(150)),
            reader = ReaderState(sentence = 4, playing = true),
            isLoading = false,
        )
    }
}
