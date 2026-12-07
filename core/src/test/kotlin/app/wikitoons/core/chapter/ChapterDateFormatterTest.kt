package app.wikitoons.core.chapter

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ChapterDateFormatterTest {
    private val now = Instant.parse("2026-12-07T12:00:00Z")

    @Test
    fun `recent releases are displayed in weeks`() {
        assertEquals("This week", formatDays(4))
        assertEquals("1 week ago", formatDays(12))
        assertEquals("4 weeks ago", formatDays(29))
    }

    @Test
    fun `older releases use day month year`() {
        assertEquals("07/11/26", formatDays(30))
        assertEquals("07/12/25", formatDays(365))
    }

    private fun formatDays(daysAgo: Long): String = ChapterDateFormatter.format(
        publishedAt = now - Duration.ofDays(daysAgo),
        now = now,
        zone = ZoneOffset.UTC,
    )
}
