package app.wikitoons.core.chapter

import app.wikitoons.core.match.TitleNormalizer
import app.wikitoons.core.model.Chapter
import java.math.BigDecimal
import java.util.Locale

object ChapterNormalizer {
    private val labelledNumber = Regex("(?i)(?:chapter|chap|ch\\.?|episode|ep\\.?)\\s*#?\\s*(\\d+(?:\\.\\d+)?)")
    private val leadingNumber = Regex("^\\s*#?\\s*(\\d+(?:\\.\\d+)?)(?:\\s|\\-|:|\\.(?=\\s)|$)")
    private val specialTitle = Regex("(?i)\\b(?:special|side[ -]?story|extra|omake|bonus|part|pt)\\b")
    private val bracketedMarker = Regex("[\\[({]\\s*([\\p{L} -]+)\\s*[\\])}]")
    private val languagePrefix = Regex("(?i)^\\s*([a-z]{2}(?:-[a-z]{2})?|english|spanish|espa[nñ]ol|french|fran[cç]ais|german|deutsch|italian|italiano|portuguese|portugu[eê]s|russian|arabic|indonesian|vietnamese|thai|turkish|polish|dutch|japanese|korean|chinese)\\s*[:|]")
    private val languageSuffix = Regex("(?i)\\s[-–—]\\s*([a-z]{2}(?:-[a-z]{2})?|english|spanish|espa[nñ]ol|french|fran[cç]ais|german|deutsch|italian|italiano|portuguese|portugu[eê]s|russian|arabic|indonesian|vietnamese|thai|turkish|polish|dutch|japanese|korean|chinese)\\s*$")
    private val nonEnglishMarkers = setOf(
        "es", "es-la", "spanish", "espanol", "español",
        "fr", "fr-ca", "french", "francais", "français",
        "de", "german", "deutsch", "it", "italian", "italiano",
        "pt", "pt-br", "portuguese", "portugues", "português",
        "ru", "russian", "ar", "arabic", "id", "indonesian",
        "vi", "vietnamese", "th", "thai", "tr", "turkish",
        "pl", "polish", "nl", "dutch", "ja", "jp", "japanese",
        "ko", "kr", "korean", "zh", "cn", "zh-cn", "zh-hk", "zh-tw", "chinese",
    )

    fun normalize(chapters: List<Chapter>): List<Chapter> {
        val normalized = chapters.filter(::isEnglish).map { chapter ->
            val titleNumber = parseNumber(chapter.title)
            if (titleNumber != null) chapter.copy(number = titleNumber) else chapter
        }
        return normalized
            .groupBy(::releaseKey)
            .values
            .map(::preferredRelease)
            .sortedWith(
                compareBy<Chapter, BigDecimal?>(nullsLast()) { it.number }
                    .thenBy { it.title }
                    .thenBy { it.id },
            )
    }

    fun parseNumber(title: String): BigDecimal? {
        val value = labelledNumber.find(title)?.groupValues?.get(1)
            ?: leadingNumber.find(title)?.groupValues?.get(1)
        return value?.toBigDecimalOrNull()
    }

    private fun releaseKey(chapter: Chapter): String {
        val number = chapter.number?.stripTrailingZeros()?.toPlainString()
        if (number == null) {
            val title = TitleNormalizer.normalize(chapter.title)
            val placeholder = title.isEmpty() || title == "unnamed" || title == "untitled" || title == "unknown"
            return "unnumbered:${if (placeholder) chapter.id else title}"
        }
        val special = if (specialTitle.containsMatchIn(chapter.title)) {
            ":${TitleNormalizer.normalize(chapter.title)}"
        } else {
            ""
        }
        return "numbered:$number$special"
    }

    private fun preferredRelease(chapters: List<Chapter>): Chapter {
        val preferred = chapters.first()
        val publishedAt = preferred.publishedAt ?: chapters.mapNotNull { it.publishedAt }.maxOrNull()
        return if (preferred.publishedAt == publishedAt) preferred else preferred.copy(publishedAt = publishedAt)
    }

    private fun isEnglish(chapter: Chapter): Boolean {
        val markers = bracketedMarker.findAll(chapter.title).map { it.groupValues[1].trim() } +
            listOfNotNull(
                languagePrefix.find(chapter.title)?.groupValues?.get(1),
                languageSuffix.find(chapter.title)?.groupValues?.get(1),
            )
        return markers.none { marker ->
            marker.lowercase(Locale.ROOT).replace(' ', '-') in nonEnglishMarkers
        }
    }
}
