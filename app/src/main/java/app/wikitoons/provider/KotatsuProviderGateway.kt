package app.wikitoons.provider

import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.ProviderMapping
import app.wikitoons.core.model.ProviderPage
import app.wikitoons.core.model.ProviderSeries
import app.wikitoons.core.model.SeriesKind
import app.wikitoons.core.provider.ProviderGateway
import app.wikitoons.core.provider.ProviderPortfolio
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.RATING_UNKNOWN
import org.koitharu.kotatsu.parsers.model.SortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.Instant

class KotatsuProviderGateway(
    override val providerId: String,
    private val parserProvider: (String) -> MangaParser,
) : ProviderGateway {
    private val parser: MangaParser
        get() = parserProvider(providerId)

    override suspend fun search(title: String, includeAdult: Boolean): List<ProviderSeries> = withContext(Dispatchers.IO) {
        val activeParser = parser
        val contentRatings = if (includeAdult && ProviderPortfolio.get(providerId)?.defaultContentRating == ContentRating.ADULT) {
            setOf(org.koitharu.kotatsu.parsers.model.ContentRating.ADULT)
        } else {
            emptySet()
        }
        activeParser.getList(
            offset = 0,
            order = SortOrder.RELEVANCE,
            filter = MangaListFilter(query = title, contentRating = contentRatings),
        ).map { manga ->
            ProviderSeries(
                providerId = providerId,
                providerSeriesId = manga.id.toString(),
                title = manga.title,
                alternativeTitles = manga.altTitles,
                authors = manga.authors,
                kind = activeParser.source.contentType.toSeriesKind(),
                coverUrl = manga.largeCoverUrl ?: manga.coverUrl,
                url = manga.publicUrl,
                path = manga.url,
            )
        }
    }

    override suspend fun popular(includeAdult: Boolean): List<ProviderSeries> = withContext(Dispatchers.IO) {
        val activeParser = parser
        val contentRatings = if (includeAdult && ProviderPortfolio.get(providerId)?.defaultContentRating == ContentRating.ADULT) {
            setOf(org.koitharu.kotatsu.parsers.model.ContentRating.ADULT)
        } else {
            emptySet()
        }
        activeParser.getList(
            offset = 0,
            order = SortOrder.POPULARITY,
            filter = MangaListFilter(contentRating = contentRatings),
        ).take(12).map { manga ->
            ProviderSeries(
                providerId = providerId,
                providerSeriesId = manga.id.toString(),
                title = manga.title,
                alternativeTitles = manga.altTitles,
                authors = manga.authors,
                kind = activeParser.source.contentType.toSeriesKind(),
                coverUrl = manga.largeCoverUrl ?: manga.coverUrl,
                url = manga.publicUrl,
                path = manga.url,
            )
        }
    }

    override suspend fun chapters(mapping: ProviderMapping): List<Chapter> = withContext(Dispatchers.IO) {
        val activeParser = parser
        require(mapping.providerId == providerId)
        val stub = Manga(
            id = mapping.providerSeriesId.toLong(),
            title = "",
            altTitles = emptySet(),
            url = mapping.providerPath,
            publicUrl = mapping.publicUrl,
            rating = RATING_UNKNOWN,
            contentRating = null,
            coverUrl = null,
            tags = emptySet(),
            state = null,
            authors = emptySet(),
            source = activeParser.source,
        )
        activeParser.getDetails(stub).chapters.orEmpty()
            .filter { chapter -> providerId != "MANGADEX" || chapter.branch.isEnglishBranch() }
            .map { chapter ->
                Chapter(
                    id = chapter.id.toString(),
                    title = chapter.title ?: chapter.numberString()?.let { "Chapter $it" } ?: "Unnamed",
                    number = chapter.number.takeIf { it > 0f }?.let { BigDecimal.valueOf(it.toDouble()) },
                    volume = chapter.volume.takeIf { it > 0 },
                    publishedAt = chapter.uploadDate.takeIf { it > 0L }?.let(Instant::ofEpochMilli),
                    url = chapter.url,
                )
            }
    }

    override suspend fun pages(mapping: ProviderMapping, chapter: Chapter): List<ProviderPage> = withContext(Dispatchers.IO) {
        val activeParser = parser
        require(mapping.providerId == providerId)
        val stub = MangaChapter(
            id = chapter.id.toLong(),
            title = chapter.title,
            number = chapter.number?.toFloat() ?: 0f,
            volume = chapter.volume ?: 0,
            url = chapter.url,
            scanlator = null,
            uploadDate = chapter.publishedAt?.toEpochMilli() ?: 0L,
            branch = null,
            source = activeParser.source,
        )
        activeParser.getPages(stub).map { page -> ProviderPage(activeParser.getPageUrl(page)) }
    }
}

private fun String?.isEnglishBranch(): Boolean {
    if (this == null) return true
    val language = substringBefore(" (").trim()
    return language.equals("English", true) || language.equals("EN", true)
}

private fun ContentType.toSeriesKind(): SeriesKind = when (this) {
    ContentType.MANHWA -> SeriesKind.MANHWA
    ContentType.MANHUA -> SeriesKind.MANHUA
    ContentType.MANGA, ContentType.HENTAI, ContentType.DOUJINSHI, ContentType.ONE_SHOT -> SeriesKind.MANGA
    ContentType.COMICS -> SeriesKind.COMIC
    else -> SeriesKind.UNKNOWN
}
