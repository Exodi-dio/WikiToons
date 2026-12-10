package app.wikitoons.ui

import app.wikitoons.core.match.TitleNormalizer
import app.wikitoons.core.metadata.CatalogDeduplicator
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

internal class SavedWorkIndex(private val works: List<Series>) {
    private val ids = works.mapTo(HashSet()) { it.id }
    private val externalIds = works.flatMapTo(HashSet()) { work ->
        work.externalIds.map { identityKey(it.namespace, it.value) }
    }
    private val titles = works.flatMapTo(HashSet()) { work ->
        work.allTitles.map(TitleNormalizer::normalize).filter { it.isNotEmpty() }
    }

    fun contains(series: Series): Boolean = find(series) != null

    fun find(series: Series): Series? {
        val possibleMatch = series.id in ids ||
            series.externalIds.any { identityKey(it.namespace, it.value) in externalIds } ||
            series.allTitles.any { TitleNormalizer.normalize(it) in titles }
        if (!possibleMatch) return null
        return works.firstOrNull { CatalogDeduplicator.areSameWork(it, series) }
    }

    private fun identityKey(namespace: String, value: String) = "${namespace.lowercase()}:${value.lowercase()}"
}

internal fun List<Series>.withGenre(genre: String?): List<Series> {
    if (genre == null) return this
    return filter { item -> item.genres.any { it.equals(genre, ignoreCase = true) } }
}

internal fun List<Series>.matchingLibraryQuery(query: String): List<Series> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return filter { series -> series.allTitles.any { title -> title.contains(needle, ignoreCase = true) } }
}

internal fun suggestionsFor(feed: List<Series>, series: Series): List<Series> {
    val candidates = feed.filter { candidate ->
        candidate.id != series.id && if (series.kind == SeriesKind.MANGA) {
            candidate.kind == SeriesKind.MANGA
        } else {
            candidate.kind != SeriesKind.MANGA
        }
    }
    val related = candidates.filter { candidate -> candidate.genres.any { it in series.genres } }
        .sortedWith(
            compareByDescending<Series> { candidate -> candidate.genres.count { it in series.genres } }
                .thenByDescending { it.popularity ?: 0L },
        )
    val sameKind = candidates.filter { it.kind == series.kind }
    return (related + sameKind + candidates).distinctBy { it.id }.take(12)
}

internal fun recommendedForYou(feed: List<Series>, library: List<Series>): List<Series> {
    val preferredGenres = library.flatMap { it.genres }.groupingBy { it }.eachCount()
    val saved = SavedWorkIndex(library)
    val candidates = feed.filterNot(saved::contains)
    if (preferredGenres.isEmpty()) return candidates.sortedByDescending { discoveryScore(it, library) }
    val related = candidates.filter { item -> item.genres.any(preferredGenres::containsKey) }
    return if (related.isEmpty()) candidates else related.sortedByDescending { discoveryScore(it, library) }
}

internal fun recommendationsAbout(feed: List<Series>, seed: Series, library: List<Series>): List<Series> {
    val saved = SavedWorkIndex(library + seed)
    return feed.filterNot(saved::contains)
        .filter { candidate ->
            if (seed.kind == SeriesKind.MANGA) candidate.kind == SeriesKind.MANGA else candidate.kind != SeriesKind.MANGA
        }
        .map { candidate -> candidate to affinityScore(candidate, seed) }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .map { it.first }
        .distinctBy { it.id }
}

private fun discoveryScore(candidate: Series, library: List<Series>): Int {
    val genreScore = library.flatMap { it.genres }.groupingBy { it }.eachCount().entries.sumOf { (genre, count) ->
        if (candidate.genres.any { it.equals(genre, ignoreCase = true) }) count * 5 else 0
    }
    val kindScore = if (library.any { it.kind == candidate.kind }) 3 else 0
    val creatorScore = if ((library.flatMap { it.authors + it.artists }.toSet() intersect (candidate.authors + candidate.artists)).isNotEmpty()) 3 else 0
    val ratingScore = (candidate.score?.tenPoint?.toInt() ?: 6) / 2
    return genreScore + kindScore + creatorScore + ratingScore + if (candidate.popularity != null) 1 else 0
}

private fun affinityScore(candidate: Series, seed: Series): Int {
    val sharedGenres = (candidate.genres intersect seed.genres).size
    val sharedCreators = ((candidate.authors + candidate.artists) intersect (seed.authors + seed.artists)).size
    val sameKind = if (candidate.kind == seed.kind) 4 else 0
    val rating = (candidate.score?.tenPoint?.toInt() ?: 6) / 3
    return sharedGenres * 6 + sharedCreators * 4 + sameKind + rating
}
