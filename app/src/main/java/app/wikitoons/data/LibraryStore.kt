package app.wikitoons.data

import android.content.Context
import app.wikitoons.core.model.Series
import org.json.JSONArray

class LibraryStore(context: Context) {
    private val preferences = context.getSharedPreferences("saved_library", Context.MODE_PRIVATE)

    fun all(): List<Series> {
        val raw = preferences.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            JSONArray(raw).toList { it.toSeries() }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun toggle(series: Series): Boolean {
        val (updated, saved) = SavedSeries.toggle(all(), series)
        write(updated)
        return saved
    }

    @Synchronized
    fun update(series: Series) {
        val current = all()
        if (current.none { it.id == series.id }) return
        write(SavedSeries.update(current, series))
    }

    private fun write(series: List<Series>) {
        val items = JSONArray()
        series.forEach { items.put(it.toJson()) }
        preferences.edit().putString(KEY_ITEMS, items.toString()).apply()
    }

    private companion object {
        const val KEY_ITEMS = "items"
    }
}
