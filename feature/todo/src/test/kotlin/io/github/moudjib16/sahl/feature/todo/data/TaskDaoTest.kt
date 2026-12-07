package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.ui.SwatchColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class TaskDaoTest {
    private lateinit var database: TodoDatabase
    private val taskDao get() = database.taskDao()
    private val listDao get() = database.taskListDao()

    private val now = Instant.parse("2026-12-07T10:00:00Z")
    private val startOfToday = Instant.parse("2026-12-07T00:00:00Z")
    private val startOfTomorrow = Instant.parse("2026-12-08T00:00:00Z")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
            .addCallback(SeedDefaultList("Personal"))
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun defaultListId() = listDao.observeAll().first().first().id

    private suspend fun insert(title: String, dueAt: Instant? = null, isDone: Boolean = false, notes: String? = null, listId: Long? = null) =
        taskDao.insert(
            Task(
                listId = listId ?: defaultListId(),
                title = title,
                notes = notes,
                dueAt = dueAt,
                isDone = isDone,
                completedAt = if (isDone) now else null,
                createdAt = now,
            ),
        )

    private suspend fun titles(isDone: Boolean? = null, dueFrom: Instant? = null, dueBefore: Instant? = null, query: String = "") =
        taskDao.observe(null, isDone, dueFrom?.toEpochMilli(), dueBefore?.toEpochMilli(), query).first().map { it.title }

    @Test
    fun seedsTheDefaultList() = runTest {
        assertEquals(listOf("Personal"), listDao.observeAll().first().map { it.name })
    }

    @Test
    fun dueDateBoundsSelectTheRightTasks() = runTest {
        insert("yesterday", dueAt = now - Duration.ofDays(1))
        insert("this morning", dueAt = now - Duration.ofHours(2))
        insert("tonight", dueAt = now + Duration.ofHours(8))
        insert("tomorrow", dueAt = now + Duration.ofDays(1))
        insert("someday")
        insert("finished", dueAt = now, isDone = true)

        assertEquals(listOf("this morning", "tonight"), titles(isDone = false, dueFrom = startOfToday, dueBefore = startOfTomorrow))
        assertEquals(listOf("tomorrow"), titles(isDone = false, dueFrom = startOfTomorrow))
        assertEquals(listOf("yesterday", "this morning"), titles(isDone = false, dueBefore = now))
        assertEquals(listOf("finished"), titles(isDone = true))
        assertEquals(listOf("yesterday", "this morning", "tonight", "tomorrow", "someday", "finished"), titles())
    }

    @Test
    fun searchMatchesTitleAndNotes() = runTest {
        insert("Buy bread")
        insert("Call the bank", notes = "ask about the bread maker refund")
        insert("Water plants")

        assertEquals(listOf("Buy bread", "Call the bank"), titles(query = "bread").sorted())
    }

    @Test
    fun deletingAListDeletesItsTasks() = runTest {
        val listId = listDao.insert(TaskList(name = "Work", color = SwatchColors[1], icon = "list", position = 1))
        insert("Report", listId = listId)
        insert("Groceries")

        listDao.delete(listDao.observeAll().first().single { it.id == listId })

        assertEquals(listOf("Groceries"), titles())
    }

    @Test
    fun pendingRemindersSkipsPastAndFinishedTasks() = runTest {
        val listId = defaultListId()
        taskDao.insert(Task(listId = listId, title = "past", reminderAt = now - Duration.ofMinutes(5), createdAt = now))
        taskDao.insert(Task(listId = listId, title = "future", reminderAt = now + Duration.ofMinutes(5), createdAt = now))
        taskDao.insert(Task(listId = listId, title = "done", isDone = true, reminderAt = now + Duration.ofMinutes(5), createdAt = now))

        assertEquals(listOf("future"), taskDao.pendingReminders(now.toEpochMilli()).map { it.title })
    }
}
