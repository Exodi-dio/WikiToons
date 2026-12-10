package app.wikitoons.core.reading

import java.time.LocalDate

data class DailyReadingActivity(
    val date: LocalDate,
    val activeReadingMillis: Long,
    val uniquePagesRead: Int,
)

data class ReadingSummary(
    val totalActiveMillis: Long,
    val todayActiveMillis: Long,
    val totalUniquePages: Int,
    val activeDays: Int,
    val currentStreak: Int,
    val longestStreak: Int,
)

object ReadingStatisticsCalculator {
    fun calculate(activities: List<DailyReadingActivity>, today: LocalDate): ReadingSummary {
        val merged = mergeAndSort(activities)
        return ReadingSummary(
            totalActiveMillis = merged.sumOf { it.activeReadingMillis },
            todayActiveMillis = merged.firstOrNull { it.date == today }?.activeReadingMillis ?: 0L,
            totalUniquePages = merged.sumOf { it.uniquePagesRead },
            activeDays = merged.size,
            currentStreak = currentStreak(merged, today),
            longestStreak = longestStreak(merged),
        )
    }

    private fun mergeAndSort(activities: List<DailyReadingActivity>): List<DailyReadingActivity> =
        activities.groupBy { it.date }
            .map { (date, duplicates) ->
                DailyReadingActivity(
                    date = date,
                    activeReadingMillis = duplicates.sumOf { it.activeReadingMillis.coerceAtLeast(0L) },
                    uniquePagesRead = duplicates.sumOf { it.uniquePagesRead.coerceAtLeast(0) },
                )
            }
            .sortedBy { it.date }

    private fun currentStreak(activities: List<DailyReadingActivity>, today: LocalDate): Int {
        val dates = activities.mapTo(HashSet()) { it.date }
        val yesterday = today.minusDays(1)
        var date = when {
            today in dates -> today
            yesterday in dates -> yesterday
            else -> return 0
        }
        var streak = 0
        while (date in dates) {
            streak++
            date = date.minusDays(1)
        }
        return streak
    }

    private fun longestStreak(activities: List<DailyReadingActivity>): Int {
        var longest = 0
        var current = 0
        var previous: LocalDate? = null
        activities.forEach { activity ->
            current = if (previous?.plusDays(1) == activity.date) current + 1 else 1
            longest = maxOf(longest, current)
            previous = activity.date
        }
        return longest
    }
}
