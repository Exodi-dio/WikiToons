package app.wikitoons.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object DownloadCodec {
    private const val KEY_ALIAS = "wikitoons.chapter-storage.v1"
    private val header = byteArrayOf('W'.code.toByte(), 'T'.code.toByte(), 'C'.code.toByte(), '1'.code.toByte())

    fun encode(input: ByteArray): ByteArray {
        val compressed = ByteArrayOutputStream().also { stream ->
            GZIPOutputStream(stream).use { it.write(input) }
        }.toByteArray()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return header + cipher.iv + cipher.doFinal(compressed)
    }

    fun decode(input: ByteArray): ByteArray {
        require(input.size > header.size + IV_SIZE && input.copyOf(header.size).contentEquals(header)) {
            "Unsupported WikiToons package"
        }
        val iv = input.copyOfRange(header.size, header.size + IV_SIZE)
        val encrypted = input.copyOfRange(header.size + IV_SIZE, input.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val compressed = cipher.doFinal(encrypted)
        return GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
    }

    private val secretKey: SecretKey by lazy { loadOrCreateKey() }

    private fun key(): SecretKey = secretKey

    private fun loadOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private const val IV_SIZE = 12
    private const val GCM_TAG_BITS = 128
}
