package io.github.moudjib16.sahl.core.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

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

/**
 * The current moment to the minute, emitted again at the start of each minute, for screens that
 * show hours or minutes left. Like [currentDate], it runs only while collected.
 */
fun currentMinute(clock: Clock): Flow<ZonedDateTime> = flow {
    while (true) {
        val now = ZonedDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES)
        emit(now)
        delay(Duration.between(clock.instant(), now.plusMinutes(1).toInstant()).toMillis().coerceAtLeast(1))
    }
}.distinctUntilChanged()

/** Time until the next local midnight; days around a clock change last 23 or 25 hours. */
internal fun millisUntilNextDay(clock: Clock): Long {
    val nextDay = LocalDate.now(clock).plusDays(1).atStartOfDay(clock.zone).toInstant()
    // At least a millisecond, so a timer that fires a moment early cannot spin.
    return Duration.between(clock.instant(), nextDay).toMillis().coerceAtLeast(1)
}
