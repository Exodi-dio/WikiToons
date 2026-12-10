package app.wikitoons.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    FAILED,
    COMPLETED,
}

internal data class DownloadItem(
    val series: Series,
    val chapter: Chapter,
    val progress: Float,
    val status: DownloadStatus,
    val attempts: Int = 0,
    val error: String? = null,
) {
    val key: String get() = "${series.id}:${chapter.readingKey}"
}

internal class DownloadSupervisor(
    context: Context,
    private val reader: ReaderRepository,
    private val notifications: AppNotifications,
) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val store = DownloadQueueStore(appContext)
    private val workManager = WorkManager.getInstance(appContext)
    private val notified = mutableSetOf<String>()
    val tasks = store.tasks

    init {
        val recovered = store.all().map { item ->
            when {
                item.status == DownloadStatus.COMPLETED && !reader.isDownloaded(item.series, item.chapter) ->
                    item.copy(status = DownloadStatus.QUEUED, progress = 0f)
                item.status == DownloadStatus.DOWNLOADING -> item.copy(status = DownloadStatus.QUEUED)
                else -> item
            }
        }
        store.replace(recovered)
        recovered.filter { it.status == DownloadStatus.QUEUED }.map { it.series.id }.distinct().forEach(::schedule)
    }

    @Synchronized
    fun enqueue(series: Series, chapters: Collection<Chapter>) {
        val current = store.all()
        val existing = current.mapTo(HashSet()) { it.key }
        val additions = chapters.filter { chapter ->
            "${series.id}:${chapter.readingKey}" !in existing && !reader.isDownloaded(series, chapter)
        }.map { DownloadItem(series, it, 0f, DownloadStatus.QUEUED) }
        val resumed = current.map { item ->
            if (item.series.id == series.id && item.status == DownloadStatus.PAUSED) {
                item.copy(status = DownloadStatus.QUEUED, error = null)
            } else {
                item
            }
        }
        if (additions.isEmpty() && resumed == current) return
        store.replace(resumed + additions)
        if (additions.isNotEmpty() && notified.add(series.id)) {
            notifications.downloadStarted(series, additions.size)
        }
        schedule(series.id)
    }

    @Synchronized
    fun pause(seriesId: String) {
        store.replace(store.all().map { item ->
            if (item.series.id == seriesId && item.status != DownloadStatus.COMPLETED) {
                item.copy(status = DownloadStatus.PAUSED)
            } else {
                item
            }
        })
        workManager.cancelUniqueWork(workName(seriesId))
        notifications.downloadStopped(seriesId)
    }

    @Synchronized
    fun resume(series: Series) {
        store.replace(store.all().map { item ->
            if (item.series.id == series.id && item.status in setOf(DownloadStatus.PAUSED, DownloadStatus.FAILED)) {
                item.copy(status = DownloadStatus.QUEUED, attempts = 0, error = null)
            } else {
                item
            }
        })
        schedule(series.id, replace = true)
    }

    @Synchronized
    fun cancel(seriesId: String) {
        workManager.cancelUniqueWork(workName(seriesId))
        store.replace(store.all().filterNot {
            it.series.id == seriesId && it.status != DownloadStatus.COMPLETED
        })
        notifications.downloadStopped(seriesId)
        notified -= seriesId
    }

    @Synchronized
    fun cancelChapter(series: Series, chapter: Chapter) {
        workManager.cancelUniqueWork(workName(series.id))
        store.replace(store.all().filterNot {
            it.key == "${series.id}:${chapter.readingKey}" && it.status != DownloadStatus.COMPLETED
        })
        if (store.all().any { it.series.id == series.id && it.status == DownloadStatus.QUEUED }) {
            schedule(series.id, replace = true)
        }
    }

    @Synchronized
    fun remove(series: Series, chapter: Chapter) {
        reader.deleteChapter(series, chapter)
        store.replace(store.all().filterNot { it.key == "${series.id}:${chapter.readingKey}" })
    }

    fun deleteAll(seriesId: String) {
        workManager.cancelUniqueWork(workName(seriesId))
        reader.deleteAll(seriesId)
        store.replace(store.all().filterNot { it.series.id == seriesId })
        notifications.downloadStopped(seriesId)
        notified -= seriesId
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        preferences.edit().putBoolean(KEY_WIFI_ONLY, wifiOnly).apply()
        store.all().filter {
            it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
        }.map { it.series.id }.distinct().forEach { schedule(it, replace = true) }
    }

    fun tasksFor(seriesId: String): Flow<List<DownloadItem>> = tasks.map { items ->
        items.filter { it.series.id == seriesId }
    }.distinctUntilChanged()

    /** Processes one chapter so each worker run has a bounded amount of work. */
    internal suspend fun process(seriesId: String): DownloadRunOutcome {
        val next = store.all().firstOrNull {
            it.series.id == seriesId && it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)
        } ?: return finish(seriesId)
        store.update(next.key) { it.copy(status = DownloadStatus.DOWNLOADING, error = null) }
        try {
            reader.downloadChapter(next.series, next.chapter) { progress ->
                val current = store.all().firstOrNull { it.key == next.key } ?: return@downloadChapter
                if (progress >= 1f || progress - current.progress >= PROGRESS_WRITE_STEP) {
                    store.update(next.key) { item ->
                        item.copy(progress = progress, status = DownloadStatus.DOWNLOADING)
                    }
                }
            }
            store.update(next.key) {
                it.copy(progress = 1f, status = DownloadStatus.COMPLETED, attempts = 0, error = null)
            }
            val titleTasks = store.all().filter { it.series.id == seriesId }
            notifications.downloadProgress(
                next.series,
                titleTasks.count { it.status == DownloadStatus.COMPLETED },
                titleTasks.size,
            )
        } catch (error: CancellationException) {
            store.update(next.key) {
                if (it.status == DownloadStatus.DOWNLOADING) it.copy(status = DownloadStatus.QUEUED) else it
            }
            throw error
        } catch (error: Exception) {
            val attempts = next.attempts + 1
            if (attempts < MAX_ATTEMPTS && error.isTransient()) {
                store.update(next.key) {
                    it.copy(status = DownloadStatus.QUEUED, attempts = attempts, error = error.message)
                }
                return DownloadRunOutcome.RETRY
            }
            store.update(next.key) {
                it.copy(
                    status = DownloadStatus.FAILED,
                    attempts = attempts,
                    error = error.message ?: "Download failed",
                )
            }
        }
        return if (hasQueued(seriesId)) DownloadRunOutcome.CONTINUE else finish(seriesId)
    }

    internal fun continueWork(seriesId: String) {
        if (hasQueued(seriesId)) schedule(seriesId, append = true)
    }

    private fun hasQueued(seriesId: String): Boolean = store.all().any {
        it.series.id == seriesId && it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)
    }

    private fun finish(seriesId: String): DownloadRunOutcome {
        val titleTasks = store.all().filter { it.series.id == seriesId }
        if (titleTasks.isNotEmpty() && titleTasks.all { it.status == DownloadStatus.COMPLETED }) {
            notifications.downloadComplete(titleTasks.first().series, titleTasks.size)
            notified -= seriesId
        }
        return DownloadRunOutcome.DONE
    }

    private fun schedule(seriesId: String, replace: Boolean = false, append: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (preferences.getBoolean(KEY_WIFI_ONLY, false)) NetworkType.UNMETERED else NetworkType.CONNECTED,
            )
            .setRequiresBatteryNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<ChapterDownloadWorker>()
            .setInputData(workDataOf(KEY_SERIES_ID to seriesId))
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(
            workName(seriesId),
            when {
                append -> ExistingWorkPolicy.APPEND_OR_REPLACE
                replace -> ExistingWorkPolicy.REPLACE
                else -> ExistingWorkPolicy.KEEP
            },
            request,
        )
    }

    private fun workName(seriesId: String) = "chapter-download:$seriesId"

    private companion object {
        const val KEY_WIFI_ONLY = "download_wifi_only"
        const val KEY_SERIES_ID = "series_id"
        const val MAX_ATTEMPTS = 3
        const val PROGRESS_WRITE_STEP = 0.05f
    }
}

internal enum class DownloadRunOutcome { DONE, RETRY, CONTINUE }

private fun Exception.isTransient(): Boolean {
    if (this !is IOException) return false
    val code = Regex("HTTP (\\d{3})").find(message.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
    return code == null || code == 408 || code == 429 || code >= 500
}

internal class ChapterDownloadWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val seriesId = inputData.getString("series_id") ?: return Result.failure()
        val app = applicationContext as WikiToonsApplication
        return when (app.downloads.process(seriesId)) {
            DownloadRunOutcome.RETRY -> Result.retry()
            DownloadRunOutcome.CONTINUE -> {
                app.downloads.continueWork(seriesId)
                Result.success()
            }
            DownloadRunOutcome.DONE -> Result.success()
        }
    }
}
