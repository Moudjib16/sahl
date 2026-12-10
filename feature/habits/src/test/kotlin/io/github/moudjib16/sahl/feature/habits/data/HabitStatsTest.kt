package io.github.moudjib16.sahl.feature.habits.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Instant
import java.time.LocalDate

class HabitStatsTest {
    private fun habit(vararg days: DayOfWeek) =
        Habit(name = "Read", color = 0, weekdays = if (days.isEmpty()) EVERY_DAY else days.sumOf { it.bit() }, position = 0, createdAt = Instant.EPOCH)

    private fun dates(vararg isoDates: String) = isoDates.map(LocalDate::parse).toSet()

    private fun Habit.statsOn(today: String, since: String, vararg done: String) =
        stats(dates(*done), LocalDate.parse(since), LocalDate.parse(today))

    @Test
    fun aGapBreaksTheCurrentStreakButNotTheBestOne() {
        val stats = habit().statsOn(
            today = "2026-12-10", since = "2026-12-01",
            "2026-12-01", "2026-12-02", "2026-12-03", "2026-12-05", "2026-12-06", "2026-12-08", "2026-12-09", "2026-12-10",
        )

        assertEquals(HabitStats(currentStreak = 3, bestStreak = 3), stats)
    }

    @Test
    fun todayNotYetDoneKeepsTheStreak() {
        val stats = habit().statsOn(today = "2026-12-10", since = "2026-12-01", "2026-12-07", "2026-12-08", "2026-12-09")

        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun unscheduledDaysNeitherBreakNorExtendAStreak() {
        val mondayWednesdayFriday = habit(MONDAY, WEDNESDAY, FRIDAY)
        // Monday 7 December to Monday 14 December 2026; Saturday the 12th is ticked but not scheduled.
        val allDone = mondayWednesdayFriday.statsOn(
            today = "2026-12-14", since = "2026-12-07",
            "2026-12-07", "2026-12-09", "2026-12-11", "2026-12-12", "2026-12-14",
        )
        assertEquals(HabitStats(currentStreak = 4, bestStreak = 4), allDone)

        val wednesdayMissed = mondayWednesdayFriday.statsOn(today = "2026-12-14", since = "2026-12-07", "2026-12-07", "2026-12-11", "2026-12-14")
        assertEquals(2, wednesdayMissed.currentStreak)
    }

    @Test
    fun daysBeforeCreationDoNotCountUnlessTicked() {
        assertEquals(HabitStats(3, 3), habit().statsOn(today = "2026-12-07", since = "2026-12-05", "2026-12-05", "2026-12-06", "2026-12-07"))

        val backfilled = habit().statsOn(today = "2026-12-07", since = "2026-12-05", "2026-12-03", "2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07")
        assertEquals(5, backfilled.currentStreak)
    }

    /** The acceptance check: a month of weekday ticks, counted by hand. */
    @Test
    fun aMonthMatchesTheHandCount() {
        val weekdays = habit(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
        // November 2026 has 21 weekdays. Missed: Wednesday 11 and Tuesday 24. Saturday 14 is ticked
        // but not scheduled. Today is Monday 30, not done yet.
        val done = arrayOf(
            "2026-11-02", "2026-11-03", "2026-11-04", "2026-11-05", "2026-11-06",
            "2026-11-09", "2026-11-10", "2026-11-12", "2026-11-13", "2026-11-14",
            "2026-11-16", "2026-11-17", "2026-11-18", "2026-11-19", "2026-11-20",
            "2026-11-23", "2026-11-25", "2026-11-26", "2026-11-27",
        )

        // Best run: 12, 13, 16 to 20, 23 = 8 days. Current: 25 to 27 = 3, today still open.
        assertEquals(HabitStats(currentStreak = 3, bestStreak = 8), weekdays.statsOn("2026-11-30", "2026-11-01", *done))

        // Ticking today extends the streak.
        assertEquals(HabitStats(currentStreak = 4, bestStreak = 8), weekdays.statsOn("2026-11-30", "2026-11-01", *done, "2026-11-30"))
    }

    // Weeks start on Monday: 30 November to 6 December, then 7 to 13 December.
    private val december = (1..10).map { "2026-12-%02d".format(it) }

    @Test
    fun theFreezeForgivesOneMissedDayInEachWeek() {
        val done = dates(*(december - "2026-12-03" - "2026-12-08").toTypedArray())
        val since = LocalDate.parse("2026-12-01")
        val today = LocalDate.parse("2026-12-10")

        assertEquals(HabitStats(currentStreak = 2, bestStreak = 4), habit().stats(done, since, today))
        assertEquals(HabitStats(currentStreak = 8, bestStreak = 8), habit().stats(done, since, today, freezeWeekStart = MONDAY))
    }

    @Test
    fun aSecondMissInTheSameWeekStillBreaksTheStreak() {
        val done = dates(*(december - "2026-12-08" - "2026-12-09").toTypedArray())
        val stats = habit().stats(done, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-10"), freezeWeekStart = MONDAY)

        assertEquals(HabitStats(currentStreak = 1, bestStreak = 7), stats)
    }

    @Test
    fun anOpenTodayDoesNotUseUpTheFreeze() {
        val done = dates(*(december - "2026-12-08" - "2026-12-10").toTypedArray())
        val stats = habit().stats(done, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-10"), freezeWeekStart = MONDAY)

        assertEquals(HabitStats(currentStreak = 8, bestStreak = 8), stats)
    }
}
