package io.github.moudjib16.sahl.feature.timer.alarm

import java.time.Instant

/** An interface so repository tests can record calls without a real AlarmManager. */
interface AlarmScheduler {
    /** Wakes the app at [at], replacing any earlier alarm: there is only ever one timer. */
    fun schedule(at: Instant)
    fun cancel()
}
