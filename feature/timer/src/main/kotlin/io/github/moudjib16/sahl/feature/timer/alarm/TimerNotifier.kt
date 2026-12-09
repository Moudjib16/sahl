package io.github.moudjib16.sahl.feature.timer.alarm

import io.github.moudjib16.sahl.feature.timer.data.ActiveTimer
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind

/** What the timer shows outside the app. An interface so repository tests can record calls. */
interface TimerNotifier {
    /** The ongoing notification of a running phase; the system counts it down on its own. */
    fun showRunning(timer: ActiveTimer)
    fun showPaused(timer: ActiveTimer)

    /** Sound and vibration for the end of [finished], offering to start [next] of [nextMinutes]. */
    fun ring(finished: PhaseKind, next: PhaseKind, nextMinutes: Int)

    /** Removes the timer's notifications. */
    fun clear()
}
