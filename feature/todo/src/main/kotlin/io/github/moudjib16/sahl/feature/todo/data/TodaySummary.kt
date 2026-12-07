package io.github.moudjib16.sahl.feature.todo.data

/**
 * [dueToday] counts every task due today, done or not; [overdue] counts open tasks
 * from earlier days, so the two never overlap.
 */
data class TodaySummary(val dueToday: Int, val doneToday: Int, val overdue: Int) {
    val open: Int get() = dueToday - doneToday + overdue
}
