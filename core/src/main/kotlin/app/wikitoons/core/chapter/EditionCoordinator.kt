package app.wikitoons.core.chapter

import app.wikitoons.core.model.ChapterSelection
import app.wikitoons.core.model.ProviderChapters
import app.wikitoons.core.model.ProviderMapping
import app.wikitoons.core.model.Series
import app.wikitoons.core.provider.ProviderGateway
import app.wikitoons.core.provider.ProviderPortfolio
import app.wikitoons.core.resolve.ResolutionResult
import app.wikitoons.core.resolve.SeriesResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

data class EditionResult(
    val selection: ChapterSelection?,
    val providerErrors: Map<String, String>,
    val mappingsFound: Int,
    val coverUrl: String? = null,
)

class EditionCoordinator(
    private val gateways: List<ProviderGateway>,
    private val resolver: SeriesResolver,
    private val chapters: ChapterCoordinator = ChapterCoordinator(),
    private val cache: EditionCache? = null,
) {
    private val locks = ConcurrentHashMap<String, Mutex>()

    suspend fun load(series: Series): EditionResult = locks.getOrPut(series.id) { Mutex() }.withLock {
        cache?.readEdition("pipeline-v6:${series.id}", EDITION_CACHE_MS)?.let { return@withLock it }

        val cachedMappings = resolver.cachedMappings(series)
        val result = loadStreaming(series, forceRefresh = cachedMappings.isNotEmpty())
        if (result.selection != null || (result.mappingsFound == 0 && result.providerErrors.isEmpty())) {
            cache?.writeEdition("pipeline-v6:${series.id}", result)
        }
        result
    }

    private suspend fun loadStreaming(series: Series, forceRefresh: Boolean): EditionResult = coroutineScope {
        val eligible = gateways.filter { ProviderPortfolio.get(it.providerId)?.supports(series) == true }
            .sortedByDescending { ProviderPortfolio.get(it.providerId)?.priorityFor(series) ?: 0 }
        val semaphore = Semaphore(PROVIDER_CONCURRENCY)
        val outcomes = eligible.map { gateway ->
            async {
                semaphore.withPermit {
                    loadBatch(series, listOf(gateway), forceRefresh).single()
                }
            }
        }.map { it.await() }
        buildResult(series, outcomes)
    }

    private suspend fun loadBatch(
        series: Series,
        batch: List<ProviderGateway>,
        forceRefresh: Boolean,
    ): List<StreamOutcome> = coroutineScope {
        val channel = Channel<StreamOutcome>(Channel.UNLIMITED)
        val jobs = batch.map { gateway ->
            launch {
                val resolution = resolver.resolveWith(series, gateway, forceRefresh)
                val chapters = resolution.mappings.map { mapping -> async { loadChapters(gateway, mapping) } }
                    .map { it.await() }
                channel.send(StreamOutcome(resolution, chapters))
            }
        }
        val outcomes = mutableListOf<StreamOutcome>()
        try {
            while (outcomes.size < jobs.size) {
                outcomes += channel.receive()
            }
        } finally {
            jobs.forEach { it.cancel() }
        }
        outcomes
    }

    private suspend fun loadChapters(gateway: ProviderGateway, mapping: ProviderMapping): ChapterOutcome {
        return try {
            val chapterList = withTimeoutOrNull(CHAPTER_TIMEOUT_MS) { gateway.chapters(mapping) }
            if (chapterList == null) {
                ChapterOutcome(providerId = mapping.providerId, error = "Chapter request timed out")
            } else {
                ChapterOutcome(
                    chapters = ProviderChapters(
                        providerId = mapping.providerId,
                        chapters = chapterList,
                        checkedAt = Instant.now(),
                    ),
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            ChapterOutcome(
                providerId = mapping.providerId,
                error = error.message?.lineSequence()?.first()?.take(180) ?: "Chapter request failed",
            )
        }
    }

    private fun buildResult(series: Series, outcomes: List<StreamOutcome>): EditionResult {
        val mappings = outcomes.flatMap { it.resolution.mappings }
        val chapterOutcomes = outcomes.flatMap { it.chapters }
        val errors = outcomes.flatMap { it.resolution.providerErrors.entries }.associate { it.key to it.value } +
            chapterOutcomes.mapNotNull { outcome -> outcome.providerId?.let { it to outcome.error.orEmpty() } }.toMap()
        val preferred = mappings.maxByOrNull {
            ProviderPortfolio.get(it.providerId)?.priorityFor(series) ?: 0
        }?.providerId
        val selection = chapters.select(preferred, chapterOutcomes.mapNotNull { it.chapters }, series)
        return EditionResult(
            selection = selection,
            providerErrors = errors,
            mappingsFound = mappings.size,
            coverUrl = mappings.firstOrNull { it.providerId == selection?.providerId }?.coverUrl,
        )
    }

    private data class StreamOutcome(
        val resolution: ResolutionResult,
        val chapters: List<ChapterOutcome>,
    )

    private data class ChapterOutcome(
        val chapters: ProviderChapters? = null,
        val providerId: String? = null,
        val error: String? = null,
    )

    private companion object {
        const val EDITION_CACHE_MS = 30 * 60 * 1000L
        const val CHAPTER_TIMEOUT_MS = 20_000L
        const val PROVIDER_CONCURRENCY = 4
    }
}
