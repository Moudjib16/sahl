package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class HabitsWidgetDataTest {
    private lateinit var database: HabitsDatabase
    private lateinit var repository: HabitsRepository
    private lateinit var source: HabitsWidgetData
    // 00:30 on 10 December in Algiers, still the 9th in UTC.
    private val clock = Clock.fixed(Instant.parse("2026-12-09T23:30:00Z"), ZoneId.of("Africa/Algiers"))

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HabitsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HabitsRepository(database.habitDao(), clock)
        source = HabitsWidgetData(repository)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun habit(name: String) = repository.habits.first().single { it.name == name }

    @Test
    fun showsOnlyUnarchivedHabitsScheduledTodayWithTodaysTick() = runTest {
        repository.add("Read", 0, EVERY_DAY)
        repository.add("Never", 0, 0)
        repository.add("Archived one", 0, EVERY_DAY)
        repository.setArchived(habit("Archived one"), archived = true)
        repository.toggle(habit("Read"), repository.today.first())

        val habits = source.today.first()

        assertEquals(listOf("Read"), habits.map { it.name })
        assertEquals(listOf(true), habits.map { it.isDone })
    }

    @Test
    fun untickedHabitShowsAsNotDoneAndOtherDaysDoNotCount() = runTest {
        repository.add("Read", 0, EVERY_DAY)
        repository.toggle(habit("Read"), repository.today.first().minusDays(1))

        val habits = source.today.first()

        assertEquals(listOf("Read"), habits.map { it.name })
        assertEquals(listOf(false), habits.map { it.isDone })
    }

    @Test
    fun emptyWhenNothingIsScheduledToday() = runTest {
        assertTrue(source.today.first().isEmpty())
    }

    @Test
    fun toggleTodayTicksAndUnticksTheLocalDayNotTheUtcOne() = runTest {
        repository.add("Read", 0, EVERY_DAY)
        val id = habit("Read").id

        source.toggleToday(id)

        assertEquals(listOf(true), source.today.first().map { it.isDone })
        assertEquals(listOf(LocalDate.of(2026, 12, 10)), repository.checks(id).first().map { it.date })

        source.toggleToday(id)

        assertEquals(listOf(false), source.today.first().map { it.isDone })
    }
}
