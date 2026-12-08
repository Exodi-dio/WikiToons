package app.wikitoons.core.chapter

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ChapterDateFormatter {
    fun format(publishedAt: Instant?, now: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        if (publishedAt == null) return "No date"
        return DATE_FORMAT.format(publishedAt.atZone(zone))
    }

    private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy", Locale.ROOT)
}
