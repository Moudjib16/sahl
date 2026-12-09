package io.github.moudjib16.sahl.feature.countdown.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.github.moudjib16.sahl.feature.countdown.data.Countdown
import io.github.moudjib16.sahl.feature.countdown.data.CountdownDatabase
import io.github.moudjib16.sahl.feature.countdown.data.CountdownRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CountdownListViewModelTest {
    private lateinit var database: CountdownDatabase
    private val scheduler = TestCoroutineScheduler()

    // 23:00 on 9 December in Algiers, moving with the test's virtual time.
    private val start = Instant.parse("2026-12-09T22:00:00Z")
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneId.of("Africa/Algiers")
        override fun withZone(zone: ZoneId) = throw UnsupportedOperationException()
        override fun instant(): Instant = start.plusMillis(scheduler.currentTime)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        // Queries on the test scheduler too, so runTest cannot skip ahead to midnight while one is in flight.
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CountdownDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private suspend fun insert(title: String, date: String, time: String? = null, archived: Boolean = false) =
        database.countdownDao().insert(
            Countdown(title = title, date = LocalDate.parse(date), time = time?.let(LocalTime::parse), color = 0, archived = archived, createdAt = start),
        )

    private suspend fun ReceiveTurbine<CountdownListUiState>.awaitState(predicate: (CountdownListUiState) -> Boolean): CountdownListUiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    @Test
    fun todaysCountdownMovesToPastAtMidnight() = runTest {
        insert("Exam", "2026-12-09")
        insert("Trip", "2026-12-20")
        insert("Old", "2026-10-01", archived = true)
        val viewModel = CountdownListViewModel(CountdownRepository(database.countdownDao(), clock))

        viewModel.uiState.test {
            val evening = awaitState { !it.isLoading && it.upcoming.size + it.past.size == 2 }
            assertEquals(LocalDate.of(2026, 12, 9), evening.now?.toLocalDate())
            assertEquals(listOf("Exam", "Trip"), evening.upcoming.map { it.title })
            assertEquals(listOf("Old"), evening.archived.map { it.title })

            advanceTimeBy(Duration.ofHours(1).plusSeconds(1).toMillis())

            val midnight = awaitState { it.now?.toLocalDate() == LocalDate.of(2026, 12, 10) }
            assertEquals(listOf("Trip"), midnight.upcoming.map { it.title })
            assertEquals(listOf("Exam"), midnight.past.map { it.title })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aTimedCountdownMovesToPastAtItsTime() = runTest {
        insert("Call", "2026-12-09", time = "23:30")
        val viewModel = CountdownListViewModel(CountdownRepository(database.countdownDao(), clock))

        viewModel.uiState.test {
            assertEquals(listOf("Call"), awaitState { it.upcoming.isNotEmpty() }.upcoming.map { it.title })

            advanceTimeBy(Duration.ofMinutes(30).toMillis())

            assertEquals(listOf("Call"), awaitState { it.past.isNotEmpty() }.past.map { it.title })
            cancelAndIgnoreRemainingEvents()
        }
    }
}
