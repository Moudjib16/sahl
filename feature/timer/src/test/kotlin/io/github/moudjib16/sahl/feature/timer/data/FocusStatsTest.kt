package io.github.moudjib16.sahl.feature.timer.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class FocusStatsTest {
    private val zone = ZoneOffset.UTC
    // Wednesday 9 December 2026.
    private val today = LocalDate.of(2026, 12, 9)

    private fun session(at: String, minutes: Int, label: String? = null) = StudySession(
        label = label,
        startedAt = Instant.parse(at),
        plannedSeconds = minutes * 60,
        actualSeconds = minutes * 60,
        completed = true,
    )

    @Test
    fun theWeekStartsOnTheLocalesFirstDay() {
        assertEquals(LocalDate.of(2026, 12, 7), weekStart(today, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 12, 6), weekStart(today, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 5), weekStart(today, DayOfWeek.SATURDAY))
        assertEquals(LocalDate.of(2026, 12, 7), weekStart(LocalDate.of(2026, 12, 7), DayOfWeek.MONDAY))
    }

    @Test
    fun todayAndThisWeekAreCountedSeparately() {
        val sessions = listOf(
            session("2026-12-09T08:00:00Z", 25),
            session("2026-12-09T10:00:00Z", 30),
            session("2026-12-07T09:00:00Z", 45),
            session("2026-12-06T09:00:00Z", 60), // Sunday, the week before when weeks start on Monday
        )

        val stats = focusStats(sessions, today, zone, DayOfWeek.MONDAY)

        assertEquals(55 * 60, stats.todaySeconds)
        assertEquals(100 * 60, stats.weekSeconds)
        assertEquals(160 * 60, focusStats(sessions, today, zone, DayOfWeek.SUNDAY).weekSeconds)
    }

    @Test
    fun labelsAreSummedAndTheLongestComesFirst() {
        val sessions = listOf(
            session("2026-12-09T08:00:00Z", 25, "Maths"),
            session("2026-12-08T08:00:00Z", 25, "Maths"),
            session("2026-12-09T09:00:00Z", 50, "Physics"),
            session("2026-12-09T10:00:00Z", 10),
        )

        val byLabel = focusStats(sessions, today, zone, DayOfWeek.MONDAY).byLabel

        assertEquals(listOf(LabelTime("Maths", 3000), LabelTime("Physics", 3000), LabelTime(null, 600)).map { it.seconds }, byLabel.map { it.seconds })
        assertEquals(setOf("Maths", "Physics", null), byLabel.map { it.label }.toSet())
        assertEquals(null, byLabel.last().label)
    }

    @Test
    fun aSessionCountsOnTheDayItStartedInTheDevicesZone() {
        // 23:30 in Algiers (UTC+1) is 22:30 UTC on the 8th, but 00:30 on the 9th for a UTC+1 device.
        val sessions = listOf(session("2026-12-08T23:30:00Z", 20))

        assertEquals(0, focusStats(sessions, today, ZoneOffset.UTC, DayOfWeek.MONDAY).todaySeconds)
        assertEquals(20 * 60, focusStats(sessions, today, ZoneOffset.ofHours(1), DayOfWeek.MONDAY).todaySeconds)
    }
}
