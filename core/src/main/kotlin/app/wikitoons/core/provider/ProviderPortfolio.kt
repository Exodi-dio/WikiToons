package app.wikitoons.core.provider

import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

enum class Coverage {
    ACTION,
    ROMANCE,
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

    fun priorityFor(series: Series): Int {
        val genreBoost = when {
            Coverage.ACTION in coverage && series.genres.any { it.equals("Action", true) } -> 8
            Coverage.ROMANCE in coverage && series.genres.any { it.equals("Romance", true) } -> 8
            else -> 0
        }
        return priority + genreBoost
    }
}

object ProviderPortfolio {
    val all = listOf(
        ProviderDefinition(
            id = "ASURASCANS",
            displayName = "AsuraComic",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 150,
        ),
        ProviderDefinition(
            id = "FLAMECOMICS",
            displayName = "FlameComics",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 145,
        ),
        ProviderDefinition(
            id = "VORTEXSCANS",
            displayName = "VortexScans",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 104,
        ),
        ProviderDefinition(
            id = "VIOLETSCANS",
            displayName = "VioletScans",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ROMANCE),
            defaultContentRating = ContentRating.GENERAL,
            priority = 106,
        ),
        ProviderDefinition(
            id = "TOPMANHUA",
            displayName = "ManhuaTop",
            coverage = setOf(Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 110,
        ),
        ProviderDefinition(
            id = "WEBTOONS_EN",
            displayName = "WEBTOONS",
            coverage = setOf(Coverage.GENERAL_MANHWA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 160,
        ),
        ProviderDefinition(
            id = "RESETSCANS",
            displayName = "ResetScans",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 100,
        ),
        ProviderDefinition(
            id = "MANGADEX",
            displayName = "MangaDex",
            coverage = setOf(Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 118,
        ),
        ProviderDefinition(
            id = "MANGAKATANA",
            displayName = "MangaKatana",
            coverage = setOf(Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 94,
        ),
        ProviderDefinition(
            id = "MANGAPLUSPARSER_EN",
            displayName = "MANGA Plus",
            coverage = setOf(Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 120,
        ),
        ProviderDefinition(
            id = "MANGAKAKALOT",
            displayName = "Mangakakalot",
            coverage = setOf(Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 90,
        ),
        ProviderDefinition(
            id = "MANHUAPLUS",
            displayName = "ManhuaPlus",
            coverage = setOf(Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 112,
        ),
        ProviderDefinition(
            id = "MANHUAUS",
            displayName = "ManhuaUs",
            coverage = setOf(Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 108,
        ),
        ProviderDefinition(
            id = "MANHUAHOT",
            displayName = "ManhuaHot",
            coverage = setOf(Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 104,
        ),
        ProviderDefinition(
            id = "MANHUAFAST",
            displayName = "ManhuaFast",
            coverage = setOf(Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 100,
        ),
        ProviderDefinition(
            id = "ROKARICOMICS",
            displayName = "Rokari Comics",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.GENERAL,
            priority = 107,
        ),
        ProviderDefinition(
            id = "DRAKESCANS",
            displayName = "DrakeComic",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.GENERAL,
            priority = 105,
        ),
        ProviderDefinition(
            id = "HIVECOMIC",
            displayName = "HiveComic",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.GENERAL,
            priority = 103,
        ),
        ProviderDefinition(
            id = "MAGUSMANGA",
            displayName = "MagusToon",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ROMANCE),
            defaultContentRating = ContentRating.GENERAL,
            priority = 102,
        ),
        ProviderDefinition(
            id = "TEMPLESCAN",
            displayName = "TempleScan",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.GENERAL,
            priority = 101,
        ),
        ProviderDefinition(
            id = "WEEBCENTRAL",
            displayName = "Weeb Central",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.MATURE,
            priority = 140,
        ),
        ProviderDefinition(
            id = "MANGAFIRE_EN",
            displayName = "MangaFire",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.GENERAL_MANHUA, Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 92,
        ),
        ProviderDefinition(
            id = "TOONILY",
            displayName = "Toonily",
            coverage = setOf(Coverage.ROMANCE, Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 85,
        ),
        ProviderDefinition(
            id = "HENTAI20",
            displayName = "Hentai20",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 84,
        ),
        ProviderDefinition(
            id = "MANHWA18CC",
            displayName = "Manhwa18.cc",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 83,
        ),
        ProviderDefinition(
            id = "HENTAIWEBTOON",
            displayName = "HentaiWebtoon",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 82,
        ),
        ProviderDefinition(
            id = "MANHWA18COM",
            displayName = "Manhwa18.com",
            coverage = setOf(Coverage.ADULT),
            defaultContentRating = ContentRating.ADULT,
            priority = 80,
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): ProviderDefinition? = byId[id]

    fun isAllowed(id: String): Boolean = byId.containsKey(id)
}
