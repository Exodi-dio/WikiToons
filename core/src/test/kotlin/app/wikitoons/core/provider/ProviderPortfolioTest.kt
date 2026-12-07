package app.wikitoons.core.provider

import org.junit.Assert.assertEquals
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderPortfolioTest {
    @Test
    fun `catalog is deliberately small and ids match parser constants`() {
        assertEquals(16, ProviderPortfolio.all.size)
        assertEquals(
            setOf("ASURASCANS", "FLAMECOMICS", "VORTEXSCANS", "VIOLETSCANS", "TOPMANHUA", "WEBTOONS_EN", "RESETSCANS", "MANGADEX", "MANGAKATANA", "MANGAPLUSPARSER_EN", "MANGAKAKALOT", "TOONILY", "HENTAI20", "MANHWA18CC", "HENTAIWEBTOON", "MANHWA18COM"),
            ProviderPortfolio.all.mapTo(HashSet()) { it.id },
        )
        assertFalse(ProviderPortfolio.isAllowed("RANDOM_SOURCE"))
    }

    @Test
    fun `manga providers cannot cross into webtoon resolution`() {
        val manga = Series(id = "manga", title = "Manga", kind = SeriesKind.MANGA)
        val manhwa = Series(id = "manhwa", title = "Manhwa", kind = SeriesKind.MANHWA)

        assertTrue(ProviderPortfolio.get("MANGADEX")!!.supports(manga))
        assertFalse(ProviderPortfolio.get("MANGADEX")!!.supports(manhwa))
        assertFalse(ProviderPortfolio.get("ASURASCANS")!!.supports(manga))
        assertTrue(ProviderPortfolio.get("ASURASCANS")!!.supports(manhwa))
    }
}
