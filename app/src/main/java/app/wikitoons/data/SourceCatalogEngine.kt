package app.wikitoons.data

import app.wikitoons.core.chapter.EditionCoordinator
import app.wikitoons.core.metadata.CatalogCache
import app.wikitoons.core.metadata.CatalogDeduplicator
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.ExternalId
import app.wikitoons.core.model.MappingStatus
import app.wikitoons.core.model.ProviderMapping
import app.wikitoons.core.model.ProviderSeries
import app.wikitoons.core.model.Series
import app.wikitoons.core.provider.ProviderGateway
import app.wikitoons.core.provider.ProviderPortfolio
import app.wikitoons.core.resolve.MappingCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal class SourceCatalogEngine(
    private val gateways: List<ProviderGateway>,
    private val editions: EditionCoordinator,
    private val mappings: MappingCache,
    private val cache: CatalogCache,
    private val enrich: suspend (Series) -> Series,
) {
    suspend fun popular(includeAdult: Boolean): List<Series> {
        cache.popular(includeAdult, POPULAR_CACHE_MS)?.takeIf { it.isNotEmpty() }?.let { return it }
        val candidates = discover(includeAdult) { gateway -> gateway.popular(includeAdult).take(PROVIDER_LIMIT) }
        return publish(candidates, includeAdult) { verified -> cache.savePopular(includeAdult, verified) }
    }

    suspend fun search(query: String, includeAdult: Boolean): List<Series> {
        val cacheKey = "source-v1:$includeAdult:${query.trim().lowercase()}"
        cache.search(cacheKey, SEARCH_CACHE_MS)?.takeIf { it.isNotEmpty() }?.let { return it }
        val candidates = discover(includeAdult) { gateway -> gateway.search(query, includeAdult).take(PROVIDER_LIMIT) }
        return publish(candidates, includeAdult) { verified -> cache.saveSearch(cacheKey, verified) }
    }

    private suspend fun discover(
        includeAdult: Boolean,
        load: suspend (ProviderGateway) -> List<ProviderSeries>,
    ): List<ProviderSeries> = coroutineScope {
        val eligible = gateways.filter { gateway ->
            val definition = ProviderPortfolio.get(gateway.providerId) ?: return@filter false
            if (includeAdult) {
                definition.defaultContentRating == ContentRating.ADULT
            } else {
                definition.defaultContentRating != ContentRating.ADULT
            }
        }.sortedByDescending { ProviderPortfolio.get(it.providerId)?.priority ?: 0 }
        val results = eligible.map { gateway ->
            async {
                try {
                    gateway to load(gateway)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    gateway to emptyList()
                }
            }
        }.map { it.await() }
        buildList {
            val max = results.maxOfOrNull { it.second.size } ?: 0
            for (index in 0 until max) {
                results.forEach { (_, candidates) -> candidates.getOrNull(index)?.let(::add) }
            }
        }
    }

    private suspend fun publish(
        candidates: List<ProviderSeries>,
        includeAdult: Boolean,
        save: suspend (List<Series>) -> Unit,
    ): List<Series> = coroutineScope {
        val semaphore = Semaphore(VERIFICATION_PARALLELISM)
        val verified = candidates.mapIndexed { index, candidate ->
            async {
                semaphore.withPermit {
                    val series = candidate.toSeries(includeAdult, index + 1)
                    val mapping = ProviderMapping(
                        seriesId = series.id,
                        providerId = candidate.providerId,
                        providerSeriesId = candidate.providerSeriesId,
                        providerPath = candidate.path,
                        publicUrl = candidate.url,
                        coverUrl = candidate.coverUrl,
                        confidence = 1f,
                        status = MappingStatus.AUTOMATIC,
                    )
                    mappings.write(series.id, listOf(mapping))
                    val hasChapters = try {
                        editions.load(series).selection?.chapters?.isNotEmpty() == true
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        false
                    }
                    if (!hasChapters) {
                        null
                    } else {
                        runCatching { enrich(series).copy(id = series.id) }.getOrDefault(series)
                    }
                }
            }
        }.mapNotNull { it.await() }
        val result = CatalogDeduplicator.deduplicate(verified)
        save(result)
        result
    }

    private fun ProviderSeries.toSeries(includeAdult: Boolean, rank: Int): Series {
        val definition = ProviderPortfolio.get(providerId)
        return Series(
            id = "$providerId:$providerSeriesId",
            title = title,
            alternativeTitles = alternativeTitles,
            coverUrl = coverUrl,
            kind = kind,
            contentRating = if (includeAdult) ContentRating.ADULT else definition?.defaultContentRating ?: ContentRating.GENERAL,
            authors = authors,
            year = year,
            externalIds = externalIds + ExternalId("chapter-source", "$providerId:$providerSeriesId"),
            rank = rank,
        )
    }

    private companion object {
        const val PROVIDER_LIMIT = 4
        const val VERIFICATION_PARALLELISM = 6
        const val POPULAR_CACHE_MS = 6 * 60 * 60 * 1000L
        const val SEARCH_CACHE_MS = 30 * 60 * 1000L
    }
}
