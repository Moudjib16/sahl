package io.github.moudjib16.sahl.feature.todo.data

import java.time.LocalDate
import java.time.LocalDateTime

enum class Repeat { NONE, DAILY, WEEKLY, MONTHLY, YEARLY }

/**
 * Counted from [from] in one go rather than one step at a time, so a task on the 31st that skips
 * several months is not pulled back to the 28th by February on the way.
 */
internal fun Repeat.advance(from: LocalDateTime, steps: Long): LocalDateTime = when (this) {
    Repeat.NONE -> from
    Repeat.DAILY -> from.plusDays(steps)
    Repeat.WEEKLY -> from.plusWeeks(steps)
    Repeat.MONTHLY -> from.plusMonths(steps)
    Repeat.YEARLY -> from.plusYears(steps)
}

/** The number of steps that takes [due] to its first date after [today]; always at least one. */
internal fun Repeat.stepsPast(due: LocalDateTime, today: LocalDate): Long {
    require(this != Repeat.NONE) { "A task that does not repeat has no next date" }
    var steps = 1L
    while (!advance(due, steps).toLocalDate().isAfter(today)) steps++
    return steps
}
