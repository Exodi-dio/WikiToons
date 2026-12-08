package app.wikitoons.data

import android.content.Context
import app.wikitoons.core.model.Chapter

internal enum class ReadingMode(val label: String) {
    WEBTOON("Continuous vertical"),
    LEFT_TO_RIGHT("Left to right"),
    RIGHT_TO_LEFT("Right to left"),
}

internal enum class ReaderBackground(val label: String) {
    BLACK("Black"),
    GRAY("Gray"),
    WHITE("White"),
}

internal enum class ReaderFit(val label: String) {
    FIT_WIDTH("Fit width"),
    FILL_SCREEN("Fill screen"),
}

internal data class ReaderSettings(
    val mode: ReadingMode = ReadingMode.WEBTOON,
    val background: ReaderBackground = ReaderBackground.BLACK,
    val fit: ReaderFit = ReaderFit.FIT_WIDTH,
    val keepScreenOn: Boolean = true,
    val volumeKeys: Boolean = false,
    val doubleTapZoom: Boolean = true,
    val transitions: Boolean = true,
    val invertTaps: Boolean = false,
    val showPageNumber: Boolean = true,
    val preloadPages: Int = 2,
)

internal data class ReadingPosition(
    val chapterKey: String,
    val page: Int,
)

internal data class ReadingSnapshot(
    val readChapters: Map<String, Set<String>> = emptyMap(),
    val positions: Map<String, ReadingPosition> = emptyMap(),
)

internal class ReadingStore(context: Context) {
    private val preferences = context.getSharedPreferences("reading", Context.MODE_PRIVATE)

    fun snapshot(): ReadingSnapshot {
        val read = mutableMapOf<String, Set<String>>()
        val positions = mutableMapOf<String, ReadingPosition>()
        preferences.all.forEach { (key, value) ->
            when {
                key.startsWith(READ_PREFIX) && value is Set<*> -> {
                    read[key.removePrefix(READ_PREFIX)] = value.filterIsInstance<String>().toSet()
                }
                key.startsWith(POSITION_PREFIX) && value is String -> {
                    val parts = value.split('|', limit = 2)
                    val page = parts.getOrNull(1)?.toIntOrNull() ?: return@forEach
                    positions[key.removePrefix(POSITION_PREFIX)] = ReadingPosition(parts.first(), page)
                }
            }
        }
        return ReadingSnapshot(read, positions)
    }

    fun setChapterRead(seriesId: String, chapter: Chapter, read: Boolean) {
        setChapterRead(seriesId, chapter.readingKey, read)
    }

    fun setChapterRead(seriesId: String, chapterKey: String, read: Boolean) {
        val key = READ_PREFIX + seriesId
        val current = preferences.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        if (read) current += chapterKey else current -= chapterKey
        preferences.edit().putStringSet(key, current).apply()
    }

    fun setPosition(seriesId: String, chapter: Chapter, page: Int) {
        preferences.edit()
            .putString(POSITION_PREFIX + seriesId, "${chapter.readingKey}|${page.coerceAtLeast(0)}")
            .apply()
    }

    fun settings(): ReaderSettings = ReaderSettings(
        mode = enumValue("mode", ReadingMode.WEBTOON),
        background = enumValue("background", ReaderBackground.BLACK),
        fit = enumValue("fit", ReaderFit.FIT_WIDTH),
        keepScreenOn = preferences.getBoolean("keep_screen_on", true),
        volumeKeys = preferences.getBoolean("volume_keys", false),
        doubleTapZoom = preferences.getBoolean("double_tap_zoom", true),
        transitions = preferences.getBoolean("transitions", true),
        invertTaps = preferences.getBoolean("invert_taps", false),
        showPageNumber = preferences.getBoolean("show_page_number", true),
        preloadPages = preferences.getInt("preload_pages", 2).coerceIn(0, 5),
    )

    fun saveSettings(settings: ReaderSettings) {
        preferences.edit()
            .putString("mode", settings.mode.name)
            .putString("background", settings.background.name)
            .putString("fit", settings.fit.name)
            .putBoolean("keep_screen_on", settings.keepScreenOn)
            .putBoolean("volume_keys", settings.volumeKeys)
            .putBoolean("double_tap_zoom", settings.doubleTapZoom)
            .putBoolean("transitions", settings.transitions)
            .putBoolean("invert_taps", settings.invertTaps)
            .putBoolean("show_page_number", settings.showPageNumber)
            .putInt("preload_pages", settings.preloadPages)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumValue(key: String, default: T): T {
        val value = preferences.getString(key, default.name)
        return enumValues<T>().firstOrNull { it.name == value } ?: default
    }

    private companion object {
        const val READ_PREFIX = "read:"
        const val POSITION_PREFIX = "position:"
    }
}
