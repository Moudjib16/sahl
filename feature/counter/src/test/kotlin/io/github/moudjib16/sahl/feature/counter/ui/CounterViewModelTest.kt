package io.github.moudjib16.sahl.feature.counter.ui

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.github.moudjib16.sahl.feature.counter.data.Counter
import io.github.moudjib16.sahl.feature.counter.data.CounterDatabase
import io.github.moudjib16.sahl.feature.counter.data.CounterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CounterViewModelTest {
    private lateinit var database: CounterDatabase
    private lateinit var repository: CounterRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CounterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CounterRepository(database.counterDao(), clock)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private suspend fun insert(count: Long, target: Int?) =
        database.counterDao().insert(Counter(name = "Dhikr", count = count, target = target, color = 0, position = 0, updatedAt = clock.instant()))

    @Test
    fun targetReachedFiresOnceForTheTapThatGetsThere() = runTest {
        val id = insert(count = 31, target = 33)
        val viewModel = CounterViewModel(repository, SavedStateHandle(mapOf("id" to id)))

        viewModel.targetReached.test {
            viewModel.increment()
            expectNoEvents()
            viewModel.increment()
            awaitItem()
            viewModel.increment()
            viewModel.decrement()
            viewModel.decrement()
            viewModel.increment()
            awaitItem()
            expectNoEvents()
        }
        assertEquals(33L, database.counterDao().get(id)?.count)
    }

    @Test
    fun deletedCounterComesBackWithUndo() = runTest {
        insert(count = 5, target = null)
        val viewModel = CountersViewModel(repository)
        val counter = repository.counters.first().single()

        viewModel.deleted.test {
            viewModel.delete(counter)
            assertEquals(counter, awaitItem())
        }
        assertEquals(emptyList<Counter>(), repository.counters.first())

        viewModel.undoDelete(counter)
        assertEquals(listOf(counter), repository.counters.first())
    }
}
