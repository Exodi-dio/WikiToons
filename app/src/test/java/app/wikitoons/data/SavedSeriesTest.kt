package app.wikitoons.data

import app.wikitoons.core.model.ExternalId
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedSeriesTest {
    private val first = Series(id = "first", title = "First")
    private val second = Series(id = "second", title = "Second")

    @Test
    fun `saving adds the newest title to the front`() {
        val (saved, isSaved) = SavedSeries.toggle(listOf(first), second)

        assertTrue(isSaved)
        assertEquals(listOf(second, first), saved)
    }

    @Test
    fun `saving the same title twice removes it`() {
        val (saved, isSaved) = SavedSeries.toggle(listOf(second, first), second)

        assertFalse(isSaved)
        assertEquals(listOf(first), saved)
    }

    @Test
    fun `updating a saved title preserves its position`() {
        val enriched = second.copy(title = "Second enriched", coverUrl = "cover.jpg")

        val saved = SavedSeries.update(listOf(second, first), enriched)

        assertEquals(listOf(enriched, first), saved)
    }

    @Test
    fun `same work from different catalogs toggles one saved entry`() {
        val fromHome = first.copy(
            id = "mangadex:one",
            kind = SeriesKind.MANHWA,
            year = 2024,
            externalIds = setOf(ExternalId("anilist", "100")),
        )
        val fromSearch = first.copy(
            id = "mangabaka:two",
            kind = SeriesKind.MANHWA,
            year = 2024,
            externalIds = setOf(ExternalId("anilist", "100")),
        )

        val (saved, isSaved) = SavedSeries.toggle(listOf(fromHome), fromSearch)

        assertFalse(isSaved)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `same normalized title from another api does not duplicate library`() {
        val fromHome = first.copy(id = "mangadex:one", kind = SeriesKind.MANHWA, year = 2024)
        val fromGenre = first.copy(id = "mangaupdates:two", kind = SeriesKind.MANHWA)

        val (saved, isSaved) = SavedSeries.toggle(listOf(fromHome), fromGenre)

        assertFalse(isSaved)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `updating an unsaved title does not add it`() {
        val saved = SavedSeries.update(listOf(first), second.copy(title = "Changed"))

        assertEquals(listOf(first), saved)
    }
}
