package app.wikitoons.data

import android.content.Context
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

internal enum class ReadingMode(val label: String) {
    WEBTOON("Long strip"),
    WEBTOON_GAPS("Long strip with gaps"),
    PAGED_VERTICAL("Paged vertical"),
    LEFT_TO_RIGHT("Paged (left to right)"),
    RIGHT_TO_LEFT("Paged (right to left)"),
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
    val preloadPages: Int = 3,
)

internal data class ReadingPosition(
    val chapterKey: String,
    val page: Int,
    val pageCount: Int = 0,
)

internal data class ReadingHistoryEntry(
    val series: Series,
    val chapter: Chapter,
    val page: Int,
    val pageCount: Int,
    val openedAt: Instant,
) {
    val key: String get() = "${series.id}:${chapter.readingKey}"
}

internal data class ReadingSnapshot(
    val readChapters: Map<String, Set<String>> = emptyMap(),
    val bookmarks: Map<String, Set<String>> = emptyMap(),
    val positions: Map<String, ReadingPosition> = emptyMap(),
    val startedAt: Map<String, Long> = emptyMap(),
    val history: List<ReadingHistoryEntry> = emptyList(),
)

internal class ReadingStore(context: Context) {
    private val preferences = context.getSharedPreferences("reading", Context.MODE_PRIVATE)

    fun snapshot(): ReadingSnapshot {
        val read = mutableMapOf<String, Set<String>>()
        val bookmarks = mutableMapOf<String, Set<String>>()
        val positions = mutableMapOf<String, ReadingPosition>()
        val started = mutableMapOf<String, Long>()
        preferences.all.forEach { (key, value) ->
            when {
                key.startsWith(READ_PREFIX) && value is Set<*> -> {
                    read[key.removePrefix(READ_PREFIX)] = value.filterIsInstance<String>().toSet()
                }
                key.startsWith(BOOKMARK_PREFIX) && value is Set<*> -> {
                    bookmarks[key.removePrefix(BOOKMARK_PREFIX)] = value.filterIsInstance<String>().toSet()
                }
                key.startsWith(POSITION_PREFIX) && value is String -> {
                    val parts = value.split('|')
                    val page = parts.getOrNull(1)?.toIntOrNull() ?: return@forEach
                    positions[key.removePrefix(POSITION_PREFIX)] = ReadingPosition(
                        chapterKey = parts.first(),
                        page = page,
                        pageCount = parts.getOrNull(2)?.toIntOrNull() ?: 0,
                    )
                }
                key.startsWith(STARTED_PREFIX) && value is Long -> started[key.removePrefix(STARTED_PREFIX)] = value
            }
        }
        return ReadingSnapshot(read, bookmarks, positions, started, readHistory())
    }

    fun setChapterRead(seriesId: String, chapter: Chapter, read: Boolean) =
        setChapterRead(seriesId, chapter.readingKey, read)

    fun setChapterRead(seriesId: String, chapterKey: String, read: Boolean) =
        setChaptersRead(seriesId, setOf(chapterKey), read)

    fun setChaptersRead(seriesId: String, chapterKeys: Set<String>, read: Boolean) {
        updateStringSet(READ_PREFIX + seriesId, chapterKeys, read)
    }

    fun setChapterBookmark(seriesId: String, chapter: Chapter, bookmarked: Boolean) =
        setChaptersBookmark(seriesId, setOf(chapter.readingKey), bookmarked)

    fun setChaptersBookmark(seriesId: String, chapterKeys: Set<String>, bookmarked: Boolean) {
        updateStringSet(BOOKMARK_PREFIX + seriesId, chapterKeys, bookmarked)
    }

    private fun updateStringSet(key: String, values: Set<String>, add: Boolean) {
        val current = preferences.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        if (add) current += values else current -= values
        preferences.edit().putStringSet(key, current).apply()
    }

    fun setPosition(series: Series, chapter: Chapter, page: Int, pageCount: Int) {
        val now = System.currentTimeMillis()
        preferences.edit()
            .putString(POSITION_PREFIX + series.id, "${chapter.readingKey}|${page.coerceAtLeast(0)}|$pageCount")
            .putLong(STARTED_PREFIX + series.id, preferences.getLong(STARTED_PREFIX + series.id, now))
            .apply()
        val history = readHistory().filterNot { it.series.id == series.id && it.chapter.readingKey == chapter.readingKey }
        val entry = ReadingHistoryEntry(series, chapter, page.coerceAtLeast(0), pageCount, Instant.ofEpochMilli(now))
        writeHistory(listOf(entry) + history)
    }

    fun deleteHistory(keys: Set<String>) {
        writeHistory(readHistory().filterNot { it.key in keys })
    }

