package app.wikitoons.data

import android.content.Context

internal enum class LibrarySort(val label: String) {
    RECENTLY_ADDED("Recently added"),
    TITLE("Title"),
    LAST_READ("Last read"),
    PROGRESS("Reading progress"),
}

internal data class LibraryOrganizationSnapshot(
    val collections: Set<String> = emptySet(),
    val assignments: Map<String, String> = emptyMap(),
    val sort: LibrarySort = LibrarySort.RECENTLY_ADDED,
)

internal class LibraryOrganization(context: Context) {
    private val preferences = context.getSharedPreferences("library_organization", Context.MODE_PRIVATE)

    fun snapshot(): LibraryOrganizationSnapshot {
        val assignments = preferences.all.mapNotNull { (key, value) ->
            if (key.startsWith(COLLECTION_PREFIX) && value is String) {
                key.removePrefix(COLLECTION_PREFIX) to value
            } else {
                null
            }
        }.toMap()
        return LibraryOrganizationSnapshot(
            collections = preferences.getStringSet(KEY_COLLECTIONS, emptySet()).orEmpty().toSortedSet(String.CASE_INSENSITIVE_ORDER),
            assignments = assignments,
            sort = LibrarySort.entries.firstOrNull { it.name == preferences.getString(KEY_SORT, null) }
                ?: LibrarySort.RECENTLY_ADDED,
        )
    }

    fun createCollection(name: String): String {
        val clean = name.trim().take(MAX_NAME_LENGTH)
        require(clean.isNotEmpty()) { "Collection name cannot be empty" }
        val collections = snapshot().collections
        require(collections.none { it.equals(clean, ignoreCase = true) }) { "Collection already exists" }
        preferences.edit().putStringSet(KEY_COLLECTIONS, collections + clean).apply()
        return clean
    }

    fun assign(seriesId: String, collection: String?) {
        val editor = preferences.edit()
        if (collection == null) editor.remove(COLLECTION_PREFIX + seriesId)
        else editor.putString(COLLECTION_PREFIX + seriesId, collection)
        editor.apply()
    }

    fun deleteCollection(name: String) {
        val editor = preferences.edit().putStringSet(
            KEY_COLLECTIONS,
            snapshot().collections.filterNot { it == name }.toSet(),
        )
        snapshot().assignments.filterValues { it == name }.keys.forEach { editor.remove(COLLECTION_PREFIX + it) }
        editor.apply()
    }

    fun setSort(sort: LibrarySort) {
        preferences.edit().putString(KEY_SORT, sort.name).apply()
    }

    private companion object {
        const val KEY_COLLECTIONS = "collections"
        const val KEY_SORT = "sort"
        const val COLLECTION_PREFIX = "collection:"
        const val MAX_NAME_LENGTH = 32
    }
}
