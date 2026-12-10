package app.wikitoons.core.provider

import app.wikitoons.core.model.ExternalId
import app.wikitoons.core.model.ProviderSeries
import app.wikitoons.core.model.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class ProviderDiscovery(
    gateways: List<ProviderGateway>,
) : DiscoveryProvider {
    private val gateways = DISCOVERY_ORDER.mapNotNull { id -> gateways.firstOrNull { it.providerId == id } }

    override suspend fun popular(includeAdult: Boolean): List<Series> = coroutineScope {
        gateways.map { gateway ->
            async {
                try {
                    gateway.popular(includeAdult).mapIndexed { index, series ->
                        series.toDiscoveredSeries(index)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }.flatMap { it.await() }
    }

    private companion object {
        val DISCOVERY_ORDER = listOf("WEBTOONS_EN", "ASURASCANS", "FLAMECOMICS", "WEEBCENTRAL")
    }
}

private fun ProviderSeries.toDiscoveredSeries(index: Int): Series = Series(
    id = "provider:$providerId:$providerSeriesId",
    title = title,
    alternativeTitles = alternativeTitles,
    coverUrl = coverUrl,
    coverFallbackUrl = coverUrl,
    kind = kind,
    contentRating = ProviderPortfolio.get(providerId)?.defaultContentRating
        ?: app.wikitoons.core.model.ContentRating.GENERAL,
    authors = authors,
    year = year,
    externalIds = externalIds + setOf(
        ExternalId("provider", providerId),
        ExternalId(providerId.lowercase(), providerSeriesId),
    ),
    rank = index + 1,
)
