package app.wikitoons.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderCoverUrlsTest {
    @Test
    fun highResolutionRequestsOriginalBeforeStandardFallback() {
        val candidates = providerCoverCandidates(
            coverUrl = "https://uploads.mangadex.org/covers/id/hash.512.jpg",
            fallbackUrl = "https://example.test/fallback.512.jpg",
            highResolution = true,
        )

        assertEquals(
            listOf(
                "https://uploads.mangadex.org/covers/id/hash.jpg",
                "https://example.test/fallback.jpg",
                "https://uploads.mangadex.org/covers/id/hash.512.jpg",
                "https://example.test/fallback.512.jpg",
            ),
            candidates,
        )
    }

    @Test
    fun stripsAppendedThumbnailSuffixFromMangaDexCovers() {
        assertEquals(
            "https://uploads.mangadex.org/covers/id/hash.jpg",
            highResolutionCoverUrl("https://uploads.mangadex.org/covers/id/hash.jpg.256.jpg"),
        )
        assertEquals(
            "https://uploads.mangadex.org/covers/id/hash.jpg",
            highResolutionCoverUrl("https://uploads.mangadex.org/covers/id/hash.512.jpg"),
        )
    }

    @Test
    fun standardCoversKeepOneCopyOfDuplicateSources() {
        val candidates = providerCoverCandidates(
            coverUrl = "https://example.test/cover.jpg",
            fallbackUrl = "https://example.test/cover.jpg",
            highResolution = false,
        )

        assertEquals(listOf("https://example.test/cover.jpg"), candidates)
    }

    @Test
    fun blankAndMissingCoversProduceNoRequest() {
        assertEquals(emptyList<String>(), providerCoverCandidates(null, " ", highResolution = true))
    }
}
