package io.github.moudjib16.sahl.feature.counter.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class CounterWidgetDataTest {
    private lateinit var database: CounterDatabase
    private lateinit var repository: CounterRepository
    private lateinit var source: CounterWidgetData
    private val clock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CounterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CounterRepository(database.counterDao(), clock)
        source = CounterWidgetData(repository)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun latestIsNullWhenThereAreNoCounters() = runTest {
        assertNull(source.latest.first())
    }

    @Test
    fun incrementAddsOneStepThroughTheRepository() = runTest {
        repository.add("Laps", color = 0, step = 5, target = 20)

        val before = source.latest.first()!!
        assertEquals("Laps", before.name)
        assertEquals(0L, before.count)
        assertEquals(5, before.step)
        assertEquals(20, before.target)

        source.increment(before.id)

        val after = source.latest.first()!!
        assertEquals(before.id, after.id)
        assertEquals(5L, after.count)
    }

    @Test
    fun incrementingAMissingCounterChangesNothing() = runTest {
        source.increment(999)

        assertNull(source.latest.first())
    }
}
