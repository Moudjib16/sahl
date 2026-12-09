package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class HabitsRepositoryTest {
    private lateinit var database: HabitsDatabase
    private lateinit var repository: HabitsRepository
    // 00:30 on 9 December in Algiers is still the 8th in UTC.
    private val clock = Clock.fixed(Instant.parse("2026-12-08T23:30:00Z"), ZoneId.of("Africa/Algiers"))

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HabitsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HabitsRepository(database.habitDao(), clock)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun habit(name: String) = repository.habits.first().single { it.name == name }

    @Test
    fun togglingTwiceLeavesTheDayUndone() = runTest {
        repository.add("Read", 0, EVERY_DAY)
        val read = habit("Read")
        val day = LocalDate.of(2026, 12, 9)

        repository.toggle(read, day)
        assertEquals(listOf(HabitCheck(read.id, day)), repository.checks(read.id).first())
        repository.toggle(read, day)
        assertEquals(emptyList<HabitCheck>(), repository.checks(read.id).first())
    }

    @Test
    fun deletingAHabitDeletesItsHistory() = runTest {
        repository.add("Read", 0, EVERY_DAY)
        repository.add("Run", 0, EVERY_DAY)
        repository.toggle(habit("Read"), LocalDate.of(2026, 12, 9))
        repository.toggle(habit("Run"), LocalDate.of(2026, 12, 9))

        repository.delete(habit("Read"))

        assertEquals(listOf("Run"), repository.checks.first().map { check -> repository.habits.first().single { it.id == check.habitId }.name })
    }

    @Test
    fun movingSwapsNeighboursAndTheStartDayIsLocal() = runTest {
        repository.add("Read", 0, EVERY_DAY)
        repository.add("Run", 0, EVERY_DAY)

        repository.move(habit("Run"), -1)

        assertEquals(listOf("Run", "Read"), repository.habits.first().map { it.name })
        assertEquals(LocalDate.of(2026, 12, 9), repository.startDate(habit("Read")))
    }
}
