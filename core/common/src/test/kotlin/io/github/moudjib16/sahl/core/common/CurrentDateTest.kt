package io.github.moudjib16.sahl.core.common

import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CurrentDateTest {
    private val paris = ZoneId.of("Europe/Paris")

    /** A clock that moves with the test's virtual time, so delays advance the date too. */
    private fun TestScope.virtualClock(start: Instant, zone: ZoneId) = object : Clock() {
        override fun getZone() = zone
        override fun withZone(zone: ZoneId) = throw UnsupportedOperationException()
        override fun instant(): Instant = start.plusMillis(testScheduler.currentTime)
    }

    @Test
    fun theDayWhenClocksGoForwardLastsTwentyThreeHours() {
        // 00:30 on 29 March 2026 in Paris; clocks jump from 02:00 to 03:00 that night.
        val clock = Clock.fixed(Instant.parse("2026-03-28T23:30:00Z"), paris)

        assertEquals(Duration.ofMinutes(22 * 60 + 30).toMillis(), millisUntilNextDay(clock))
    }

    @Test
    fun theDayWhenClocksGoBackLastsTwentyFiveHours() {
        // 00:00 on 25 October 2026 in Paris; clocks fall back from 03:00 to 02:00.
        val clock = Clock.fixed(Instant.parse("2026-10-24T22:00:00Z"), paris)

        assertEquals(Duration.ofHours(25).toMillis(), millisUntilNextDay(clock))
    }

    @Test
    fun emitsTheNextDayAtMidnight() = runTest {
        // 23:59 on 31 December 2026 in Algiers.
        val clock = virtualClock(Instant.parse("2026-12-31T22:59:00Z"), ZoneId.of("Africa/Algiers"))

        currentDate(clock).test {
            assertEquals(LocalDate.of(2026, 12, 31), awaitItem())
            assertEquals(LocalDate.of(2027, 1, 1), awaitItem())
            assertEquals(Duration.ofMinutes(1).toMillis(), testScheduler.currentTime)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emitsEachMinuteOnTheMinute() = runTest {
        val clock = virtualClock(Instant.parse("2026-12-09T08:00:40Z"), ZoneId.of("Africa/Algiers"))

        currentMinute(clock).test {
            assertEquals(Instant.parse("2026-12-09T08:00:00Z"), awaitItem().toInstant())
            assertEquals(Instant.parse("2026-12-09T08:01:00Z"), awaitItem().toInstant())
            assertEquals(Duration.ofSeconds(20).toMillis(), testScheduler.currentTime)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
