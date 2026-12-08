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

    fun save(updates: List<ChapterUpdate>) {
        val array = JSONArray()
        updates.sortedByDescending { it.chapter.publishedAt ?: Instant.EPOCH }.take(100).forEach { update ->
            array.put(
                JSONObject()
                    .put("series", update.series.toJson())
                    .put("chapter", update.chapter.toJson()),
            )
        }
        preferences.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    private companion object {
        const val KEY_ITEMS = "items"
    }
}

private fun Chapter.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("number", number?.toPlainString())
    .put("volume", volume)
    .put("publishedAt", publishedAt?.toEpochMilli())
    .put("url", url)
    .put("providerId", providerId)

private fun JSONObject.toChapter(): Chapter = Chapter(
    id = getString("id"),
    title = getString("title"),
    number = stringOrNull("number")?.toBigDecimalOrNull(),
    volume = if (has("volume") && !isNull("volume")) optInt("volume") else null,
    publishedAt = if (has("publishedAt") && !isNull("publishedAt")) Instant.ofEpochMilli(getLong("publishedAt")) else null,
    url = getString("url"),
    providerId = stringOrNull("providerId"),
)