    private fun readHistory(): List<ReadingHistoryEntry> {
        val raw = preferences.getString(HISTORY_KEY, null) ?: return emptyList()
        return runCatching {
            JSONArray(raw).toList { item ->
                ReadingHistoryEntry(
                    series = item.getJSONObject("series").toSeries(),
                    chapter = item.getJSONObject("chapter").toHistoryChapter(),
                    page = item.optInt("page"),
                    pageCount = item.optInt("pageCount"),
                    openedAt = Instant.ofEpochMilli(item.getLong("openedAt")),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun writeHistory(entries: List<ReadingHistoryEntry>) {
        val array = JSONArray()
        entries.take(100).forEach { entry ->
            array.put(
                JSONObject()
                    .put("series", entry.series.toJson())
                    .put("chapter", entry.chapter.toHistoryJson())
                    .put("page", entry.page)
                    .put("pageCount", entry.pageCount)
                    .put("openedAt", entry.openedAt.toEpochMilli()),
            )
        }
        preferences.edit().putString(HISTORY_KEY, array.toString()).apply()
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
        preloadPages = preferences.getInt("preload_pages", 3).coerceIn(0, 5),
    )

    fun hasSettingsOverride(seriesId: String): Boolean = preferences.contains(SETTINGS_PREFIX + seriesId)

    fun settingsFor(seriesId: String): ReaderSettings {
        val global = settings()
        val raw = preferences.getString(SETTINGS_PREFIX + seriesId, null) ?: return global
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return global
        return ReaderSettings(
            mode = json.enumSetting("mode", global.mode),
            background = json.enumSetting("background", global.background),
            fit = json.enumSetting("fit", global.fit),
            keepScreenOn = json.optBoolean("keepScreenOn", global.keepScreenOn),
            volumeKeys = json.optBoolean("volumeKeys", global.volumeKeys),
            doubleTapZoom = json.optBoolean("doubleTapZoom", global.doubleTapZoom),
            transitions = json.optBoolean("transitions", global.transitions),
            invertTaps = json.optBoolean("invertTaps", global.invertTaps),
            showPageNumber = json.optBoolean("showPageNumber", global.showPageNumber),
            preloadPages = json.optInt("preloadPages", global.preloadPages).coerceIn(0, 5),
        )
    }

    fun saveSettings(seriesId: String, settings: ReaderSettings) {
        val json = JSONObject()
            .put("mode", settings.mode.name)
            .put("background", settings.background.name)
            .put("fit", settings.fit.name)
            .put("keepScreenOn", settings.keepScreenOn)
            .put("volumeKeys", settings.volumeKeys)
            .put("doubleTapZoom", settings.doubleTapZoom)
            .put("transitions", settings.transitions)
            .put("invertTaps", settings.invertTaps)
            .put("showPageNumber", settings.showPageNumber)
            .put("preloadPages", settings.preloadPages)
        preferences.edit().putString(SETTINGS_PREFIX + seriesId, json.toString()).apply()
    }

    fun clearSettingsOverride(seriesId: String) {
        preferences.edit().remove(SETTINGS_PREFIX + seriesId).apply()
    }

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

    private inline fun <reified T : Enum<T>> JSONObject.enumSetting(key: String, default: T): T {
        val value = optString(key, default.name)
        return enumValues<T>().firstOrNull { it.name == value } ?: default
    }

    private inline fun <reified T : Enum<T>> enumValue(key: String, default: T): T {
        val value = preferences.getString(key, default.name)
        return enumValues<T>().firstOrNull { it.name == value } ?: default
    }

    private companion object {
        const val READ_PREFIX = "read:"
        const val BOOKMARK_PREFIX = "bookmark:"
        const val POSITION_PREFIX = "position:"
        const val STARTED_PREFIX = "started:"
        const val HISTORY_KEY = "history_entries_v1"
        const val SETTINGS_PREFIX = "title_reader:"
    }
}

private fun Chapter.toHistoryJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("number", number?.toPlainString())
    .put("volume", volume)
    .put("publishedAt", publishedAt?.toEpochMilli())
    .put("url", url)
    .put("providerId", providerId)

private fun JSONObject.toHistoryChapter(): Chapter = Chapter(
    id = getString("id"),
    title = getString("title"),
    number = stringOrNull("number")?.toBigDecimalOrNull(),
    volume = if (has("volume") && !isNull("volume")) optInt("volume") else null,
    publishedAt = if (has("publishedAt") && !isNull("publishedAt")) Instant.ofEpochMilli(getLong("publishedAt")) else null,
    url = getString("url"),
    providerId = stringOrNull("providerId"),
)
