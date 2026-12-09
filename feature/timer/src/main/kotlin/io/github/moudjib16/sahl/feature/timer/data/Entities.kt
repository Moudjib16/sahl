package io.github.moudjib16.sahl.feature.timer.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import kotlinx.serialization.Serializable
import java.time.Instant

enum class PhaseKind { FOCUS, SHORT_BREAK, LONG_BREAK }

enum class TimerStatus {
    RUNNING,
    PAUSED,

    /** The phase has ended and the timer waits for the user to start the next one. */
    DONE,
}

/** One finished or interrupted focus phase; breaks are not recorded. */
@Entity(tableName = "study_sessions")
@Serializable
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String? = null,
    @Serializable(with = InstantAsMillis::class) val startedAt: Instant,
    val plannedSeconds: Int,
    /** Time actually spent focusing: the full plan when [completed], less when skipped or stopped early. */
    val actualSeconds: Int,
    val completed: Boolean,
)

/** The user's lengths; always a single row with id 1. */
@Entity(tableName = "timer_settings")
@Serializable
data class TimerSettings(
    @PrimaryKey val id: Int = 1,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    /** Every this many focus phases the break is the long one. */
    val longBreakEvery: Int = 4,
) {
    val isValid: Boolean
        get() = focusMinutes in FocusRange && shortBreakMinutes in ShortBreakRange &&
            longBreakMinutes in LongBreakRange && longBreakEvery in EveryRange

    fun minutesFor(kind: PhaseKind): Int = when (kind) {
        PhaseKind.FOCUS -> focusMinutes
        PhaseKind.SHORT_BREAK -> shortBreakMinutes
        PhaseKind.LONG_BREAK -> longBreakMinutes
    }

    companion object {
        val FocusRange = 1..180
        val ShortBreakRange = 1..60
        val LongBreakRange = 1..120
        val EveryRange = 2..10
    }
}

/**
 * The timer that is running, paused or waiting for the next phase; a single row with id 1, absent
 * when idle. Time is kept as the end [Instant], never as a ticking counter, so it survives process
 * death and reboot: what is left is always worked out from the clock.
 */
@Entity(tableName = "active_timer")
data class ActiveTimer(
    @PrimaryKey val id: Int = 1,
    val kind: PhaseKind,
    val label: String? = null,
    val status: TimerStatus,
    val startedAt: Instant,
    val plannedSeconds: Int,
    /** When a running phase ends; null while paused or done. */
    val endAt: Instant? = null,
    /** What is left while paused; 0 otherwise. */
    val pausedRemainingSeconds: Int = 0,
    /** Focus phases ended in this cycle, so the break after the n-th one can be the long one. */
    val focusCount: Int = 0,
)
