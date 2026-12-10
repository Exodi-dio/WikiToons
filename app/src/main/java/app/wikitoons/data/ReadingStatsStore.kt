package app.wikitoons.data

import android.content.Context
import android.os.SystemClock
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import app.wikitoons.core.reading.DailyReadingActivity
import app.wikitoons.core.reading.ReadingStatisticsCalculator
import app.wikitoons.core.reading.ReadingSummary
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class TitleReadingStats(
    val series: Series,
    val activeMillis: Long,
    val uniquePages: Int,
    val chaptersRead: Int,
    val lastReadAt: Instant?,
    val lastChapter: String?,
    val lastPage: Int,
    val pageCount: Int,
)

internal data class ReadingStatsSnapshot(
    val summary: ReadingSummary = ReadingSummary(0, 0, 0, 0, 0, 0),
    val days: List<DailyReadingActivity> = emptyList(),
    val titles: List<TitleReadingStats> = emptyList(),
    val chaptersRead: Int = 0,
)

/** Active time uses monotonic, lifecycle-bound heartbeats and is never restored across processes. */
internal class ReadingStatsStore(context: Context) {
    private val preferences = context.getSharedPreferences("reading_stats", Context.MODE_PRIVATE)
    private var session: ReadingSession? = null

    @Synchronized
    fun record(
        series: Series,
        chapter: Chapter,
        page: Int,
        pageCount: Int,
        active: Boolean,
        elapsedRealtime: Long = SystemClock.elapsedRealtime(),
        wallTime: Long = System.currentTimeMillis(),
    ) {
        if (!active) {
            stop(elapsedRealtime, wallTime)
            return
        }
        val previous = session
        val key = "${series.id}:${chapter.readingKey}"
        if (previous != null && previous.key != key) closeSession(previous, elapsedRealtime, wallTime)
        val current = session
        if (current != null && current.key == key) {
            val elapsed = activeElapsed(current, elapsedRealtime)
            if (elapsed > 0) addActivity(current.series, current.chapter, current.page, current.pageCount, current.wallTime, elapsed)
        }

        if (pageCount > 0 && page in 0 until pageCount) {
            val pagesKey = PAGES_PREFIX + series.id
            val pages = preferences.getStringSet(pagesKey, emptySet()).orEmpty().toMutableSet()
            if (pages.add("${chapter.readingKey}:$page")) {
                preferences.edit().putStringSet(pagesKey, pages).apply()
                updateDay(Instant.ofEpochMilli(wallTime).atZone(ZoneId.systemDefault()).toLocalDate(), 0, 1)
            }
            if (page == pageCount - 1) {
                val completedKey = COMPLETIONS_PREFIX + series.id
                val completed = preferences.getStringSet(completedKey, emptySet()).orEmpty().toMutableSet()
                if (completed.add(chapter.readingKey)) {
                    preferences.edit().putStringSet(completedKey, completed).apply()
                }
            }
        }
        session = ReadingSession(key, series, chapter, page, pageCount, elapsedRealtime, wallTime)
    }

    @Synchronized
    fun stop(
        elapsedRealtime: Long = SystemClock.elapsedRealtime(),
        wallTime: Long = System.currentTimeMillis(),
    ) {
        session?.let { closeSession(it, elapsedRealtime, wallTime) }
        session = null
    }

    @Synchronized
    fun clear() {
        session = null
        preferences.edit().clear().apply()
    }

    fun snapshot(): ReadingStatsSnapshot {
        val days = readDays().filter { it.activeReadingMillis > 0 || it.uniquePagesRead > 0 }
        val titles = readTitles().map { title ->
            title.copy(
                uniquePages = preferences.getStringSet(PAGES_PREFIX + title.series.id, emptySet()).orEmpty().size,
                chaptersRead = preferences.getStringSet(COMPLETIONS_PREFIX + title.series.id, emptySet()).orEmpty().size,
            )
        }.sortedByDescending { it.lastReadAt ?: Instant.EPOCH }
        return ReadingStatsSnapshot(
            summary = ReadingStatisticsCalculator.calculate(days, LocalDate.now()),
            days = days,
            titles = titles,
            chaptersRead = titles.sumOf { it.chaptersRead },
        )
    }

    private fun closeSession(session: ReadingSession, elapsedRealtime: Long, wallTime: Long) {
        val elapsed = activeElapsed(session, elapsedRealtime)
        if (elapsed > 0) {
            addActivity(session.series, session.chapter, session.page, session.pageCount, session.wallTime, elapsed)
        }
        updateTitle(session.series, session.chapter, session.page, session.pageCount, wallTime, 0)
    }

