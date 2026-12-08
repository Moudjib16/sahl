package io.github.moudjib16.sahl.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
    @Test
    fun locksAgainOnlyAfterAMinuteAwayWithTheLockOn() {
        assertFalse(needsRelock(enabled = true, backgroundedAt = 1_000, now = 1_000 + RELOCK_AFTER_MILLIS - 1))
        assertTrue(needsRelock(enabled = true, backgroundedAt = 1_000, now = 1_000 + RELOCK_AFTER_MILLIS))
        assertFalse(needsRelock(enabled = false, backgroundedAt = 1_000, now = 1_000 + RELOCK_AFTER_MILLIS * 10))
    }

    @Test
    fun aStartWithoutAnEarlierStopNeverRelocks() {
        assertFalse(needsRelock(enabled = true, backgroundedAt = null, now = 999_999))
    }
}
