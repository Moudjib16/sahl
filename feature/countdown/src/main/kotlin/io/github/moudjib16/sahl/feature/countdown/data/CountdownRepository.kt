package io.github.moudjib16.sahl.feature.countdown.data

import io.github.moudjib16.sahl.core.common.currentDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** The next countdown with the day it was found for, so its days left always match that day. */
data class NextCountdown(val today: LocalDate, val countdown: Countdown?)

@Singleton
class CountdownRepository @Inject constructor(
    private val dao: CountdownDao,
    private val clock: Clock,
) {
    val countdowns: Flow<List<Countdown>> = dao.observeAll()

    /** Today, moving on at each midnight; see [currentDate]. */
    val today: Flow<LocalDate> = currentDate(clock)

    /** The next countdown from today on, following the date as it rolls over. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val next: Flow<NextCountdown> = today.flatMapLatest { day -> dao.observeNext(day).map { NextCountdown(day, it) } }

    suspend fun add(title: String, date: LocalDate, color: Int) {
        dao.insert(Countdown(title = title.trim(), date = date, color = color, createdAt = clock.instant()))
    }

    suspend fun update(countdown: Countdown) = dao.update(countdown.copy(title = countdown.title.trim()))

    suspend fun delete(countdown: Countdown) = dao.delete(countdown)

    /** Puts a deleted countdown back with its original id, for undo. */
    suspend fun restore(countdown: Countdown) {
        dao.insert(countdown)
    }
}