    private fun activeElapsed(session: ReadingSession, now: Long): Long =
        (now - session.lastElapsedRealtime).coerceIn(0, MAX_ACTIVE_GAP_MILLIS)

    private fun addActivity(
        series: Series,
        chapter: Chapter,
        page: Int,
        pageCount: Int,
        timestamp: Long,
        activeMillis: Long,
    ) {
        val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        updateDay(date, activeMillis, 0)
        updateTitle(series, chapter, page, pageCount, timestamp, activeMillis)
    }

    private fun updateTitle(
        series: Series,
        chapter: Chapter,
        page: Int,
        pageCount: Int,
        timestamp: Long,
        activeMillis: Long,
    ) {
        val titles = readTitles().toMutableList()
        val index = titles.indexOfFirst { it.series.id == series.id }
        val current = titles.getOrNull(index)
        val updated = TitleReadingStats(
            series = series,
            activeMillis = (current?.activeMillis ?: 0) + activeMillis,
            uniquePages = current?.uniquePages ?: 0,
            chaptersRead = current?.chaptersRead ?: 0,
            lastReadAt = Instant.ofEpochMilli(timestamp),
            lastChapter = chapter.number?.stripTrailingZeros()?.toPlainString()?.let { "Chapter $it" } ?: chapter.title,
            lastPage = page.coerceAtLeast(0),
            pageCount = pageCount.coerceAtLeast(0),
        )
        if (index >= 0) titles[index] = updated else titles += updated
        val array = JSONArray()
        titles.forEach { title ->
            array.put(
                JSONObject()
                    .put("series", title.series.toJson())
                    .put("activeMillis", title.activeMillis)
                    .put("lastReadAt", title.lastReadAt?.toEpochMilli())
                    .put("lastChapter", title.lastChapter)
                    .put("lastPage", title.lastPage)
                    .put("pageCount", title.pageCount),
            )
        }
        preferences.edit().putString(KEY_TITLES, array.toString()).apply()
    }

    private fun readTitles(): List<TitleReadingStats> {
        val raw = preferences.getString(KEY_TITLES, null) ?: return emptyList()
        return runCatching {
            JSONArray(raw).toList { item ->
                TitleReadingStats(
                    series = item.getJSONObject("series").toSeries(),
                    activeMillis = item.optLong("activeMillis").coerceAtLeast(0),
                    uniquePages = 0,
                    chaptersRead = 0,
                    lastReadAt = if (item.isNull("lastReadAt")) null else Instant.ofEpochMilli(item.getLong("lastReadAt")),
                    lastChapter = item.stringOrNull("lastChapter"),
                    lastPage = item.optInt("lastPage").coerceAtLeast(0),
                    pageCount = item.optInt("pageCount").coerceAtLeast(0),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun updateDay(date: LocalDate, activeMillis: Long, pages: Int) {
        val days = readDays().toMutableList()
        val index = days.indexOfFirst { it.date == date }
        val current = days.getOrNull(index)
        val updated = DailyReadingActivity(
            date = date,
            activeReadingMillis = (current?.activeReadingMillis ?: 0) + activeMillis,
            uniquePagesRead = (current?.uniquePagesRead ?: 0) + pages,
        )
        if (index >= 0) days[index] = updated else days += updated
        val array = JSONArray()
        days.sortedBy { it.date }.forEach { day ->
            array.put(
                JSONObject()
                    .put("date", day.date.toString())
                    .put("activeMillis", day.activeReadingMillis)
                    .put("pages", day.uniquePagesRead),
            )
        }
        preferences.edit().putString(KEY_DAYS, array.toString()).apply()
    }

    private fun readDays(): List<DailyReadingActivity> {
        val raw = preferences.getString(KEY_DAYS, null) ?: return emptyList()
        return runCatching {
            JSONArray(raw).toList { item ->
                DailyReadingActivity(
                    date = LocalDate.parse(item.getString("date")),
                    activeReadingMillis = item.optLong("activeMillis").coerceAtLeast(0),
                    uniquePagesRead = item.optInt("pages").coerceAtLeast(0),
                )
            }
        }.getOrDefault(emptyList())
    }

    private data class ReadingSession(
        val key: String,
        val series: Series,
        val chapter: Chapter,
        val page: Int,
        val pageCount: Int,
        val lastElapsedRealtime: Long,
        val wallTime: Long,
    )

    private companion object {
        const val KEY_DAYS = "days_v1"
        const val KEY_TITLES = "titles_v1"
        const val PAGES_PREFIX = "pages:"
        const val COMPLETIONS_PREFIX = "completions:"
        const val MAX_ACTIVE_GAP_MILLIS = 20_000L
    }
}
