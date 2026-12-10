package app.wikitoons.core.chapter

import app.wikitoons.core.model.Chapter
import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterNormalizerTest {
    @Test
    fun `parses numbers sorts releases and removes provider duplicates`() {
        val chapters = listOf(
            chapter("b", "Chapter 10"),
            chapter("a1", "Chapter 2.5"),
            chapter("a2", "Chapter 2.5"),
            chapter("c", "Prologue"),
            chapter("d", "Ch. 1"),
        )
        val result = ChapterNormalizer.normalize(chapters)
        assertEquals(listOf("d", "a1", "b", "c"), result.map { it.id })
        assertEquals("2.5", result[1].number?.toPlainString())
    }

    @Test
    fun `keeps same numbered specials with different titles`() {
        val chapters = listOf(
            chapter("main", "Chapter 12"),
            chapter("special", "Chapter 12 - Special"),
            chapter("side", "Chapter 12 - Side Story"),
        )
        val result = ChapterNormalizer.normalize(chapters)
        org.junit.Assert.assertEquals(3, result.size)
    }

    @Test
    fun `collapses scanlation reuploads with different chapter subtitles`() {
        val chapters = listOf(
            chapter("main", "Chapter 12"),
            chapter("reupload", "Ch. 12 - A different translation"),
            chapter("numbered", "12. Another release"),
        )

        val result = ChapterNormalizer.normalize(chapters)

        assertEquals(1, result.size)
        assertEquals("main", result.single().id)
    }

    @Test
    fun `removes explicitly tagged non english releases`() {
        val chapters = listOf(
            chapter("english", "Chapter 12 [EN]"),
            chapter("spanish", "Chapter 12 [ES]"),
            chapter("portuguese", "Portuguese: Chapter 12"),
            chapter("french", "Chapter 12 - French"),
        )

        val result = ChapterNormalizer.normalize(chapters)

        assertEquals(listOf("english"), result.map { it.id })
    }

    @Test
    fun `distinct unnamed releases are not collapsed`() {
        val result = ChapterNormalizer.normalize(
            listOf(chapter("first", "Unnamed"), chapter("second", "Unnamed")),
        )

        assertEquals(2, result.size)
    }

    @Test
    fun `reading keys stay stable across providers`() {
        val first = chapter("first", "Chapter 12").copy(number = "12.0".toBigDecimal(), providerId = "ONE")
        val second = chapter("second", "Ch. 12").copy(number = "12".toBigDecimal(), providerId = "TWO")

        assertEquals(first.readingKey, second.readingKey)
        assertEquals("12", first.readingKey)
    }

    @Test
    fun `same numbered specials have distinct stable reading keys`() {
        val main = chapter("main", "Chapter 12").copy(number = 12.toBigDecimal())
        val special = chapter("special", "Chapter 12 - Special").copy(number = 12.toBigDecimal())
        val side = chapter("side", "Chapter 12 - Side Story").copy(number = 12.toBigDecimal())

        assertEquals("12", main.readingKey)
        assertEquals(3, setOf(main.readingKey, special.readingKey, side.readingKey).size)
        assertEquals(special.readingKey, special.copy(id = "another-provider").readingKey)
    }

    @Test
    fun `labelled title number overrides inconsistent provider sequence`() {
        val result = ChapterNormalizer.normalize(
            listOf(
                Chapter(
                    id = "release",
                    title = "Chapter 311",
                    number = 342.toBigDecimal(),
                    url = "https://example.test/release",
                ),
            ),
        )

        assertEquals("311", result.single().number?.toPlainString())
    }

    @Test
    fun `display count includes every retained release`() {
        val chapters = (1..364).map { chapter("chapter-$it", "Chapter $it") }
        val result = ChapterNormalizer.normalize(chapters)
        org.junit.Assert.assertEquals(364, result.size)
        org.junit.Assert.assertEquals(364, result.last().number?.toInt())
    }

    private fun chapter(id: String, title: String) = Chapter(
        id = id,
        title = title,
        number = null,
        url = "https://example.test/$id",
    )
}
