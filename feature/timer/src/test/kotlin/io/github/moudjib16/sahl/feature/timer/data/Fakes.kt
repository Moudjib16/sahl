package io.github.moudjib16.sahl.feature.timer.data

import io.github.moudjib16.sahl.feature.timer.alarm.AlarmScheduler
import io.github.moudjib16.sahl.feature.timer.alarm.TimerNotifier
import java.time.Instant

class FakeScheduler : AlarmScheduler {
    /** When the one alarm is set for, or null when there is none. */
    var scheduledAt: Instant? = null
    var scheduleCalls = 0

    override fun schedule(at: Instant) {
        scheduledAt = at
        scheduleCalls++
    }

    override fun cancel() {
        scheduledAt = null
    }
}

class FakeNotifier : TimerNotifier {
    /** What the notifications show now: "running", "paused", "rang focus->short_break" or null. */
    var shown: String? = null
    var rings = 0

    override fun showRunning(timer: ActiveTimer) {
        shown = "running"
    }

    override fun showPaused(timer: ActiveTimer) {
        shown = "paused"
    }

    override fun ring(finished: PhaseKind, next: PhaseKind, nextMinutes: Int) {
        rings++
        shown = "rang ${finished.name.lowercase()}->${next.name.lowercase()} $nextMinutes"
    }

    override fun clear() {
        shown = null
    }
}
