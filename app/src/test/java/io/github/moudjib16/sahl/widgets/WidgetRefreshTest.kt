package io.github.moudjib16.sahl.widgets

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetRefreshTest {
    private val now = ZonedDateTime.of(2026, 12, 10, 15, 0, 0, 0, ZoneId.of("Africa/Algiers"))
    private val afterMidnight = Instant.parse("2026-12-10T23:01:00Z")

    @Test
    fun withoutACountdownTheNextRefreshIsJustAfterLocalMidnight() {
        assertEquals(afterMidnight, nextWidgetRefresh(now, countdownEndsAt = null))
    }

    @Test
    fun aCountdownEndingBeforeMidnightRefreshesWhenItEnds() {
        val endsAt = Instant.parse("2026-12-10T17:00:00Z")

        assertEquals(endsAt, nextWidgetRefresh(now, endsAt))
    }

    @Test
    fun aCountdownEndingLaterOrAlreadyOverWaitsForMidnight() {
        assertEquals(afterMidnight, nextWidgetRefresh(now, Instant.parse("2026-12-12T08:00:00Z")))
        assertEquals(afterMidnight, nextWidgetRefresh(now, Instant.parse("2026-12-10T08:00:00Z")))
    }
}
