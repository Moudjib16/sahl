package io.github.moudjib16.sahl.release

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class UpdateCheckTest {
    @Test
    fun offersANewerRelease() {
        assertEquals(
            AvailableUpdate("1.3.0", "https://github.com/Moudjib16/sahl/releases/tag/v1.3.0"),
            availableUpdate(installed = "1.2.0", latestTag = "v1.3.0", dismissed = null),
        )
    }

    @Test
    fun comparesNumbersNotText() {
        assertEquals("1.10.0", availableUpdate("1.9.0", "v1.10.0", null)?.version)
        assertNull(availableUpdate("1.10.0", "v1.9.0", null))
        assertEquals("2.0", availableUpdate("1.2.0", "v2.0", null)?.version)
        assertNull(availableUpdate("1.2.0", "v1.2", null))
    }

    @Test
    fun theSameVersionIsNotAnUpdate() {
        assertNull(availableUpdate("1.2.0", "v1.2.0", null))
    }

    @Test
    fun aDismissedVersionStaysQuietUntilANewerOne() {
        assertNull(availableUpdate("1.2.0", "v1.3.0", dismissed = "1.3.0"))
        assertEquals("1.4.0", availableUpdate("1.2.0", "v1.4.0", dismissed = "1.3.0")?.version)
    }

    @Test
    fun tagsItDoesNotUnderstandAreIgnored() {
        assertNull(availableUpdate("1.2.0", "v1.3.0-beta", null))
        assertNull(availableUpdate("1.2.0", "latest", null))
        assertNull(availableUpdate("1.2.0", "v1.3.0/../../evil", null))
        assertNull(availableUpdate("1.2.0", "", null))
    }

    @Test
    fun checksAtMostOnceADay() {
        val last = Instant.parse("2026-12-10T08:00:00Z")
        assertTrue(isUpdateCheckDue(null, last))
        assertFalse(isUpdateCheckDue(last, Instant.parse("2026-12-11T07:59:59Z")))
        assertTrue(isUpdateCheckDue(last, Instant.parse("2026-12-11T08:00:00Z")))
        assertTrue(isUpdateCheckDue(last, Instant.parse("2026-12-09T08:00:00Z")))
    }
}
