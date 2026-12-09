package io.github.moudjib16.sahl.core.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

/**
 * Today in the clock's time zone, emitted again at each local midnight, so screens built on dates
 * roll over while they stay open. Collected only while a screen is visible: a phone asleep past
 * midnight gets the new day when the screen collects again, not from this timer.
 */
fun currentDate(clock: Clock): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now(clock))
        delay(millisUntilNextDay(clock))
    }
}.distinctUntilChanged()

/** Time until the next local midnight; days around a clock change last 23 or 25 hours. */
internal fun millisUntilNextDay(clock: Clock): Long {
    val nextDay = LocalDate.now(clock).plusDays(1).atStartOfDay(clock.zone).toInstant()
    // At least a millisecond, so a timer that fires a moment early cannot spin.
    return Duration.between(clock.instant(), nextDay).toMillis().coerceAtLeast(1)
}
