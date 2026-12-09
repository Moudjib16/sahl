package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TodoRepositoryTest {
    private lateinit var database: TodoDatabase
    private lateinit var repository: TodoRepository
    private val reminders = FakeReminderScheduler()

    // 23:30 on 7 December in Algiers (UTC+1) is still 22:30 UTC.
    private val clock = Clock.fixed(Instant.parse("2026-12-07T22:30:00Z"), ZoneId.of("Africa/Algiers"))

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
            .addCallback(SeedDefaultList("Personal"))
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database.taskDao(), database.taskListDao(), clock, reminders)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun add(title: String, dueAt: String) = repository.saveTask(
        Task(listId = repository.lists.first().first().id, title = title, dueAt = Instant.parse(dueAt), createdAt = clock.instant()),
    )

    private suspend fun titles(filter: TaskFilter) = repository.observeTasks(filter, null, "").first().map { it.title }

    @Test
    fun todayFollowsTheLocalCalendarDay() = runTest {
        add("local morning", "2026-12-06T23:30:00Z") // 00:30 on the 7th in Algiers
        add("local late night", "2026-12-07T22:45:00Z") // 23:45 on the 7th in Algiers
        add("local tomorrow", "2026-12-07T23:15:00Z") // 00:15 on the 8th in Algiers

        assertEquals(listOf("local morning", "local late night"), titles(TaskFilter.TODAY))
        assertEquals(listOf("local tomorrow"), titles(TaskFilter.UPCOMING))
        assertEquals(listOf("local morning"), titles(TaskFilter.OVERDUE))
    }

    @Test
    fun todayMovesOnAtMidnightWhileObserved() = runTest {
        // Queries run on the test scheduler, so virtual time only moves when the test says so.
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
            .addCallback(SeedDefaultList("Personal"))
            .setQueryCoroutineContext(StandardTestDispatcher(testScheduler))
            .allowMainThreadQueries()
            .build()
        val start = clock.instant()
        val moving = object : Clock() {
            override fun getZone(): ZoneId = clock.zone
            override fun withZone(zone: ZoneId) = throw UnsupportedOperationException()
            override fun instant(): Instant = start.plusMillis(testScheduler.currentTime)
        }
        val repository = TodoRepository(db.taskDao(), db.taskListDao(), moving, reminders)
        // 08:00 on the 8th in Algiers.
        repository.saveTask(Task(listId = repository.lists.first().first().id, title = "Call the bank", dueAt = Instant.parse("2026-12-08T07:00:00Z"), createdAt = start))

        repository.observeTasks(TaskFilter.TODAY, null, "").test {
            assertEquals(emptyList<String>(), awaitItem().map { it.title })
            advanceTimeBy(Duration.ofMinutes(31).toMillis())
            assertEquals(listOf("Call the bank"), awaitItem().map { it.title })
            cancelAndIgnoreRemainingEvents()
        }
        db.close()
    }

    @Test
    fun todayIsTwentyThreeHoursLongWhenTheClocksGoForward() = runTest {
        // Paris moves from UTC+1 to UTC+2 on 29 March 2026; a fixed 24-hour day would end an hour late.
        val paris = TodoRepository(database.taskDao(), database.taskListDao(), Clock.fixed(Instant.parse("2026-03-29T10:00:00Z"), ZoneId.of("Europe/Paris")), reminders)
        add("just after midnight", "2026-03-28T23:30:00Z") // 00:30 on the 29th, UTC+1
        add("late evening", "2026-03-29T21:45:00Z") // 23:45 on the 29th, UTC+2
        add("next day", "2026-03-29T22:15:00Z") // 00:15 on the 30th, UTC+2

        assertEquals(listOf("just after midnight", "late evening"), paris.observeTasks(TaskFilter.TODAY, null, "").first().map { it.title })
        assertEquals(listOf("next day"), paris.observeTasks(TaskFilter.UPCOMING, null, "").first().map { it.title })
    }

    @Test
    fun completingStampsAndUndoClearsCompletionTime() = runTest {
        val id = add("pay rent", "2026-12-07T12:00:00Z")
        val task = repository.getTask(id)!!

        repository.setDone(task, true)
        assertNotNull(repository.getTask(id)!!.completedAt)
        assertEquals(listOf("pay rent"), titles(TaskFilter.COMPLETED))

        repository.setDone(task, false)
        assertNull(repository.getTask(id)!!.completedAt)
    }

    @Test
    fun deletedTaskCanBeRestored() = runTest {
        val task = repository.getTask(add("call mom", "2026-12-07T18:00:00Z"))!!

        repository.deleteTask(task)
        repository.restoreTask(task)

        assertEquals(task, repository.getTask(task.id))
    }

    @Test
    fun futureReminderIsScheduledAndCancelledOnCompletion() = runTest {
        val at = Instant.parse("2026-12-08T08:00:00Z")
        val id = repository.saveTask(Task(listId = firstListId(), title = "dentist", reminderAt = at, createdAt = clock.instant()))
        assertEquals(at, reminders.scheduled[id])

        repository.setDone(repository.getTask(id)!!, true)
        assertNull(reminders.scheduled[id])
    }

    @Test
    fun pastReminderIsNotScheduled() = runTest {
        val at = Instant.parse("2026-12-07T08:00:00Z")
        val id = repository.saveTask(Task(listId = firstListId(), title = "missed", reminderAt = at, createdAt = clock.instant()))

        assertNull(reminders.scheduled[id])
    }

    @Test
    fun deletingCancelsAndRestoringReschedules() = runTest {
        val at = Instant.parse("2026-12-08T08:00:00Z")
        val task = repository.getTask(
            repository.saveTask(Task(listId = firstListId(), title = "bills", reminderAt = at, createdAt = clock.instant())),
        )!!

        repository.deleteTask(task)
        assertNull(reminders.scheduled[task.id])

        repository.restoreTask(task)
        assertEquals(at, reminders.scheduled[task.id])
    }

    @Test
    fun todaySummaryCountsTodayAndEarlierOpenTasks() = runTest {
        add("today open", "2026-12-07T09:00:00Z")
        repository.setDone(repository.getTask(add("today done", "2026-12-07T10:00:00Z"))!!, true)
        add("yesterday open", "2026-12-06T09:00:00Z")
        repository.setDone(repository.getTask(add("yesterday done", "2026-12-06T10:00:00Z"))!!, true)
        add("tomorrow", "2026-12-07T23:15:00Z") // 00:15 on the 8th in Algiers

        assertEquals(TodaySummary(dueToday = 2, doneToday = 1, overdue = 1), repository.observeToday().first())
    }

    private suspend fun firstListId() = repository.lists.first().first().id
}
