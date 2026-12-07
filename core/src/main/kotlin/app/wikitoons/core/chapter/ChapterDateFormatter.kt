package app.wikitoons.core.chapter

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ChapterDateFormatter {
    fun format(publishedAt: Instant?, now: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        if (publishedAt == null) return "No date"
        val age = Duration.between(publishedAt, now)
        if (!age.isNegative && age < RECENT_CUTOFF) {
            val weeks = age.toDays() / 7
            return when (weeks) {
                0L -> "This week"
                1L -> "1 week ago"
                else -> "$weeks weeks ago"
            }
        }
        return DATE_FORMAT.format(publishedAt.atZone(zone))
    }

    private val RECENT_CUTOFF: Duration = Duration.ofDays(30)
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy", Locale.ROOT)
}
