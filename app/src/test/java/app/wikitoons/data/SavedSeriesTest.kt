package app.wikitoons.data

import app.wikitoons.core.model.Series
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
    fun `updating an unsaved title does not add it`() {
        val saved = SavedSeries.update(listOf(first), second.copy(title = "Changed"))

        assertEquals(listOf(first), saved)
    }
}
