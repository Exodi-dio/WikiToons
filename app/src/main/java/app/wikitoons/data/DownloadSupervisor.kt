package app.wikitoons.data

import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
}

internal data class DownloadItem(
    val series: Series,
    val chapter: Chapter,
    val progress: Float,
    val status: DownloadStatus,
) {
    val key: String get() = "${series.id}:${chapter.readingKey}"
}

internal class DownloadSupervisor(
    private val reader: ReaderRepository,
    private val notifications: AppNotifications,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(2))
    private val mutableTasks = MutableStateFlow<List<DownloadItem>>(emptyList())
    val tasks = mutableTasks.asStateFlow()
    private val jobs = mutableMapOf<String, Job>()
    private val paused = mutableSetOf<String>()
    private val notified = mutableSetOf<String>()

    @Synchronized
    fun enqueue(series: Series, chapters: Collection<Chapter>) {
        paused -= series.id
        val existing = mutableTasks.value.mapTo(HashSet()) { it.key }
        val additions = chapters.filter { chapter ->
            "${series.id}:${chapter.readingKey}" !in existing && !reader.isDownloaded(series, chapter)
        }.map { DownloadItem(series, it, 0f, DownloadStatus.QUEUED) }
        if (additions.isNotEmpty()) mutableTasks.value = mutableTasks.value + additions
        if (additions.isNotEmpty() && notified.add(series.id)) {
            notifications.downloadStarted(series, additions.size)
        }
        if (mutableTasks.value.any { it.series.id == series.id && it.status != DownloadStatus.COMPLETED }) {
            startTitle(series)
        }
    }

    @Synchronized
    fun pause(seriesId: String) {
        paused += seriesId
        jobs.remove(seriesId)?.cancel()
        notifications.downloadStopped(seriesId)
        mutableTasks.value = mutableTasks.value.map { item ->
            if (item.series.id == seriesId && item.status != DownloadStatus.COMPLETED) {
                item.copy(status = DownloadStatus.PAUSED)
            } else {
                item
            }
        }
    }

    @Synchronized
    fun resume(series: Series) {
        paused -= series.id
        mutableTasks.value = mutableTasks.value.map { item ->
            if (item.series.id == series.id && item.status == DownloadStatus.PAUSED) {
                item.copy(status = DownloadStatus.QUEUED)
            } else {
                item
            }
        }
        startTitle(series)
    }

    @Synchronized
    fun cancel(seriesId: String) {
        jobs.remove(seriesId)?.cancel()
        notifications.downloadStopped(seriesId)
        mutableTasks.value = mutableTasks.value.filterNot { it.series.id == seriesId && it.status != DownloadStatus.COMPLETED }
        paused -= seriesId
    }

    @Synchronized
    fun cancelChapter(series: Series, chapter: Chapter) {
        jobs.remove(series.id)?.cancel()
        mutableTasks.value = mutableTasks.value.filterNot {
            it.series.id == series.id && it.chapter.readingKey == chapter.readingKey && it.status != DownloadStatus.COMPLETED
        }
        if (mutableTasks.value.any { it.series.id == series.id && it.status == DownloadStatus.PAUSED }) return
        startTitle(series)
    }

    @Synchronized
    fun remove(series: Series, chapter: Chapter) {
        reader.deleteChapter(series, chapter)
        mutableTasks.value = mutableTasks.value.filterNot {
            it.series.id == series.id && it.chapter.readingKey == chapter.readingKey
        }
    }

    fun tasksFor(seriesId: String): Flow<List<DownloadItem>> = tasks.map { items ->
        items.filter { it.series.id == seriesId }
    }.distinctUntilChanged()

    private fun startTitle(series: Series) {
        if (jobs[series.id]?.isActive == true || series.id in paused) return
        jobs[series.id] = scope.launch {
            try {
                while (true) {
                    val next = mutableTasks.value.firstOrNull {
                        it.series.id == series.id && it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)
                    } ?: break
                    if (series.id in paused) break
                    update(next.key) { it.copy(status = DownloadStatus.DOWNLOADING) }
                    try {
                        reader.downloadChapter(series, next.chapter) { progress ->
                            update(next.key) { item -> item.copy(progress = progress, status = DownloadStatus.DOWNLOADING) }
                        }
                        update(next.key) { it.copy(progress = 1f, status = DownloadStatus.COMPLETED) }
                        val titleTasks = mutableTasks.value.filter { it.series.id == series.id }
                        notifications.downloadProgress(
                            titleTasks.first().series,
                            titleTasks.count { it.status == DownloadStatus.COMPLETED },
                            titleTasks.size,
                        )
                    } catch (error: CancellationException) {
                        update(next.key) { it.copy(status = DownloadStatus.PAUSED) }
                        break
                    } catch (_: Exception) {
                        update(next.key) { it.copy(status = DownloadStatus.PAUSED) }
                    }
                }
            } finally {
                val titleTasks = mutableTasks.value.filter { it.series.id == series.id }
                if (titleTasks.isNotEmpty() && titleTasks.all { it.status == DownloadStatus.COMPLETED }) {
                    notifications.downloadComplete(series, titleTasks.size)
                    notified -= series.id
                }
                jobs.remove(series.id)
            }
        }
    }

    private fun update(key: String, transform: (DownloadItem) -> DownloadItem) {
        mutableTasks.value = mutableTasks.value.map { if (it.key == key) transform(it) else it }
    }
}
