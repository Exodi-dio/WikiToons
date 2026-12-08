package app.wikitoons.core.chapter

import app.wikitoons.core.model.Chapter
import java.time.Duration
import java.time.Instant

enum class PublicationStatus {
    RELEASING,
    COMPLETED,
    HIATUS,
    CANCELLED,
    UPCOMING,
    UNKNOWN,
}

data class ChapterSchedule(
    val status: PublicationStatus,
    val nextReleaseAt: Instant? = null,
    val cadence: Duration? = null,
    val estimated: Boolean = false,
)

object ChapterScheduler {
    fun infer(status: String?, chapters: List<Chapter>, now: Instant): ChapterSchedule {
        val publicationStatus = publicationStatus(status)
        if (publicationStatus in setOf(
                PublicationStatus.COMPLETED,
                PublicationStatus.HIATUS,
                PublicationStatus.CANCELLED,
                PublicationStatus.UPCOMING,
            )
        ) {
            return ChapterSchedule(publicationStatus)
        }

        val confirmed = chapters.mapNotNull { it.publishedAt }
            .filter { it.isAfter(now) }
            .minOrNull()
        if (confirmed != null) {
            return ChapterSchedule(status = publicationStatus, nextReleaseAt = confirmed, estimated = false)
        }

        val releases = chapters.mapNotNull { it.publishedAt }
            .filter { !it.isAfter(now) }
            .distinct()
            .sortedDescending()
            .take(7)
        if (releases.size < 4) return ChapterSchedule(publicationStatus)

        val intervals = releases.zipWithNext { newer, older -> Duration.between(older, newer) }
            .filter { it >= MIN_INTERVAL && it <= MAX_INTERVAL }
        if (intervals.size < 3) return ChapterSchedule(publicationStatus)

        val cadence = intervals.sorted()[intervals.size / 2]
        val latest = releases.first()
        if (Duration.between(latest, now) > cadence.multipliedBy(3)) {
            return ChapterSchedule(publicationStatus, cadence = cadence)
        }

        var next = latest + cadence
        while (!next.isAfter(now)) next += cadence
        return ChapterSchedule(
            status = publicationStatus,
            nextReleaseAt = next,
            cadence = cadence,
            estimated = true,
        )
    }

    fun publicationStatus(raw: String?): PublicationStatus {
        val value = raw?.lowercase().orEmpty()
        return when {
            "hiatus" in value -> PublicationStatus.HIATUS
            "cancel" in value || "discontinu" in value -> PublicationStatus.CANCELLED
            "complete" in value || "finished" in value -> PublicationStatus.COMPLETED
            "upcoming" in value || "not yet" in value -> PublicationStatus.UPCOMING
            "ongoing" in value || "releasing" in value || "publishing" in value -> PublicationStatus.RELEASING
            else -> PublicationStatus.UNKNOWN
        }
    }

    private val MIN_INTERVAL: Duration = Duration.ofHours(12)
    private val MAX_INTERVAL: Duration = Duration.ofDays(120)
}
