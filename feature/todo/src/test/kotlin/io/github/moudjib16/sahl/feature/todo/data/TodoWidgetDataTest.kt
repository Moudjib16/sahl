package io.github.moudjib16.sahl.feature.todo.data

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
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class TodoWidgetDataTest {
    private lateinit var database: TodoDatabase
    private lateinit var repository: TodoRepository
    private lateinit var source: TodoWidgetData
    private val clock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
            .addCallback(SeedDefaultList("Personal"))
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database, clock, FakeReminderScheduler())
        source = TodoWidgetData(repository)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun showsOpenOverdueTasksFirstThenTodaysIncludingDoneOnes() = runTest {
        val listId = repository.lists.first().first().id
        repository.saveTask(Task(listId = listId, title = "Open today", dueAt = Instant.parse("2026-12-10T07:00:00Z"), createdAt = clock.instant()))
        repository.saveTask(
            Task(
                listId = listId,
                title = "Done today",
                dueAt = Instant.parse("2026-12-10T08:00:00Z"),
                isDone = true,
                completedAt = clock.instant(),
                createdAt = clock.instant(),
            ),
        )
        repository.saveTask(Task(listId = listId, title = "Tomorrow", dueAt = Instant.parse("2026-12-11T07:00:00Z"), createdAt = clock.instant()))
        repository.saveTask(Task(listId = listId, title = "Yesterday", dueAt = Instant.parse("2026-12-09T07:00:00Z"), createdAt = clock.instant()))
        repository.saveTask(
            Task(
                listId = listId,
                title = "Done yesterday",
                dueAt = Instant.parse("2026-12-09T08:00:00Z"),
                isDone = true,
                completedAt = clock.instant(),
                createdAt = clock.instant(),
            ),
        )
        repository.saveTask(Task(listId = listId, title = "No due date", createdAt = clock.instant()))

        val tasks = source.today.first()

        assertEquals(listOf("Yesterday", "Open today", "Done today"), tasks.map { it.title })
        assertEquals(listOf(false, false, true), tasks.map { it.isDone })
        assertEquals(listOf(true, false, false), tasks.map { it.isOverdue })
        assertTrue(tasks.all { it.id > 0 })
    }

    @Test
    fun emptyWhenNothingIsDueToday() = runTest {
        assertTrue(source.today.first().isEmpty())
    }
}
