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
        val mangaProvider = Coverage.GENERAL_MANGA in coverage
        return if (series.kind == SeriesKind.MANGA) mangaProvider else !mangaProvider
    }
}

object ProviderPortfolio {
    val all = listOf(
        ProviderDefinition(
            id = "ASURASCANS",
            displayName = "AsuraComic",
            coverage = setOf(Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 100,
        ),
        ProviderDefinition(
            id = "FLAMECOMICS",
            displayName = "FlameComics",
            coverage = setOf(Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 95,
        ),
        ProviderDefinition(
            id = "VORTEXSCANS",
            displayName = "VortexScans",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 92,
        ),
        ProviderDefinition(
            id = "VIOLETSCANS",
            displayName = "VioletScans",
            coverage = setOf(Coverage.ROMANCE),
            defaultContentRating = ContentRating.GENERAL,
            priority = 88,
        ),
        ProviderDefinition(
            id = "TOPMANHUA",
            displayName = "ManhuaTop",
            coverage = setOf(Coverage.GENERAL_MANHUA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 90,
        ),
        ProviderDefinition(
            id = "WEBTOONS_EN",
            displayName = "WEBTOONS",
            coverage = setOf(Coverage.GENERAL_MANHWA),
            defaultContentRating = ContentRating.GENERAL,
            priority = 108,
        ),
        ProviderDefinition(
            id = "RESETSCANS",
            displayName = "ResetScans",
            coverage = setOf(Coverage.GENERAL_MANHWA, Coverage.ACTION),
            defaultContentRating = ContentRating.MATURE,
            priority = 86,
        ),
        ProviderDefinition(
            id = "MANGADEX",
            displayName = "MangaDex",
            coverage = setOf(Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 110,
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
            priority = 106,
        ),
        ProviderDefinition(
            id = "MANGAKAKALOT",
            displayName = "Mangakakalot",
            coverage = setOf(Coverage.GENERAL_MANGA),
            defaultContentRating = ContentRating.MATURE,
            priority = 90,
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
