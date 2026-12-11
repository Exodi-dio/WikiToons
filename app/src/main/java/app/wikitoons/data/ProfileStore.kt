package app.wikitoons.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.IOException

internal enum class ProfileImageKind { AVATAR, BANNER }

internal data class ProfileSnapshot(
    val displayName: String = "Reader",
    val avatar: ByteArray? = null,
    val banner: ByteArray? = null,
    val revision: Long = 0,
)

internal class ProfileStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("profile", Context.MODE_PRIVATE)

    fun snapshot(): ProfileSnapshot = ProfileSnapshot(
        displayName = preferences.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() } ?: "Reader",
        avatar = preferences.getString(KEY_AVATAR, null).decodeImage(),
        banner = preferences.getString(KEY_BANNER, null).decodeImage(),
        revision = preferences.getLong(KEY_REVISION, 0),
    )

    fun setDisplayName(value: String) {
        val name = value.trim().take(MAX_NAME_LENGTH).ifEmpty { "Reader" }
        update { putString(KEY_NAME, name) }
    }

    fun saveImage(kind: ProfileImageKind, uri: Uri) {
        val bytes = readBounded(uri)
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        update { putString(kind.key, encoded) }
    }

    fun clearImage(kind: ProfileImageKind) {
        update { remove(kind.key) }
    }

    private fun update(edit: android.content.SharedPreferences.Editor.() -> Unit) {
        val editor = preferences.edit()
        editor.edit()
        editor.putLong(KEY_REVISION, preferences.getLong(KEY_REVISION, 0) + 1)
        check(editor.commit()) { "Could not save profile" }
    }

    private fun readBounded(uri: Uri): ByteArray {
        val input = appContext.contentResolver.openInputStream(uri) ?: throw IOException("Could not open the cropped image")
        val output = ByteArrayOutputStream()
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_IMAGE_BYTES) throw IOException("The cropped image is too large")
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray()
    }

    private fun String?.decodeImage(): ByteArray? = this?.let { encoded ->
        runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull()
    }

    private val ProfileImageKind.key: String
        get() = when (this) {
            ProfileImageKind.AVATAR -> KEY_AVATAR
            ProfileImageKind.BANNER -> KEY_BANNER
        }

    private companion object {
        const val KEY_NAME = "display_name"
        const val KEY_AVATAR = "avatar_jpeg"
        const val KEY_BANNER = "banner_jpeg"
        const val KEY_REVISION = "revision"
        const val MAX_NAME_LENGTH = 30
        const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
    }
}
