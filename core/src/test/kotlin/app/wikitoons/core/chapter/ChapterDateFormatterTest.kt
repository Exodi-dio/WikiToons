package app.wikitoons.core.chapter

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ChapterDateFormatterTest {
    private val now = Instant.parse("2026-12-07T12:00:00Z")

    @Test
    fun `all chapter dates use day month year`() {
        assertEquals("03/12/26", formatDays(4))
        assertEquals("25/11/26", formatDays(12))
        assertEquals("08/11/26", formatDays(29))
        assertEquals("07/11/26", formatDays(30))
        assertEquals("07/12/25", formatDays(365))
    }

    private fun formatDays(daysAgo: Long): String = ChapterDateFormatter.format(
        publishedAt = now - Duration.ofDays(daysAgo),
        now = now,
        zone = ZoneOffset.UTC,
    )
}
