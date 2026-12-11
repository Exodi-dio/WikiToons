package app.wikitoons.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Instant

internal class BackupRepository(context: Context) {
    private val appContext = context.applicationContext

    fun export(uri: Uri) {
        val stores = JSONObject()
        BACKUP_STORES.forEach { name ->
            val values = JSONObject()
            appContext.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                values.put(key, preferenceValue(value))
            }
            stores.put(name, values)
        }
        val document = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", Instant.now().toString())
            .put("stores", stores)
            .toString()
        if (document.toByteArray().size > MAX_BACKUP_BYTES) throw IOException("Backup is too large")
        appContext.contentResolver.openOutputStream(uri, "wt")?.use { output ->
            output.write(document.toByteArray())
        } ?: throw IOException("Could not open the backup destination")
    }

    fun restore(uri: Uri) {
        val text = readBounded(uri)
        val document = runCatching { JSONObject(text) }.getOrElse { throw IOException("Invalid backup file") }
        if (document.optString("format") != FORMAT || document.optInt("version") != VERSION) {
            throw IOException("Unsupported backup version")
        }
        val stores = document.optJSONObject("stores") ?: throw IOException("Backup is missing its data")
        val restored = mutableMapOf<String, Map<String, PreferenceValue>>()
        stores.keys().forEach { name ->
            if (name !in BACKUP_STORES) throw IOException("Backup contains unsupported data")
            val values = stores.getJSONObject(name)
            val parsed = mutableMapOf<String, PreferenceValue>()
            values.keys().forEach { key ->
                if (key.length > MAX_KEY_LENGTH) throw IOException("Invalid backup entry")
                parsed[key] = parsePreference(values.getJSONObject(key))
            }
            restored[name] = parsed
        }
        if ((BACKUP_STORES - restored.keys).any { it != "profile" }) throw IOException("Backup is incomplete")
        restored.forEach { (name, values) ->
            val editor = appContext.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            values.forEach { (key, value) -> value.write(editor, key) }
            if (!editor.commit()) throw IOException("Could not restore application data")
        }
    }

    private fun preferenceValue(value: Any?): JSONObject = when (value) {
        is String -> JSONObject().put("type", "string").put("value", value)
        is Boolean -> JSONObject().put("type", "boolean").put("value", value)
        is Int -> JSONObject().put("type", "int").put("value", value)
        is Long -> JSONObject().put("type", "long").put("value", value)
        is Float -> JSONObject().put("type", "float").put("value", value.toDouble())
        is Set<*> -> JSONObject().put("type", "strings").put(
            "value",
            JSONArray().also { array -> value.filterIsInstance<String>().forEach(array::put) },
        )
        else -> throw IOException("Unsupported preference value")
    }

    private fun parsePreference(item: JSONObject): PreferenceValue {
        if (item.length() != 2) throw IOException("Invalid preference entry")
        return when (val type = item.optString("type")) {
            "string" -> PreferenceValue.StringValue(item.getString("value"))
            "boolean" -> PreferenceValue.BooleanValue(item.getBoolean("value"))
            "int" -> PreferenceValue.IntValue(item.getInt("value"))
            "long" -> PreferenceValue.LongValue(item.getLong("value"))
            "float" -> PreferenceValue.FloatValue(item.getDouble("value").toFloat())
            "strings" -> {
                val array = item.getJSONArray("value")
                if (array.length() > MAX_SET_SIZE) throw IOException("Backup set is too large")
                PreferenceValue.StringSetValue(buildSet {
                    for (index in 0 until array.length()) add(array.getString(index))
                })
            }
            else -> throw IOException("Unsupported preference type: $type")
        }
    }

    private fun readBounded(uri: Uri): String {
        val input = appContext.contentResolver.openInputStream(uri) ?: throw IOException("Could not open the backup")
        val output = ByteArrayOutputStream()
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_BACKUP_BYTES) throw IOException("Backup is too large")
                output.write(buffer, 0, count)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private sealed interface PreferenceValue {
        fun write(editor: SharedPreferences.Editor, key: String)

        data class StringValue(val value: String) : PreferenceValue {
            override fun write(editor: SharedPreferences.Editor, key: String) { editor.putString(key, value) }
        }
        data class BooleanValue(val value: Boolean) : PreferenceValue {
            override fun write(editor: SharedPreferences.Editor, key: String) { editor.putBoolean(key, value) }
        }
        data class IntValue(val value: Int) : PreferenceValue {
            override fun write(editor: SharedPreferences.Editor, key: String) { editor.putInt(key, value) }
        }
        data class LongValue(val value: Long) : PreferenceValue {
            override fun write(editor: SharedPreferences.Editor, key: String) { editor.putLong(key, value) }
        }
        data class FloatValue(val value: Float) : PreferenceValue {
            override fun write(editor: SharedPreferences.Editor, key: String) { editor.putFloat(key, value) }
        }
        data class StringSetValue(val value: Set<String>) : PreferenceValue {
            override fun write(editor: SharedPreferences.Editor, key: String) { editor.putStringSet(key, value) }
        }
    }

    private companion object {
        const val FORMAT = "WikiToons reading backup"
        const val VERSION = 1
        const val MAX_BACKUP_BYTES = 12 * 1024 * 1024
        const val MAX_KEY_LENGTH = 512
        const val MAX_SET_SIZE = 100_000
        val BACKUP_STORES = setOf(
            "saved_library",
            "reading",
            "reader",
            "chapter_updates",
            "reading_stats",
            "background_updates",
            "library_organization",
            "profile",
        )
    }
}
