package app.wikitoons.core.provider

import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

enum class Coverage {
    GENERAL_MANHWA,
    GENERAL_MANHUA,
    GENERAL_MANGA,
    ADULT,
}

data class ProviderDefinition(
    val id: String,
    val displayName: String,
    val coverage: Set<Coverage>,
    val defaultContentRating: ContentRating,
    val priority: Int,
) {
    fun supports(series: Series): Boolean {
        if (series.contentRating == ContentRating.ADULT) return Coverage.ADULT in coverage
        if (Coverage.ADULT in coverage) return false
        return when (series.kind) {
            SeriesKind.MANGA -> Coverage.GENERAL_MANGA in coverage
            SeriesKind.MANHWA -> Coverage.GENERAL_MANHWA in coverage
            SeriesKind.MANHUA -> Coverage.GENERAL_MANHUA in coverage
            SeriesKind.UNKNOWN -> coverage.any {
                it == Coverage.GENERAL_MANGA || it == Coverage.GENERAL_MANHWA || it == Coverage.GENERAL_MANHUA
            }
            SeriesKind.COMIC -> false
        }
    }

    fun priorityFor(series: Series): Int = priority
}

object ProviderPortfolio {
    val all = listOf(
        ProviderDefinition(
            id = "ASURASCANS",
            displayName = "AsuraComic",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.MATURE,
            priority = 130,
        ),
        ProviderDefinition(
            id = "FLAMECOMICS",
            displayName = "FlameComics",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.MATURE,
            priority = 120,
        ),
        ProviderDefinition(
            id = "WEBTOONS_EN",
            displayName = "WEBTOONS",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 110,
        ),
        ProviderDefinition(
            id = "WEEBCENTRAL",
            displayName = "Weeb Central",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.MATURE,
            priority = 100,
        ),
        ProviderDefinition(
            id = "MANGAFIRE_EN",
            displayName = "MangaFire",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA, Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 90,
        ),
        ProviderDefinition(
            id = "TOONILY",
            displayName = "Toonily",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 85,
        ),
        ProviderDefinition(
            id = "MANHWA18CC",
            displayName = "Manhwa18.cc",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 84,
        ),
        ProviderDefinition(
            id = "ALLPORN_COMIC",
            displayName = "AllPornComic",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 83,
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): ProviderDefinition? = byId[id]

    fun isAllowed(id: String): Boolean = byId.containsKey(id)
}
