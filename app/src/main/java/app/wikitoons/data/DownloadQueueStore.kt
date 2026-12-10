package app.wikitoons.data

import android.content.Context
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

internal class DownloadQueueStore(context: Context) {
    private val preferences = context.getSharedPreferences("download_queue", Context.MODE_PRIVATE)
    private val mutableTasks = MutableStateFlow(readTasks())
    val tasks: StateFlow<List<DownloadItem>> = mutableTasks.asStateFlow()

    init {
        preferences.registerOnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_ITEMS || key == null) mutableTasks.value = readTasks()
        }
    }

    fun all(): List<DownloadItem> = readTasks()

    @Synchronized
    fun replace(tasks: List<DownloadItem>) {
        val array = JSONArray()
        tasks.forEach { item ->
            array.put(
                JSONObject()
                    .put("series", item.series.toJson())
                    .put("chapter", item.chapter.toJson())
                    .put("progress", item.progress.toDouble())
                    .put("status", item.status.name)
                    .put("attempts", item.attempts)
                    .put("error", item.error),
            )
        }
        preferences.edit().putString(KEY_ITEMS, array.toString()).apply()
        mutableTasks.value = tasks
    }

    @Synchronized
    fun update(key: String, transform: (DownloadItem) -> DownloadItem) {
        replace(all().map { if (it.key == key) transform(it) else it })
    }

    private fun readTasks(): List<DownloadItem> {
        val raw = preferences.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            JSONArray(raw).toList { item ->
                val series = item.getJSONObject("series").toSeries()
                val chapter = item.getJSONObject("chapter").toChapter()
                DownloadItem(
                    series = series,
                    chapter = chapter,
                    progress = item.optDouble("progress").toFloat().coerceIn(0f, 1f),
                    status = item.optString("status").toDownloadStatus(),
                    attempts = item.optInt("attempts").coerceAtLeast(0),
                    error = item.stringOrNull("error"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun String.toDownloadStatus(): DownloadStatus =
        DownloadStatus.entries.firstOrNull { it.name == this } ?: DownloadStatus.QUEUED

    private companion object {
        const val KEY_ITEMS = "items_v1"
    }
}
