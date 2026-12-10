package app.wikitoons.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.wikitoons.WikiToonsApplication
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

internal class BackgroundUpdateScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    val enabled: Boolean get() = preferences.getBoolean(KEY_ENABLED, true)
    val wifiOnly: Boolean get() = preferences.getBoolean(KEY_WIFI_ONLY, false)

    fun setEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
        schedule(replace = true)
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        preferences.edit().putBoolean(KEY_WIFI_ONLY, wifiOnly).apply()
        schedule(replace = true)
    }

    fun schedule(replace: Boolean = false) {
        val manager = WorkManager.getInstance(appContext)
        if (!enabled) {
            manager.cancelUniqueWork(WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<ChapterUpdateWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        manager.enqueueUniquePeriodicWork(
            WORK_NAME,
            if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    private companion object {
        const val PREFERENCES = "background_updates"
        const val KEY_ENABLED = "enabled"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val WORK_NAME = "library-chapter-updates"
    }
}

internal class ChapterUpdateWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val app = applicationContext as WikiToonsApplication
        return try {
            val library = app.library.canonicalAll()
            val outcome = app.chapterRefresher.refresh(library, notify = true)
            if (library.isNotEmpty() && outcome.failedSeriesIds.size == library.size) Result.retry() else Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
