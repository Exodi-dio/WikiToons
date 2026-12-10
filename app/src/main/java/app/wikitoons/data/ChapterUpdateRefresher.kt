package app.wikitoons.data

import app.wikitoons.core.chapter.EditionCoordinator
import app.wikitoons.core.metadata.CatalogEngine
import app.wikitoons.core.model.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

internal data class ChapterRefreshOutcome(
    val updates: List<ChapterUpdate>,
    val failedSeriesIds: Set<String>,
)

internal class ChapterUpdateRefresher(
    private val catalog: CatalogEngine,
    private val editions: EditionCoordinator,
    private val store: ChapterUpdatesStore,
    private val notifications: AppNotifications,
) {
    private val refreshMutex = Mutex()

    suspend fun refresh(library: List<Series>, notify: Boolean): ChapterRefreshOutcome = refreshMutex.withLock {
        if (library.isEmpty()) {
            store.save(emptyList())
            return@withLock ChapterRefreshOutcome(emptyList(), emptySet())
        }
        val previous = store.all()
        val results = supervisorScope {
            val semaphore = Semaphore(2)
            library.map { saved ->
                async {
                    semaphore.withPermit {
                        try {
                            val enriched = catalog.enrich(saved)
                            val chapters = editions.load(enriched).selection?.chapters
                                ?.filter { it.publishedAt != null }
                                ?.sortedByDescending { it.publishedAt }
                                ?.take(3)
                                ?: return@withPermit null
                            saved.id to chapters.map { chapter -> ChapterUpdate(saved, chapter) }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }.map { it.await() }
        }
        val failed = results.mapIndexedNotNullTo(HashSet()) { index, result ->
            if (result == null) library[index].id else null
        }
        val refreshed = results.filterNotNull().flatMap { it.second }
        val preserved = previous.filter { it.series.id in failed }
        val updates = (refreshed + preserved).distinctBy { "${it.series.id}:${it.chapter.readingKey}" }
            .sortedByDescending { it.chapter.publishedAt }
            .take(100)
        val newChapters = store.save(updates)
        if (notify) notifications.newChapters(newChapters)
        ChapterRefreshOutcome(updates, failed)
    }
}
