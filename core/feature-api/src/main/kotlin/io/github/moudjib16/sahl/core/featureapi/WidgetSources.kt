package io.github.moudjib16.sahl.core.featureapi

import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Read-only data for the home-screen widgets. Each feature binds its own source in Hilt, like
 * [SearchSource], so the widgets in the app module never depend on another feature's data classes.
 */

/** Open overdue tasks, then today's tasks with done ones included, for the Tasks widget. */
interface TodoWidgetSource {
    val today: Flow<List<WidgetTask>>
}

data class WidgetTask(
    val id: Long,
    val title: String,
    val isDone: Boolean,
    val isOverdue: Boolean,
)

/** The counter changed last, and the same step the app's + button adds. */
interface CounterWidgetSource {
    val latest: Flow<WidgetCounter?>

    suspend fun increment(id: Long)
}

data class WidgetCounter(
    val id: Long,
    val name: String,
    val count: Long,
    val step: Int,
    val target: Int?,
)

/** Unarchived habits scheduled today, with today's tick, which the widget can toggle. */
interface HabitsWidgetSource {
    val today: Flow<List<WidgetHabit>>

    suspend fun toggleToday(id: Long)
}

data class WidgetHabit(
    val id: Long,
    val name: String,
    val isDone: Boolean,
)

/** The next countdown that has not passed, already labeled in the feature's own strings. */
interface CountdownWidgetSource {
    val next: Flow<WidgetCountdown?>
}

data class WidgetCountdown(
    val id: Long,
    val title: String,
    val timeLeft: String,
    val date: String,
    /** When it is over, so the widget can be redrawn to drop it. */
    val endsAt: Instant,
)
