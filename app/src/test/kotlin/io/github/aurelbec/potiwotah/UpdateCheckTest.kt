package io.github.aurelbec.potiwotah

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckTest {
    @Test fun onlyAHigherBuildTriggersTheBadge() {
        val stable = PublishedRelease("v1.4.2", 53)
        assertEquals("1.4.2", checkForUpdate(51) { stable })
        assertNull(checkForUpdate(53) { stable })
        assertNull(checkForUpdate(54) { stable })
        assertNull(checkForUpdate(53) { PublishedRelease("v2.0.0", 52) })
        assertEquals("1.10.0", checkForUpdate(99) { PublishedRelease("v1.10.0", 100) })
    }

    @Test fun ignoresUnavailableAndUnstableVersions() {
        for (tag in listOf("v1.4", "v1.4.4-beta", "build-74", "v2.0.bad")) {
            assertNull(checkForUpdate(53) { PublishedRelease(tag, 54) })
        }
        assertNull(checkForUpdate(53) { null })
        assertNull(checkForUpdate(53) { throw IOException() })
        assertNull(checkForUpdate(53) { throw IllegalStateException() })
    }
}
