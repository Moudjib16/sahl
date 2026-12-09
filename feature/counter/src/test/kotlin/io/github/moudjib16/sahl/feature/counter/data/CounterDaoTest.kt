package io.github.moudjib16.sahl.feature.counter.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class CounterDaoTest {
    private lateinit var database: CounterDatabase
    private val dao get() = database.counterDao()
    private val created = Instant.parse("2026-12-09T08:00:00Z")
    private val later = Instant.parse("2026-12-09T09:00:00Z")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CounterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun insert(name: String, count: Long = 0, step: Int = 1, target: Int? = null) =
        dao.insert(Counter(name = name, count = count, step = step, target = target, color = 0, position = dao.nextPosition(), updatedAt = created))

    private suspend fun names() = dao.observeAll().first().map { it.name }

    @Test
    fun incrementAddsTheStepAndReturnsTheSavedCounter() = runTest {
        val id = insert("Laps", count = 3, step = 5)

        val saved = dao.increment(id, later)

        assertEquals(8L, saved?.count)
        assertEquals(later, saved?.updatedAt)
    }

    @Test
    fun decrementStopsAtZero() = runTest {
        val id = insert("Stock", count = 3, step = 2)

        dao.decrement(id, later)
        assertEquals(1L, dao.get(id)?.count)
        dao.decrement(id, later)
        assertEquals(0L, dao.get(id)?.count)
        dao.decrement(id, later)
        assertEquals(0L, dao.get(id)?.count)
    }

    @Test
    fun resetGoesBackToZero() = runTest {
        val id = insert("Dhikr", count = 99)

        dao.reset(id, later)

        assertEquals(0L, dao.get(id)?.count)
    }

    @Test
    fun theTargetIsReachedOnlyByTheStepThatCrossesIt() = runTest {
        val id = insert("Dhikr", count = 31, target = 33)

        assertFalse(dao.increment(id, later)!!.stepReachedTarget())
        assertTrue(dao.increment(id, later)!!.stepReachedTarget())
        assertFalse(dao.increment(id, later)!!.stepReachedTarget())
    }

    @Test
    fun aStepThatJumpsPastTheTargetStillReachesIt() = runTest {
        val id = insert("Pages", count = 8, step = 5, target = 10)

        assertTrue(dao.increment(id, later)!!.stepReachedTarget())
    }

    @Test
    fun moveSwapsWithTheNeighbourAndStopsAtTheEnds() = runTest {
        val a = insert("A")
        insert("B")
        val c = insert("C")

        dao.move(c, -1)
        assertEquals(listOf("A", "C", "B"), names())
        dao.move(a, -1)
        assertEquals(listOf("A", "C", "B"), names())
        dao.move(a, 1)
        assertEquals(listOf("C", "A", "B"), names())
    }

    @Test
    fun latestIsTheCounterChangedLast() = runTest {
        insert("A")
        val b = insert("B")
        assertEquals(1, dao.observeLatest().first().size)

        dao.increment(b, later)

        assertEquals("B", dao.observeLatest().first().single().name)
    }
}
