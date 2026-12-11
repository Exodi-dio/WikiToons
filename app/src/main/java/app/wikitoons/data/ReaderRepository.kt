package app.wikitoons.data

import android.content.Context
import android.util.LruCache
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import app.wikitoons.core.provider.ProviderGateway
import app.wikitoons.core.resolve.SeriesResolver
import app.wikitoons.provider.WikiToonsLoaderContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.koitharu.kotatsu.parsers.model.MangaSource
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

internal data class ReaderPage(
    val url: String,
    val providerId: String,
)

internal class ReaderRepository(
    context: Context,
    private val gateways: List<ProviderGateway>,
    private val resolver: SeriesResolver,
    private val httpClient: OkHttpClient,
    private val loaderContext: WikiToonsLoaderContext,
) {
    private val root = File(context.filesDir, "chapters_v2")
    private val pageCache = object : LruCache<String, ByteArray>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }
    private val pagesCache = ConcurrentHashMap<String, List<ReaderPage>>()

    suspend fun pages(series: Series, chapter: Chapter): List<ReaderPage> = withContext(Dispatchers.IO) {
        val key = cacheKey(series, chapter)
        pagesCache[key]?.let { return@withContext it }
        readOfflinePages(series, chapter)?.let { pages ->
            pagesCache[key] = pages
            return@withContext pages
        }
        val mappings = resolver.cachedMappings(series).ifEmpty { resolver.resolve(series).mappings }
        val mapping = mappings.firstOrNull { it.providerId == chapter.providerId }
            ?: mappings.firstOrNull()
            ?: throw IOException("This chapter is unavailable")
        val gateway = gateways.firstOrNull { it.providerId == mapping.providerId }
            ?: throw IOException("This chapter is unavailable")
        val pages = gateway.pages(mapping, chapter).map {
            ReaderPage(highQualityPageUrl(it.url), mapping.providerId)
        }
        if (pages.isEmpty()) throw IOException("No pages available")
        pagesCache[key] = pages
        pages
    }

    suspend fun pageBytes(series: Series, chapter: Chapter, page: ReaderPage, index: Int): ByteArray =
        withContext(Dispatchers.IO) {
            val key = "${cacheKey(series, chapter)}:$index"
            pageCache.get(key)?.let { return@withContext it }
            val file = pageFile(series, chapter, index)
            val bytes = if (file.isFile) {
                DownloadCodec.decode(file.readBytes())
            } else {
                val source = loaderContext.parsers.findSource(page.providerId)
                val request = Request.Builder().url(page.url).apply {
                    source?.let { tag(MangaSource::class.java, it) }
                }.build()
                httpClient.newBuilder().callTimeout(60, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Page request returned HTTP ${response.code}")
                    response.body.bytes()
                }
            }
            if (bytes.isEmpty()) throw IOException("Empty page")
            pageCache.put(key, bytes)
            bytes
        }

    suspend fun preload(series: Series, chapter: Chapter, pages: List<ReaderPage>, indices: List<Int>) {
        indices.forEach { index ->
            val page = pages.getOrNull(index) ?: return@forEach
            runCatching { pageBytes(series, chapter, page, index) }
        }
    }

    suspend fun downloadChapter(
        series: Series,
        chapter: Chapter,
        onProgress: (Float) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val directory = chapterDirectory(series, chapter)
        val pages = pages(series, chapter)
        directory.mkdirs()
        pages.forEachIndexed { index, page ->
            val target = pageFile(series, chapter, index)
            if (!target.isFile) {
                val bytes = pageBytes(series, chapter, page, index)
                val temporary = File(directory, "$index.tmp")
                temporary.writeBytes(DownloadCodec.encode(bytes))
                if (!temporary.renameTo(target)) {
                    target.delete()
                    check(temporary.renameTo(target)) { "Could not save page" }
                }
            }
            onProgress((index + 1).toFloat() / pages.size)
        }
        writeOfflinePages(series, chapter, pages)
        File(directory, "complete").writeText(pages.size.toString())
    }

    fun isDownloaded(series: Series, chapter: Chapter): Boolean = File(chapterDirectory(series, chapter), "complete").isFile

    fun downloadedChapterKeys(series: Series): Set<String> {
        val directory = File(root, series.id.hash())
        return directory.listFiles()?.filter { File(it, "complete").isFile }
            ?.mapNotNullTo(HashSet()) { directoryEntry ->
                val keyFile = File(directoryEntry, "chapter")
                if (keyFile.isFile) keyFile.readText() else null
            }
            .orEmpty()
    }

    fun deleteChapter(series: Series, chapter: Chapter) {
        chapterDirectory(series, chapter).deleteRecursively()
        pagesCache.remove(cacheKey(series, chapter))
    }

    fun storageUsage(seriesId: String): Long = File(root, seriesId.hash()).walkBottomUp()
        .filter { it.isFile }
        .sumOf { it.length() }

    fun totalStorageUsage(): Long = root.walkBottomUp().filter { it.isFile }.sumOf { it.length() }

    fun deleteAll(seriesId: String) {
        File(root, seriesId.hash()).deleteRecursively()
        pagesCache.keys().asSequence().filter { it.startsWith("$seriesId:") }.forEach(pagesCache::remove)
    }

    fun removeLegacyDownloads() {
        File(root.parentFile, "chapters").deleteRecursively()
    }

    private fun readOfflinePages(series: Series, chapter: Chapter): List<ReaderPage>? {
        val file = File(chapterDirectory(series, chapter), "pages.wtx")
        if (!file.isFile) return null
        return runCatching {
            val array = JSONArray(DownloadCodec.decode(file.readBytes()).decodeToString())
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                ReaderPage(item.getString("url"), item.getString("providerId"))
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun writeOfflinePages(series: Series, chapter: Chapter, pages: List<ReaderPage>) {
        val directory = chapterDirectory(series, chapter)
        File(directory, "chapter").writeText(chapter.readingKey)
        val array = JSONArray()
        pages.forEach { page ->
            array.put(JSONObject().put("url", page.url).put("providerId", page.providerId))
        }
        File(directory, "pages.wtx").writeBytes(DownloadCodec.encode(array.toString().encodeToByteArray()))
    }

    private fun pageFile(series: Series, chapter: Chapter, index: Int) =
        File(chapterDirectory(series, chapter), "$index.wtp")

    private fun chapterDirectory(series: Series, chapter: Chapter) =
        File(root, "${series.id.hash()}/${chapter.readingKey.hash()}")

    private fun cacheKey(series: Series, chapter: Chapter) = "${series.id}:${chapter.readingKey}"
}

private fun String.hash(): String = MessageDigest.getInstance("SHA-256").digest(toByteArray())
    .joinToString("") { "%02x".format(it) }
