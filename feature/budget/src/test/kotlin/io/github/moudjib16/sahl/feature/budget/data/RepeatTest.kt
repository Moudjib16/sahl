package io.github.moudjib16.sahl.feature.budget.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RepeatTest {
    @Test
    fun monthlyCountsFromTheStartSoTheDayComesBack() {
        val start = LocalDate.of(2027, 1, 31)

        assertEquals(LocalDate.of(2027, 2, 28), Repeat.MONTHLY.dateAfter(start, 1))
        assertEquals(LocalDate.of(2027, 3, 31), Repeat.MONTHLY.dateAfter(start, 2))
    }

    @Test
    fun weeklyAndYearlyStepFromTheStart() {
        val start = LocalDate.of(2028, 2, 29)

        assertEquals(LocalDate.of(2028, 3, 14), Repeat.WEEKLY.dateAfter(start, 2))
        assertEquals(LocalDate.of(2029, 2, 28), Repeat.YEARLY.dateAfter(start, 1))
        assertEquals(LocalDate.of(2032, 2, 29), Repeat.YEARLY.dateAfter(start, 4))
    }
}
