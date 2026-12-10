package app.wikitoons.core.provider

import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.ProviderMapping
import app.wikitoons.core.model.ProviderSeries
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderDiscoveryTest {
    @Test
    fun `mainstream discovery follows webtoon priority and retains source identity`() = runTest {
        val gateways = listOf("WEEBCENTRAL", "FLAMECOMICS", "ASURASCANS", "WEBTOONS_EN").map(::FakeDiscoveryGateway)

        val result = ProviderDiscovery(gateways).popular(includeAdult = false)

        assertEquals(listOf("WEBTOONS_EN", "ASURASCANS", "FLAMECOMICS", "WEEBCENTRAL"), result.map { it.externalId("provider") })
        assertEquals("provider:WEBTOONS_EN:WEBTOONS_EN-title", result.first().id)
        assertEquals("WEBTOONS_EN-title", result.first().externalId("webtoons_en"))
    }
}

private class FakeDiscoveryGateway(override val providerId: String) : ProviderGateway {
    override suspend fun search(title: String, includeAdult: Boolean): List<ProviderSeries> = emptyList()

    override suspend fun popular(includeAdult: Boolean): List<ProviderSeries> = listOf(
        ProviderSeries(
            providerId = providerId,
            providerSeriesId = "$providerId-title",
            title = "$providerId title",
            url = "https://example.test/$providerId/title",
        ),
    )

    override suspend fun chapters(mapping: ProviderMapping): List<Chapter> = emptyList()
}
