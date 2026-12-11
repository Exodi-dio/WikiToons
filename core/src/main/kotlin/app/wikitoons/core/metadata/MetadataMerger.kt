package app.wikitoons.core.metadata

import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

object MetadataMerger {
    fun merge(primary: Series, enrichment: Series): Series {
        val displayTitle = enrichment.title.ifBlank { primary.title }
        return primary.copy(
            title = displayTitle,
            alternativeTitles = (primary.allTitles + enrichment.allTitles) - displayTitle,
            synopsis = enrichment.synopsis?.takeIf { it.isNotBlank() } ?: primary.synopsis,
            coverUrl = when {
                primary.coverLocked -> primary.coverUrl
                else -> enrichment.coverUrl ?: primary.coverUrl
            },
            coverFallbackUrl = if (primary.contentRating == ContentRating.ADULT || primary.coverLocked) {
                enrichment.coverFallbackUrl ?: primary.coverUrl ?: enrichment.coverUrl
            } else {
                primary.coverUrl ?: enrichment.coverFallbackUrl ?: primary.coverFallbackUrl ?: enrichment.coverUrl
            },
            kind = primary.kind.takeIf { it != SeriesKind.UNKNOWN } ?: enrichment.kind,
            contentRating = maxOf(primary.contentRating, enrichment.contentRating),
            genres = primary.genres + enrichment.genres,
            authors = primary.authors.ifEmpty { enrichment.authors },
            artists = primary.artists.ifEmpty { enrichment.artists },
            status = preferredStatus(primary.status, enrichment.status),
            year = primary.year ?: enrichment.year,
            externalIds = primary.externalIds + enrichment.externalIds,
            score = enrichment.score ?: primary.score,
            popularity = maxOf(primary.popularity ?: 0L, enrichment.popularity ?: 0L).takeIf { it > 0L },
            rank = if (primary.contentRating == ContentRating.ADULT) null else enrichment.rank ?: primary.rank,
        )
    }

    private fun preferredStatus(primary: String?, enrichment: String?): String? = when {
        statusPriority(enrichment) >= statusPriority(primary) -> enrichment ?: primary
        else -> primary
    }

    private fun statusPriority(status: String?): Int {
        val value = status?.lowercase().orEmpty()
        return when {
            "hiatus" in value || "cancel" in value || "discontinu" in value -> 4
            "complete" in value || "finished" in value -> 4
            "ongoing" in value || "releasing" in value || "publishing" in value -> 2
            "upcoming" in value || "not yet" in value -> 1
            else -> 0
        }
    }
}
