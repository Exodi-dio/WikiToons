package app.wikitoons.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PageImageQualityTest {
    @Test
    fun upgradesCompressedMangaDexPagesToOriginalQuality() {
        assertEquals(
            "https://cmdxd98sb0x3yprd.mangadex.network/data/hash/page.png",
            highQualityPageUrl("https://cmdxd98sb0x3yprd.mangadex.network/data-saver/hash/page.png"),
        )
    }

    @Test
    fun leavesUnrelatedProviderUrlsUntouched() {
        val url = "https://example.test/data-saver/hash/page.jpg?token=abc"
        assertEquals("https://example.test/data-saver/hash/page.jpg?token=abc", highQualityPageUrl(url))
    }
}
