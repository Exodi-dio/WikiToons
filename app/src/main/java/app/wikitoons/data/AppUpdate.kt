package app.wikitoons.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import app.wikitoons.BuildConfig
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

data class AppUpdate(
    val version: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val checksumUrl: String?,
    val size: Long,
)

class UpdateRepository(
    context: Context,
    private val httpClient: OkHttpClient,
) {
    private val appContext = context.applicationContext

    suspend fun checkForUpdate(currentVersion: String): AppUpdate? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WikiToons/${BuildConfig.VERSION_NAME}")
            .build()
        httpClient.newBuilder().callTimeout(15, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Update check returned HTTP ${response.code}")
            val releases = JSONArray(response.body.string())
            var newest: AppUpdate? = null
            for (index in 0 until releases.length()) {
                val release = releases.getJSONObject(index)
                if (release.optBoolean("draft")) continue
                val version = release.getString("tag_name").removePrefix("v")
                if (!isNewerVersion(version, currentVersion)) continue
                if (newest != null && !isNewerVersion(version, newest.version)) continue
                val assets = release.getJSONArray("assets")
                val asset = (0 until assets.length()).asSequence()
                    .map { assets.getJSONObject(it) }
                    .firstOrNull { it.getString("name").endsWith(".apk") }
                    ?: continue
                val apkName = asset.getString("name")
                val checksum = (0 until assets.length()).asSequence()
                    .map { assets.getJSONObject(it) }
                    .firstOrNull { it.getString("name") == "$apkName.sha256" }
                newest = AppUpdate(
                    version = version,
                    title = release.optString("name").ifBlank { "WikiToons $version" },
                    notes = release.optString("body").trim().ifBlank { "Performance and stability improvements." },
                    downloadUrl = asset.getString("browser_download_url"),
                    checksumUrl = checksum?.getString("browser_download_url"),
                    size = asset.optLong("size"),
                )
            }
            newest
        }
    }

    suspend fun download(update: AppUpdate, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val directory = File(appContext.cacheDir, "updates").apply { mkdirs() }
        val target = File(directory, "WikiToons-${update.version}.apk")
        val expectedChecksum = expectedChecksum(update)
        if (target.isFile && update.size > 0 && target.length() == update.size) {
            try {
                verifyChecksum(target, expectedChecksum)
                onProgress(1f)
                return@withContext target
            } catch (_: Exception) {
                target.delete()
            }
        }
        val temporary = File(directory, "download.tmp")
        temporary.delete()
        val request = Request.Builder().url(update.downloadUrl).build()
        try {
            httpClient.newBuilder().callTimeout(120, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Update download returned HTTP ${response.code}")
                val total = response.body.contentLength().takeIf { it > 0 } ?: update.size
                response.body.byteStream().use { input ->
                    temporary.outputStream().buffered(128 * 1024).use { output ->
                        val buffer = ByteArray(128 * 1024)
                        var downloaded = 0L
                        var lastProgress = -1f
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (update.size > 0 && downloaded > update.size) throw IOException("Update exceeds its published size")
                            if (total > 0) {
                                val progress = (downloaded.toFloat() / total).coerceIn(0f, 0.99f)
                                if (progress - lastProgress >= 0.02f) {
                                    onProgress(progress)
                                    lastProgress = progress
                                }
                            }
                        }
                    }
                }
            }
            if (update.size > 0 && temporary.length() != update.size) throw IOException("Incomplete update download")
            verifyChecksum(temporary, expectedChecksum)
            target.delete()
            if (!temporary.renameTo(target)) throw IOException("Could not prepare the update")
            onProgress(1f)
            target
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    private fun expectedChecksum(update: AppUpdate): String {
        val url = update.checksumUrl ?: throw IOException("This release does not provide an update checksum")
        val request = Request.Builder().url(url).build()
        return httpClient.newBuilder().callTimeout(15, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Checksum request returned HTTP ${response.code}")
            parseChecksum(response.body.string())
        }
    }

    fun canInstallUpdates(): Boolean = appContext.packageManager.canRequestPackageInstalls()

    fun openInstallPermission() {
        val intent = Intent(
            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appContext.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun install(file: File) {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    private companion object {
        const val RELEASES_URL = "https://api.github.com/repos/Exodi-dio/WikiToons/releases?per_page=10"
    }
}

internal fun parseChecksum(text: String): String = Regex("(?i)\\b[0-9a-f]{64}\\b").find(text)?.value?.lowercase()
    ?: throw IOException("Invalid update checksum")

internal fun verifyChecksum(file: File, expected: String) {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered(128 * 1024).use { input ->
        val buffer = ByteArray(128 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    val actual = digest.digest().joinToString("") { "%02x".format(it) }
    if (!actual.equals(expected, ignoreCase = true)) throw IOException("Update integrity verification failed")
}

internal fun isNewerVersion(candidate: String, current: String): Boolean {
    val candidateParts = VersionParts.parse(candidate)
    val currentParts = VersionParts.parse(current)
    compareVersionNumbers(candidateParts.base, currentParts.base).let { if (it != 0) return it > 0 }
    if (candidateParts.prerelease.isEmpty() != currentParts.prerelease.isEmpty()) {
        return candidateParts.prerelease.isEmpty()
    }
    return compareVersionNumbers(candidateParts.prerelease, currentParts.prerelease) > 0
}

private data class VersionParts(val base: List<Int>, val prerelease: List<Int>) {
    companion object {
        fun parse(version: String): VersionParts {
            val value = version.removePrefix("v")
            val base = value.substringBefore('-')
            val prerelease = value.substringAfter('-', "")
            return VersionParts(base.numbers(), prerelease.numbers())
        }

        private fun String.numbers(): List<Int> = if (isBlank()) {
            emptyList()
        } else {
            split('.', '-').map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }
        }
    }
}

private fun compareVersionNumbers(first: List<Int>, second: List<Int>): Int {
    val size = maxOf(first.size, second.size)
    for (index in 0 until size) {
        val difference = (first.getOrElse(index) { 0 }) - (second.getOrElse(index) { 0 })
        if (difference != 0) return difference
    }
    return 0
}
