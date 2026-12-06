package app.wikitoons.ui

import app.wikitoons.core.model.Series

internal fun List<Series>.withGenre(genre: String?): List<Series> {
    if (genre == null) return this
    return filter { item -> item.genres.any { it.equals(genre, ignoreCase = true) } }
}

internal fun List<Series>.matchingLibraryQuery(query: String): List<Series> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return filter { series -> series.allTitles.any { title -> title.contains(needle, ignoreCase = true) } }
}

internal fun recommendedForYou(feed: List<Series>, library: List<Series>): List<Series> {
    val savedIds = library.mapTo(HashSet()) { it.id }
    val preferredGenres = library.flatMap { it.genres }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key }
        .toSet()
    val candidates = feed.filterNot { it.id in savedIds }
    if (preferredGenres.isEmpty()) return candidates
    return candidates.filter { item -> item.genres.any { it in preferredGenres } }.ifEmpty { candidates }
}
