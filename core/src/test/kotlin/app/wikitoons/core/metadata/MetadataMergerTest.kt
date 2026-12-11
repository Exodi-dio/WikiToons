package app.wikitoons.core.metadata

import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.ExternalId
import app.wikitoons.core.model.MetadataSource
import app.wikitoons.core.model.Score
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataMergerTest {
    @Test
    fun `prefers the enriched english display title and keeps the original as an alias`() {
        val primary = Series(id = "mangadex:abc", title = "Na Honjaman Level-Up")
        val enrichment = Series(id = "anilist:42", title = "Solo Leveling")
        val merged = MetadataMerger.merge(primary, enrichment)
        assertEquals("Solo Leveling", merged.title)
        assertTrue("Na Honjaman Level-Up" in merged.alternativeTitles)
    }

    @Test
    fun `prefers matched english artwork and keeps provider artwork as fallback`() {
        val primary = Series(id = "one", title = "Title", coverUrl = "https://example.test/original.jpg")
        val enrichment = Series(id = "two", title = "Title", coverUrl = "https://example.test/replacement.jpg")
        val merged = MetadataMerger.merge(primary, enrichment)
        assertEquals("https://example.test/replacement.jpg", merged.coverUrl)
        assertEquals("https://example.test/original.jpg", merged.coverFallbackUrl)
    }

    @Test
    fun `keeps explicitly selected artwork during enrichment`() {
        val primary = Series(
            id = "one",
            title = "Title",
            coverUrl = "https://example.test/original.jpg",
            coverLocked = true,
        )
        val enrichment = Series(id = "two", title = "Title", coverUrl = "https://example.test/replacement.jpg")
        assertEquals("https://example.test/original.jpg", MetadataMerger.merge(primary, enrichment).coverUrl)
    }

    @Test
    fun `adult enrichment uses original artwork and clears rank`() {
        val primary = Series(
            id = "adult-one",
            title = "Adult Title",
            contentRating = ContentRating.ADULT,
            coverUrl = "low.jpg",
            rank = 4,
        )
        val enrichment = Series(
            id = "adult-two",
            title = "Adult Title",
            contentRating = ContentRating.ADULT,
            coverUrl = "original.jpg",
            coverFallbackUrl = "thumb.jpg",
            rank = 1,
        )
        val merged = MetadataMerger.merge(primary, enrichment)
        assertEquals("original.jpg", merged.coverUrl)
        assertEquals("thumb.jpg", merged.coverFallbackUrl)
        assertEquals(null, merged.rank)
    }

    @Test
    fun `specific hiatus metadata replaces a generic ongoing status`() {
        val primary = Series(id = "one", title = "Title", status = "Ongoing")
        val enrichment = Series(id = "two", title = "Title", status = "Hiatus")

        assertEquals("Hiatus", MetadataMerger.merge(primary, enrichment).status)
    }

    @Test
    fun `keeps primary identity and enriches fields without averaging ratings`() {
        val mangaDex = Series(
            id = "mangadex:abc",
            title = "Canonical title",
            coverUrl = "cover.jpg",
            kind = SeriesKind.MANHWA,
            externalIds = setOf(ExternalId("mangadex", "abc"), ExternalId("anilist", "42")),
        )
        val aniList = Series(
            id = "anilist:42",
            title = "Canonical title",
            alternativeTitles = setOf("Native title"),
            synopsis = "Synopsis",
            contentRating = ContentRating.ADULT,
            externalIds = setOf(ExternalId("anilist", "42")),
            score = Score(MetadataSource.ANILIST, 84f, 100),
        )
        val merged = MetadataMerger.merge(mangaDex, aniList)
        assertEquals("mangadex:abc", merged.id)
        assertEquals("cover.jpg", merged.coverUrl)
        assertEquals("Synopsis", merged.synopsis)
        assertEquals(ContentRating.ADULT, merged.contentRating)
        assertEquals(84f, merged.score?.value)
        assertTrue("Native title" in merged.alternativeTitles)
        assertEquals(2, merged.externalIds.size)
    }
}
