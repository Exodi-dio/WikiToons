package app.wikitoons.data

import android.content.Context
import app.wikitoons.core.metadata.CatalogDeduplicator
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

    fun canonicalAll(): List<Series> = CatalogDeduplicator.deduplicate(all())

    @Synchronized
    fun toggle(series: Series): Boolean {
        val (updated, saved) = SavedSeries.toggle(canonicalAll(), series)
        write(updated)
        val editor = preferences.edit()
        if (saved) {
            if (!preferences.contains(ADDED_PREFIX + series.id)) {
                editor.putLong(ADDED_PREFIX + series.id, System.currentTimeMillis())
            }
        } else {
            editor.remove(ADDED_PREFIX + series.id)
        }
        editor.apply()
        return saved
    }

    fun addedAt(): Map<String, Long> = preferences.all.mapNotNull { (key, value) ->
        if (key.startsWith(ADDED_PREFIX) && value is Long) key.removePrefix(ADDED_PREFIX) to value else null
    }.toMap()

    @Synchronized
    fun update(series: Series) {
        val current = canonicalAll()
        if (current.none { CatalogDeduplicator.areSameWork(it, series) }) return
        write(SavedSeries.update(current, series))
    }

    private fun write(series: List<Series>) {
        val items = JSONArray()
        series.forEach { items.put(it.toJson()) }
        preferences.edit().putString(KEY_ITEMS, items.toString()).apply()
    }

    private companion object {
        const val KEY_ITEMS = "items"
        const val ADDED_PREFIX = "added:"
    }
}
