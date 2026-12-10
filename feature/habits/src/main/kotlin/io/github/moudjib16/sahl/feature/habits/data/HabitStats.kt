package io.github.moudjib16.sahl.feature.habits.data

import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class HabitStats(val currentStreak: Int, val bestStreak: Int)

/** The day weeks start on while the streak freeze is on; null when every miss breaks a streak. */
internal val UserPreferencesRepository.freezeWeekStart: Flow<DayOfWeek?>
    get() = combine(streakFreeze, weekStart) { on, start -> start.takeIf { on } }

/**
 * Streaks count scheduled days only: a day the habit is not scheduled neither breaks nor extends
 * a run, and days before [since] (when the habit was created) do not count at all. Today, when
 * not yet done, is still open: it does not break the streak.
 *
 * With [freezeWeekStart] set, the first missed day of each week starting on that day is treated
 * like a day off: it neither breaks nor extends a run. A second miss in the same week breaks it.
 */
fun Habit.stats(done: Set<LocalDate>, since: LocalDate, today: LocalDate, freezeWeekStart: DayOfWeek? = null): HabitStats {
    // Ticks added by hand before the creation day are history the user chose to record.
    val start = minOf(since, done.minOrNull() ?: since)
    val todayOpen = isScheduledOn(today) && today !in done
    val frozen = if (freezeWeekStart == null) {
        emptySet()
    } else {
        generateSequence(start) { it.plusDays(1) }
            .takeWhile { it.isBefore(today) }
            .filter { isScheduledOn(it) && it !in done }
            .groupBy { it.with(TemporalAdjusters.previousOrSame(freezeWeekStart)) }
            .values.mapTo(HashSet()) { it.first() }
    }
    val counts = { day: LocalDate -> isScheduledOn(day) && day !in frozen }

    var current = 0
    var day = if (todayOpen) today.minusDays(1) else today
    while (!day.isBefore(start)) {
        if (counts(day)) {
            if (day in done) current++ else break
        }
        day = day.minusDays(1)
    }

    var best = 0
    var run = 0
    day = start
    while (!day.isAfter(today)) {
        if (counts(day)) {
            if (day in done) {
                run++
                best = maxOf(best, run)
            } else if (day != today) {
                run = 0
            }
        }
        day = day.plusDays(1)
    }

    return HabitStats(current, best)
}
