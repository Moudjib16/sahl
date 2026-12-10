package io.github.moudjib16.sahl.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class BackupReminderTest {
    private val from = Instant.parse("2026-11-01T10:00:00Z")

    @Test
    fun isDueOnlyOnceThirtyDaysHavePassed() {
        assertFalse(isBackupReminderDue(from, Instant.parse("2026-12-01T09:59:59Z")))
        assertTrue(isBackupReminderDue(from, Instant.parse("2026-12-01T10:00:00Z")))
    }

    @Test
    fun isNeverDueWithoutAStart() {
        assertFalse(isBackupReminderDue(null, Instant.parse("2030-01-01T00:00:00Z")))
    }
}
