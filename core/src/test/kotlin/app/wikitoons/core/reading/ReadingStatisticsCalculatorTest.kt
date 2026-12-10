package app.wikitoons.core.reading

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReadingStatisticsCalculatorTest {
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun `empty activity produces an empty summary`() {
        val summary = ReadingStatisticsCalculator.calculate(emptyList(), today)

        assertEquals(ReadingSummary(0L, 0L, 0, 0, 0, 0), summary)
    }

    @Test
    fun `duplicate days are merged before totals and streaks are calculated`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(
                activity(day(9), activeReadingMillis = 100L, uniquePagesRead = 2),
                activity(day(7), activeReadingMillis = 40L, uniquePagesRead = 4),
                activity(day(8), activeReadingMillis = 50L, uniquePagesRead = 3),
                activity(day(9), activeReadingMillis = 25L, uniquePagesRead = 1),
            ),
            today = today,
        )

        assertEquals(ReadingSummary(215L, 125L, 10, 3, 3, 3), summary)
    }

    @Test
    fun `a gap ends the current streak without shortening an earlier run`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(
                activity(day(9)),
                activity(day(8)),
                activity(day(6)),
                activity(day(5)),
                activity(day(4)),
            ),
            today = today,
        )

        assertEquals(5, summary.activeDays)
        assertEquals(2, summary.currentStreak)
        assertEquals(3, summary.longestStreak)
    }

    @Test
    fun `activity older than yesterday does not count as a current streak`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(activity(day(7)), activity(day(6)), activity(day(5))),
            today = today,
        )

        assertEquals(0L, summary.todayActiveMillis)
        assertEquals(0, summary.currentStreak)
        assertEquals(3, summary.longestStreak)
    }

    @Test
    fun `yesterday continues the current streak when today has not started`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(activity(day(8)), activity(day(7)), activity(day(5))),
            today = today,
        )

        assertEquals(0L, summary.todayActiveMillis)
        assertEquals(2, summary.currentStreak)
        assertEquals(2, summary.longestStreak)
    }

    @Test
    fun `today starts a new current streak when yesterday is missing`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(activity(day(9)), activity(day(7)), activity(day(6))),
            today = today,
        )

        assertEquals(1, summary.currentStreak)
        assertEquals(2, summary.longestStreak)
    }

    @Test
    fun `longest streak is retained across unsorted input and a month boundary`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(
                activity(day(9)),
                activity(LocalDate.of(2026, 11, 30)),
                activity(day(8)),
                activity(LocalDate.of(2026, 11, 28)),
                activity(day(1)),
                activity(LocalDate.of(2026, 11, 29)),
            ),
            today = today,
        )

        assertEquals(6, summary.activeDays)
        assertEquals(2, summary.currentStreak)
        assertEquals(4, summary.longestStreak)
    }

    @Test
    fun `negative values are clamped before duplicate days are merged`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(
                activity(today, activeReadingMillis = -500L, uniquePagesRead = -8),
                activity(today, activeReadingMillis = 250L, uniquePagesRead = 7),
                activity(today, activeReadingMillis = -25L, uniquePagesRead = 3),
            ),
            today = today,
        )

        assertEquals(ReadingSummary(250L, 250L, 10, 1, 1, 1), summary)
    }

    @Test
    fun `entirely negative values contribute zero time and pages`() {
        val summary = ReadingStatisticsCalculator.calculate(
            activities = listOf(
                activity(
                    date = today,
                    activeReadingMillis = Long.MIN_VALUE,
                    uniquePagesRead = Int.MIN_VALUE,
                ),
            ),
            today = today,
        )

        assertEquals(0L, summary.totalActiveMillis)
        assertEquals(0L, summary.todayActiveMillis)
        assertEquals(0, summary.totalUniquePages)
    }

    private fun day(dayOfMonth: Int): LocalDate = LocalDate.of(2026, 12, dayOfMonth)

    private fun activity(
        date: LocalDate,
        activeReadingMillis: Long = 1_000L,
        uniquePagesRead: Int = 1,
    ) = DailyReadingActivity(
        date = date,
        activeReadingMillis = activeReadingMillis,
        uniquePagesRead = uniquePagesRead,
    )
}
