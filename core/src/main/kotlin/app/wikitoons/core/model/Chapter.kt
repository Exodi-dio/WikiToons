package app.wikitoons.core.model

import java.math.BigDecimal
import java.time.Instant

data class Chapter(
    val id: String,
    val title: String,
    val number: BigDecimal?,
    val volume: Int? = null,
    val publishedAt: Instant? = null,
    val url: String,
    val providerId: String? = null,
) {
    val readingKey: String
        get() {
            val numberKey = number?.stripTrailingZeros()?.toPlainString() ?: return "id:$id"
            if (!specialTitle.containsMatchIn(title)) return numberKey
            val titleKey = title.lowercase().replace(nonWord, "-").trim('-')
            return "$numberKey:$titleKey"
        }
}

private val specialTitle = Regex("(?i)\\b(?:special|side[ -]?story|extra|omake|bonus|part|pt)\\b")
private val nonWord = Regex("[^\\p{L}\\p{N}]+")

data class ProviderPage(
    val url: String,
)

data class ProviderChapters(
    val providerId: String,
    val chapters: List<Chapter>,
    val healthy: Boolean = true,
    val checkedAt: Instant,
)

data class ChapterSelection(
    val providerId: String,
    val chapters: List<Chapter>,
    val fellBack: Boolean,
)
