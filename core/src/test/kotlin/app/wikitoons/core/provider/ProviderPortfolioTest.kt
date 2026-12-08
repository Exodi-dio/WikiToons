package app.wikitoons.core.provider

import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderPortfolioTest {
    @Test
    fun `catalog is deliberately small and ids match parser constants`() {
        assertEquals(8, ProviderPortfolio.all.size)
        assertEquals(
            setOf("ASURASCANS", "FLAMECOMICS", "WEBTOONS_EN", "WEEBCENTRAL", "MANGAFIRE_EN", "TOONILY", "MANHWA18CC", "ALLPORN_COMIC"),
            ProviderPortfolio.all.mapTo(HashSet()) { it.id },
        )
        assertFalse(ProviderPortfolio.isAllowed("RANDOM_SOURCE"))
    }

    @Test
    fun `manhwa and manhua share their dedicated sources`() {
        val manhwa = Series(id = "manhwa", title = "Manhwa", kind = SeriesKind.MANHWA)
        val manhua = Series(id = "manhua", title = "Manhua", kind = SeriesKind.MANHUA)

        listOf("ASURASCANS", "FLAMECOMICS", "WEBTOONS_EN", "WEEBCENTRAL", "MANGAFIRE_EN").forEach { id ->
            assertTrue(ProviderPortfolio.get(id)!!.supports(manhwa))
            assertTrue(ProviderPortfolio.get(id)!!.supports(manhua))
        }
    }

    @Test
    fun `only manga fire serves manga and adult sources stay isolated`() {
        val manga = Series(id = "manga", title = "Manga", kind = SeriesKind.MANGA)
        val adult = Series(id = "adult", title = "Adult", contentRating = ContentRating.ADULT)

        assertTrue(ProviderPortfolio.get("MANGAFIRE_EN")!!.supports(manga))
        assertFalse(ProviderPortfolio.get("ASURASCANS")!!.supports(manga))
        assertTrue(ProviderPortfolio.get("TOONILY")!!.supports(adult))
        assertFalse(ProviderPortfolio.get("MANGAFIRE_EN")!!.supports(adult))
        assertFalse(ProviderPortfolio.get("ALLPORN_COMIC")!!.supports(manga))
    }
}
