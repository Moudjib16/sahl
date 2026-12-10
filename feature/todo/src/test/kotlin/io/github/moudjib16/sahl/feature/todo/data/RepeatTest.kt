package io.github.moudjib16.sahl.feature.todo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RepeatTest {
    private val today = LocalDate.of(2026, 12, 7)

    private fun next(repeat: Repeat, due: LocalDateTime) = repeat.advance(due, repeat.stepsPast(due, today))

    @Test
    fun aLateDailyTaskGoesToTomorrowAtTheSameTime() {
        assertEquals(LocalDateTime.of(2026, 12, 8, 8, 0), next(Repeat.DAILY, LocalDateTime.of(2026, 12, 2, 8, 0)))
    }

    @Test
    fun aTaskTickedEarlyMovesOneStep() {
        assertEquals(LocalDateTime.of(2026, 12, 18, 23, 59), next(Repeat.WEEKLY, LocalDateTime.of(2026, 12, 11, 23, 59)))
    }

    @Test
    fun aTaskDueTodayMovesOneStep() {
        assertEquals(LocalDateTime.of(2027, 1, 7, 9, 0), next(Repeat.MONTHLY, LocalDateTime.of(2026, 12, 7, 9, 0)))
    }

    @Test
    fun monthsSkippedTogetherKeepTheThirtyFirst() {
        // Counted from the due date in one go: February does not pull the task back to the 28th.
        assertEquals(LocalDateTime.of(2027, 3, 31, 9, 0), Repeat.MONTHLY.advance(LocalDateTime.of(2027, 1, 31, 9, 0), 2))
        assertEquals(LocalDateTime.of(2027, 2, 28, 9, 0), Repeat.MONTHLY.advance(LocalDateTime.of(2027, 1, 31, 9, 0), 1))
    }

    @Test
    fun theTwentyNinthOfFebruaryRepeatsYearlyOnTheTwentyEighth() {
        assertEquals(LocalDateTime.of(2029, 2, 28, 9, 0), next(Repeat.YEARLY, LocalDateTime.of(2028, 2, 29, 9, 0)))
    }

    @Test
    fun aTaskThatDoesNotRepeatHasNoNextDate() {
        assertThrows(IllegalArgumentException::class.java) { Repeat.NONE.stepsPast(LocalDateTime.of(2026, 12, 1, 9, 0), today) }
    }
}
