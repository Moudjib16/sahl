package io.github.moudjib16.sahl.feature.countdown.data

import io.github.moudjib16.sahl.core.common.currentMinute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** The next countdown with the moment it was found for, so the time left always matches it. */
data class NextCountdown(val now: ZonedDateTime, val countdown: Countdown?)

@Singleton
class CountdownRepository @Inject constructor(
    private val dao: CountdownDao,
    private val clock: Clock,
) {
    val countdowns: Flow<List<Countdown>> = dao.observeAll()

    /** Now, to the minute; hours left need more than the date. See [currentMinute]. */
    val now: Flow<ZonedDateTime> = currentMinute(clock)

    /** The next countdown that has not passed, checked again each minute. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val next: Flow<NextCountdown> = now.flatMapLatest { now ->
        dao.observeFrom(now.toLocalDate()).map { upcoming -> NextCountdown(now, upcoming.firstOrNull { !it.isPast(now) }) }
    }

    suspend fun add(title: String, date: LocalDate, time: LocalTime?, inHours: Boolean, color: Int) {
        dao.insert(
            Countdown(title = title.trim(), date = date, time = time, inHours = inHours, color = color, createdAt = clock.instant()),
        )
    }

    suspend fun update(countdown: Countdown) = dao.update(countdown.copy(title = countdown.title.trim()))

    suspend fun delete(countdown: Countdown) = dao.delete(countdown)

    /** Puts a deleted countdown back with its original id, for undo. */
    suspend fun restore(countdown: Countdown) {
        dao.insert(countdown)
    }
}
