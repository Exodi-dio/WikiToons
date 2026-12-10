package app.wikitoons.ui

import app.wikitoons.core.model.ExternalId
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSelectionsTest {
    private val action = Series(id = "action", title = "Action", genres = setOf("Action"))
    private val romance = Series(id = "romance", title = "Romance", genres = setOf("Romance"))
    private val fantasy = Series(id = "fantasy", title = "Fantasy", genres = setOf("Fantasy"))

    @Test
    fun `genre filtering ignores case`() {
        assertEquals(listOf(action), listOf(action, romance).withGenre("action"))
    }

    @Test
    fun `library search matches primary and alternative titles without case sensitivity`() {
        val translated = action.copy(alternativeTitles = setOf("Action Hero"))

        assertEquals(listOf(translated), listOf(translated, romance).matchingLibraryQuery("hero"))
        assertEquals(listOf(romance), listOf(action, romance).matchingLibraryQuery("ROMANCE"))
    }

    @Test
    fun `blank library search preserves all saved titles`() {
        val saved = listOf(action, romance)

        assertEquals(saved, saved.matchingLibraryQuery("  "))
    }

    @Test
    fun `title suggestions stay in the current catalog and prefer shared genres`() {
        val related = romance.copy(genres = setOf("Action"))
        val manga = Series(id = "manga", title = "Manga", kind = SeriesKind.MANGA, genres = setOf("Action"))
        val otherManga = manga.copy(id = "other-manga", title = "Other manga")
        val feed = listOf(related, manga, otherManga, fantasy, action)

        assertEquals(listOf(related, fantasy), suggestionsFor(feed, action))
        assertEquals(listOf(otherManga), suggestionsFor(feed, manga))
    }

    @Test
    fun `saved index recognizes the same work through another api`() {
        val saved = action.copy(
            id = "mangadex:one",
            externalIds = setOf(ExternalId("anilist", "42")),
        )
        val fromGenre = action.copy(id = "mangabaka:two")
        val index = SavedWorkIndex(listOf(saved))

        assertTrue(index.contains(fromGenre))
        assertFalse(index.contains(romance))
    }

    @Test
    fun `recommendations exclude saved titles`() {
        val feed = listOf(action, romance, fantasy)

        val recommended = recommendedForYou(feed, listOf(action))

        assertEquals(listOf(romance, fantasy), recommended)
    }

    @Test
    fun `recommendations fall back to unsaved discovery when genres do not match`() {
        val feed = listOf(action, romance, fantasy)
        val saved = Series(id = "saved", title = "Saved", genres = setOf("Thriller"))

        val recommended = recommendedForYou(feed, listOf(saved))

        assertEquals(feed, recommended)
    }

    @Test
    fun `seed recommendations prefer reading affinity over raw popularity`() {
        val seed = action.copy(kind = SeriesKind.MANHWA, authors = setOf("Author"))
        val related = action.copy(id = "related", title = "Related Action", kind = SeriesKind.MANHWA, popularity = 10)
        val popular = romance.copy(id = "popular", kind = SeriesKind.MANHWA, popularity = 1_000_000)

        val recommended = recommendationsAbout(listOf(popular, related, seed), seed, listOf(seed))

        assertEquals(related, recommended.first())
        assertTrue(recommended.contains(popular))
    }

    @Test
    fun `recommendations prefer a genre shared with the library`() {
        val feed = listOf(action, romance, fantasy)
        val saved = Series(id = "saved", title = "Saved", genres = setOf("Romance"))

        val recommended = recommendedForYou(feed, listOf(saved))

        assertEquals(listOf(romance), recommended)
    }
}
