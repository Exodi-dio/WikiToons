package app.wikitoons.core.chapter

import app.wikitoons.core.model.Chapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ChapterScheduleTest {
    private val now = Instant.parse("2026-12-07T00:00:00Z")

    @Test
    fun `weekly history produces a clearly estimated future release`() {
        val schedule = ChapterScheduler.infer(
            status = "Ongoing",
            chapters = listOf(1L, 8L, 15L, 22L).map { chapterAt(it) },
            now = now,
        )

        assertEquals(PublicationStatus.RELEASING, schedule.status)
        assertEquals(now + Duration.ofDays(6), schedule.nextReleaseAt)
        assertEquals(Duration.ofDays(7), schedule.cadence)
        assertTrue(schedule.estimated)
    }

    @Test
    fun `provider future timestamp is confirmed rather than estimated`() {
        val next = now + Duration.ofDays(2)
        val future = Chapter(
            id = "future",
            title = "Chapter 101",
            number = 101.toBigDecimal(),
            publishedAt = next,
            url = "https://example.test/future",
        )

        val schedule = ChapterScheduler.infer("Ongoing", listOf(future), now)

        assertEquals(next, schedule.nextReleaseAt)
        assertEquals(false, schedule.estimated)
    }

    @Test
    fun `hiatus never produces a countdown`() {
        val schedule = ChapterScheduler.infer("12 Volumes (Hiatus)", listOf(1L, 8L, 15L, 22L).map { chapterAt(it) }, now)

        assertEquals(PublicationStatus.HIATUS, schedule.status)
        assertNull(schedule.nextReleaseAt)
        assertNull(schedule.cadence)
    }

    @Test
    fun `stale history does not invent an upcoming release`() {
        val schedule = ChapterScheduler.infer(
            status = "Ongoing",
            chapters = listOf(100L, 107L, 114L, 121L).map { chapterAt(it) },
            now = now,
        )

        assertNull(schedule.nextReleaseAt)
        assertEquals(Duration.ofDays(7), schedule.cadence)
    }

    @Test
    fun `sparse history has no estimate`() {
        val schedule = ChapterScheduler.infer("Ongoing", listOf(chapterAt(1L), chapterAt(2L)), now)

        assertNull(schedule.nextReleaseAt)
        assertNull(schedule.cadence)
    }

    private fun chapterAt(daysAgo: Long) = Chapter(
        id = daysAgo.toString(),
        title = "Chapter $daysAgo",
        number = daysAgo.toBigDecimal(),
        publishedAt = now - Duration.ofDays(daysAgo),
        url = "https://example.test/$daysAgo",
    )
}
