package app.wikitoons.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.wikitoons.MainActivity
import app.wikitoons.R
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.Series

internal class AppNotifications(context: Context) {
    private val appContext = context.applicationContext
    private val manager = NotificationManagerCompat.from(appContext)

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(DOWNLOADS_CHANNEL, "Chapter downloads", NotificationManager.IMPORTANCE_LOW),
            )
            manager.createNotificationChannel(
                NotificationChannel(UPDATES_CHANNEL, "New chapters", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
    }

    @Synchronized
    fun downloadStarted(series: Series, chapterCount: Int) {
        if (!allowed()) return
        val notification = NotificationCompat.Builder(appContext, DOWNLOADS_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openApp())
            .setContentTitle("Downloading ${series.title}")
            .setContentText(if (chapterCount == 1) "1 chapter" else "$chapterCount chapters")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(0, 0, true)
            .build()
        manager.notify(downloadId(series), notification)
    }

    @Synchronized
    fun downloadProgress(series: Series, completed: Int, total: Int) {
        if (!allowed()) return
        val now = System.currentTimeMillis()
        if (now - lastProgress < 600) return
        lastProgress = now
        val notification = NotificationCompat.Builder(appContext, DOWNLOADS_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openApp())
            .setContentTitle("Downloading ${series.title}")
            .setContentText("$completed of $total chapters")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(total, completed, false)
            .build()
        manager.notify(downloadId(series), notification)
    }

    fun downloadComplete(series: Series, chapterCount: Int) {
        manager.cancel(downloadId(series))
        if (!allowed()) return
        val notification = NotificationCompat.Builder(appContext, DOWNLOADS_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openApp())
            .setContentTitle("Download complete")
            .setContentText("${series.title} · $chapterCount ${if (chapterCount == 1) "chapter" else "chapters"}")
            .setAutoCancel(true)
            .build()
        manager.notify(downloadId(series), notification)
    }

    fun downloadStopped(seriesId: String) {
        manager.cancel(seriesId.hashCode())
    }

    fun newChapters(updates: List<ChapterUpdate>) {
        if (updates.isEmpty() || !allowed()) return
        val first = updates.first()
        val notification = NotificationCompat.Builder(appContext, UPDATES_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openApp())
            .setContentTitle(if (updates.size == 1) "New chapter available" else "${updates.size} new chapters")
            .setContentText(
                if (updates.size == 1) {
                    "${first.series.title} · ${first.chapter.label()}"
                } else {
                    "${first.series.title} and ${updates.size - 1} more"
                },
            )
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(UPDATES_NOTIFICATION_ID, notification)
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        appContext,
        0,
        Intent(appContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun allowed(): Boolean = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED

    private fun Chapter.label(): String = number?.stripTrailingZeros()?.toPlainString()?.let { "Chapter $it" } ?: title

    private fun downloadId(series: Series): Int = series.id.hashCode()

    private var lastProgress = 0L

    private companion object {
        const val DOWNLOADS_CHANNEL = "chapter_downloads"
        const val UPDATES_CHANNEL = "chapter_updates"
        const val UPDATES_NOTIFICATION_ID = 7002
    }
}
