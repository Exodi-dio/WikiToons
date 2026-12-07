package app.wikitoons.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
