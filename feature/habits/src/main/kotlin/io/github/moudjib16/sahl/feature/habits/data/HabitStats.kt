package io.github.moudjib16.sahl.feature.habits.data

import java.time.LocalDate

/** How many past days the completion rate looks at, today included. */
const val RATE_DAYS = 30L

data class HabitStats(
    val currentStreak: Int,
    val bestStreak: Int,
    /** Share of scheduled days done in the last [RATE_DAYS] days, or null when none were scheduled yet. */
    val rate: Float?,
)

/**
 * Streaks count scheduled days only: a day the habit is not scheduled neither breaks nor extends
 * a run, and days before [since] (when the habit was created) do not count at all. Today, when
 * not yet done, is still open: it neither breaks the streak nor lowers the rate.
 */
fun Habit.stats(done: Set<LocalDate>, since: LocalDate, today: LocalDate): HabitStats {
    // Ticks added by hand before the creation day are history the user chose to record.
    val start = minOf(since, done.minOrNull() ?: since)
    val todayOpen = isScheduledOn(today) && today !in done

    var current = 0
    var day = if (todayOpen) today.minusDays(1) else today
    while (!day.isBefore(start)) {
        if (isScheduledOn(day)) {
            if (day in done) current++ else break
        }
        day = day.minusDays(1)
    }

    var best = 0
    var run = 0
    day = start
    while (!day.isAfter(today)) {
        if (isScheduledOn(day)) {
            if (day in done) {
                run++
                best = maxOf(best, run)
            } else if (day != today) {
                run = 0
            }
        }
        day = day.plusDays(1)
    }

    var scheduled = 0
    var hits = 0
    day = maxOf(start, today.minusDays(RATE_DAYS - 1))
    while (!day.isAfter(today)) {
        if (isScheduledOn(day) && !(day == today && todayOpen)) {
            scheduled++
            if (day in done) hits++
        }
        day = day.plusDays(1)
    }

    return HabitStats(current, best, if (scheduled == 0) null else hits.toFloat() / scheduled)
}
