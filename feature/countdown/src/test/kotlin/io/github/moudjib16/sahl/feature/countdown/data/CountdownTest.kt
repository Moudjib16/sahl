package io.github.moudjib16.sahl.feature.countdown.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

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
}
