package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.todo.TaskEditRoute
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
class TodoSearchSourceTest {
    private lateinit var database: TodoDatabase
    private lateinit var repository: TodoRepository
    private lateinit var source: TodoSearchSource
    private val clock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
            .addCallback(SeedDefaultList("Personal"))
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database, clock, FakeReminderScheduler())
        source = TodoSearchSource(repository, completedLabel = { "Completed" })
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun matchesTitleAndNotesCaseInsensitivelyWithOpenTasksFirst() = runTest {
        val listId = repository.lists.first().first().id
        val doneId = repository.saveTask(
            Task(listId = listId, title = "Pay internet bill", isDone = true, completedAt = clock.instant(), createdAt = clock.instant()),
        )
        val openId = repository.saveTask(
            Task(listId = listId, title = "Call provider", notes = "Check Internet speed\nAsk about fiber", createdAt = clock.instant()),
        )
        repository.saveTask(Task(listId = listId, title = "Buy milk", createdAt = clock.instant()))

        val results = source.search("INTERNET").first()
        assertEquals(2, results.size)
        assertEquals("Call provider", results[0].title)
        assertEquals("Check Internet speed", results[0].detail)
        assertEquals(TaskEditRoute(taskId = openId), results[0].route)

        assertEquals("Pay internet bill", results[1].title)
        assertEquals("Completed", results[1].detail)
        assertEquals(TaskEditRoute(taskId = doneId), results[1].route)
    }

    @Test
    fun emptyOrUnmatchedQueryReturnsEmpty() = runTest {
        val listId = repository.lists.first().first().id
        repository.saveTask(Task(listId = listId, title = "50% discount", createdAt = clock.instant()))

        assertTrue(source.search("   ").first().isEmpty())
        assertTrue(source.search("groceries").first().isEmpty())
        assertEquals(listOf("50% discount"), source.search("%").first().map { it.title })
    }
}
