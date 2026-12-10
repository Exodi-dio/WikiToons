package app.wikitoons.core.provider

import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderPortfolioTest {
    @Test
    fun `catalog is deliberately small and ids match parser constants`() {
        assertEquals(27, ProviderPortfolio.all.size)
        assertEquals(
            setOf("ASURASCANS", "FLAMECOMICS", "VORTEXSCANS", "VIOLETSCANS", "TOPMANHUA", "WEBTOONS_EN", "RESETSCANS", "MANGADEX", "MANGAKATANA", "MANGAPLUSPARSER_EN", "MANGAKAKALOT", "MANHUAPLUS", "MANHUAUS", "MANHUAHOT", "MANHUAFAST", "ROKARICOMICS", "DRAKESCANS", "HIVECOMIC", "MAGUSMANGA", "TEMPLESCAN", "WEEBCENTRAL", "MANGAFIRE_EN", "TOONILY", "HENTAI20", "MANHWA18CC", "HENTAIWEBTOON", "MANHWA18COM"),
            ProviderPortfolio.all.mapTo(HashSet()) { it.id },
        )
        assertFalse(ProviderPortfolio.isAllowed("RANDOM_SOURCE"))
    }

    @Test
    fun `manhua and manhwa specialists stay in their catalogs`() {
        val manhwa = Series(id = "manhwa", title = "Manhwa", kind = SeriesKind.MANHWA)
        val manhua = Series(id = "manhua", title = "Manhua", kind = SeriesKind.MANHUA)

        assertTrue(ProviderPortfolio.get("TOPMANHUA")!!.supports(manhua))
        assertFalse(ProviderPortfolio.get("TOPMANHUA")!!.supports(manhwa))
        assertTrue(ProviderPortfolio.get("VIOLETSCANS")!!.supports(manhwa))
        assertFalse(ProviderPortfolio.get("VIOLETSCANS")!!.supports(manhua))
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

    @Test
    fun `webtoon specialists lead manhwa resolution in the requested order`() {
        val manhwa = Series(id = "manhwa", title = "Manhwa", kind = SeriesKind.MANHWA)
        val priorities = ProviderPortfolio.all.filter { it.supports(manhwa) }.sortedByDescending { it.priorityFor(manhwa) }

        assertEquals(listOf("WEBTOONS_EN", "ASURASCANS", "FLAMECOMICS", "WEEBCENTRAL"), priorities.take(4).map { it.id })
    }
}
