package app.wikitoons.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class AppUpdateTest {
    @Test
    fun `newer prerelease versions are detected numerically`() {
        assertTrue(isNewerVersion("0.1.0-alpha.5", "0.1.0-alpha.4"))
        assertTrue(isNewerVersion("v0.1.0-alpha.10", "0.1.0-alpha.9"))
        assertFalse(isNewerVersion("0.1.0-alpha.4", "0.1.0-alpha.5"))
        assertFalse(isNewerVersion("0.1.0-alpha.5", "0.1.0-alpha.5"))
    }

    @Test
    fun `stable release supersedes matching prerelease`() {
        assertTrue(isNewerVersion("0.1.0", "0.1.0-alpha.9"))
        assertFalse(isNewerVersion("0.1.0-alpha.9", "0.1.0"))
        assertTrue(isNewerVersion("0.2.0", "0.1.9"))
    }

    @Test
    fun `release checksum is parsed case insensitively`() {
        val digest = "A".repeat(64)
        assertEquals(digest.lowercase(), parseChecksum("$digest  WikiToons.apk\n"))
        assertThrows(Exception::class.java) { parseChecksum("not-a-checksum") }
    }

    @Test
    fun `file integrity rejects modified content`() {
        val file = File.createTempFile("wikitoons-update", ".apk")
        try {
            file.writeText("signed-content")
            val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
            verifyChecksum(file, digest)
            file.appendText("modified")
            assertThrows(Exception::class.java) { verifyChecksum(file, digest) }
        } finally {
            file.delete()
        }
    }
}
