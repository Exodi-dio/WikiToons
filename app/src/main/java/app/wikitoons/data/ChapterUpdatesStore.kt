package app.wikitoons.data

import android.content.Context
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

internal data class ChapterUpdate(
    val series: Series,
    val chapter: Chapter,
)

internal class ChapterUpdatesStore(context: Context) {
    private val preferences = context.getSharedPreferences("chapter_updates", Context.MODE_PRIVATE)

    fun all(): List<ChapterUpdate> {
        val raw = preferences.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            JSONArray(raw).toList { item ->
                ChapterUpdate(
                    series = item.getJSONObject("series").toSeries(),
                    chapter = item.getJSONObject("chapter").toChapter(),
                )
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun save(updates: List<ChapterUpdate>): List<ChapterUpdate> {
        val sorted = updates.sortedByDescending { it.chapter.publishedAt ?: Instant.EPOCH }.take(100)
        val known = preferences.getStringSet(KEY_SEEN, emptySet()).orEmpty()
        val baselines = preferences.getStringSet(KEY_BASELINES, emptySet()).orEmpty()
        val newUpdates = sorted.filter {
            it.series.id in baselines && "${it.series.id}:${it.chapter.readingKey}" !in known
        }
        val array = JSONArray()
        sorted.forEach { update ->
            array.put(
                JSONObject()
                    .put("series", update.series.toJson())
                    .put("chapter", update.chapter.toJson()),
            )
        }
        val seen = known + sorted.map { "${it.series.id}:${it.chapter.readingKey}" }
        preferences.edit()
            .putString(KEY_ITEMS, array.toString())
            .putStringSet(KEY_SEEN, seen)
            .putStringSet(KEY_BASELINES, baselines + sorted.map { it.series.id })
            .apply()
        return newUpdates
    }

    private companion object {
        const val KEY_ITEMS = "items"
        const val KEY_SEEN = "seen"
        const val KEY_BASELINES = "title_baselines"
    }
}
