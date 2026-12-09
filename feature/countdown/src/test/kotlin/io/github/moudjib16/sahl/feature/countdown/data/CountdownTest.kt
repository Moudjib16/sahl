package io.github.moudjib16.sahl.feature.countdown.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class CountdownTest {
    private fun daysFrom(today: String, to: String) =
        Countdown(title = "Exam", date = LocalDate.parse(to), color = 0, createdAt = Instant.EPOCH).daysLeft(LocalDate.parse(today))

    @Test
    fun countsAcrossMonthAndYearEnds() {
        assertEquals(1, daysFrom("2026-01-31", "2026-02-01"))
        assertEquals(31, daysFrom("2026-12-01", "2027-01-01"))
    }

    @Test
    fun countsTheLeapDayOnlyInLeapYears() {
        assertEquals(2, daysFrom("2028-02-28", "2028-03-01"))
        assertEquals(1, daysFrom("2027-02-28", "2027-03-01"))
        assertEquals(366, daysFrom("2028-01-01", "2029-01-01"))
    }

    @Test
    fun aClockChangeDoesNotShiftTheCount() {
        // Clocks go forward on 29 March 2026 in Europe; days are calendar days, so no hour is lost.
        assertEquals(2, daysFrom("2026-03-28", "2026-03-30"))
        assertEquals(1, daysFrom("2026-10-24", "2026-10-25"))
    }

    @Test
    fun isZeroOnTheDayAndNegativeAfter() {
        assertEquals(0, daysFrom("2026-12-09", "2026-12-09"))
        assertEquals(-3, daysFrom("2026-12-12", "2026-12-09"))
    }

    private val paris = ZoneId.of("Europe/Paris")

    private fun at(local: String) = LocalDateTime.parse(local).atZone(paris)

    private fun countdown(date: String, time: String? = null) =
        Countdown(title = "Exam", date = LocalDate.parse(date), time = time?.let(LocalTime::parse), color = 0, createdAt = Instant.EPOCH)

    @Test
    fun hoursLeftFollowTheClockChange() {
        // Clocks go forward at 02:00 on 29 March 2026: midnight to midnight is only 23 hours.
        assertEquals(Duration.ofHours(23), countdown("2026-03-30").timeLeft(at("2026-03-29T00:00")))
        assertEquals(Duration.ofHours(25), countdown("2026-10-26").timeLeft(at("2026-10-25T00:00")))
    }

    @Test
    fun withoutATimeHoursCountToTheStartOfTheDay() {
        assertEquals(Duration.ofHours(14), countdown("2026-12-10").timeLeft(at("2026-12-09T10:00")))
        assertEquals(Duration.ofHours(23), countdown("2026-12-10", "09:00").timeLeft(at("2026-12-09T10:00")))
    }

    @Test
    fun aTimedCountdownPassesAtItsTimeAndAWholeDayOneAtMidnight() {
        val timed = countdown("2026-12-09", "14:00")
        assertFalse(timed.isPast(at("2026-12-09T13:59")))
        assertTrue(timed.isPast(at("2026-12-09T14:00")))

        val wholeDay = countdown("2026-12-09")
        assertFalse(wholeDay.isPast(at("2026-12-09T23:59")))
        assertTrue(wholeDay.isPast(at("2026-12-10T00:00")))
    }
}
