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
        repository = TodoRepository(database, clock, reminders)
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
        val repository = TodoRepository(db, moving, reminders)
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
        val paris = TodoRepository(database, Clock.fixed(Instant.parse("2026-03-29T10:00:00Z"), ZoneId.of("Europe/Paris")), reminders)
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

        repository.saveTask(task, listOf(Subtask(taskId = 0, title = "ask about the trip", isDone = true, position = 0)))
        val subtasks = repository.getSubtasks(task.id)

        repository.restoreTask(task, repository.deleteTask(task))

        assertEquals(task, repository.getTask(task.id))
        assertEquals(subtasks, repository.getSubtasks(task.id))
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

        val subtasks = repository.deleteTask(task)
        assertNull(reminders.scheduled[task.id])

        repository.restoreTask(task, subtasks)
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

    @Test
    fun savingReplacesSubtasksInTheGivenOrder() = runTest {
        val id = add("trip", "2026-12-09T08:00:00Z")
        repository.saveTask(repository.getTask(id)!!, listOf(sub("tickets"), sub("hotel")))
        repository.saveTask(repository.getTask(id)!!, listOf(sub("hotel"), sub("visa", isDone = true)))

        assertEquals(listOf("hotel" to false, "visa" to true), repository.getSubtasks(id).map { it.title to it.isDone })
        assertEquals(SubtaskProgress(id, done = 1, total = 2), repository.subtaskProgress.first()[id])

        repository.saveTask(repository.getTask(id)!!.copy(title = "holiday"))
        assertEquals(2, repository.getSubtasks(id).size)
    }

    @Test
    fun completingALateRepeatingTaskCreatesItsNextOccurrenceAfterToday() = runTest {
        // Due 08:00 on 5 December in Algiers, reminded half an hour before.
        val id = repository.saveTask(
            Task(
                listId = firstListId(),
                title = "water the plants",
                dueAt = Instant.parse("2026-12-05T07:00:00Z"),
                reminderAt = Instant.parse("2026-12-05T06:30:00Z"),
                repeat = Repeat.DAILY,
                createdAt = clock.instant(),
            ),
            listOf(sub("balcony", isDone = true), sub("kitchen")),
        )
        val task = repository.getTask(id)!!

        val nextId = repository.setDone(task, true)!!

        val next = repository.getTask(nextId)!!
        assertEquals(Instant.parse("2026-12-08T07:00:00Z"), next.dueAt)
        assertEquals(Instant.parse("2026-12-08T06:30:00Z"), next.reminderAt)
        assertEquals(Repeat.DAILY to false, next.repeat to next.isDone)
        assertEquals(listOf("balcony" to false, "kitchen" to false), repository.getSubtasks(nextId).map { it.title to it.isDone })
        assertEquals(listOf(true, false), repository.getSubtasks(id).map { it.isDone })
        assertEquals(next.reminderAt, reminders.scheduled[nextId])

        repository.undoDone(task, nextId)

        assertNull(repository.getTask(nextId))
        assertNull(reminders.scheduled[nextId])
        assertEquals(task, repository.getTask(id))
    }

    @Test
    fun completingATaskThatDoesNotRepeatCreatesNothing() = runTest {
        val task = repository.getTask(add("once", "2026-12-07T09:00:00Z"))!!

        assertNull(repository.setDone(task, true))
        assertEquals(listOf("once"), titles(TaskFilter.ALL))
    }

    @Test
    fun movingToTodayKeepsTimesStillAheadAndOtherwiseUsesTheEndOfTheDay() = runTest {
        // It is 23:30 on 7 December in Algiers.
        val late = repository.getTask(add("late", "2026-12-05T22:45:00Z"))!! // 23:45 on the 5th
        val morning = repository.getTask(add("morning", "2026-12-06T09:00:00Z"))!! // 10:00 on the 6th
        val dateOnly = repository.getTask(add("date only", "2026-12-06T22:59:00Z"))!! // end of the 6th

        repository.moveToToday(listOf(late, morning, dateOnly))

        assertEquals(Instant.parse("2026-12-07T22:45:00Z"), repository.getTask(late.id)!!.dueAt)
        assertEquals(Instant.parse("2026-12-07T22:59:00Z"), repository.getTask(morning.id)!!.dueAt)
        assertEquals(Instant.parse("2026-12-07T22:59:00Z"), repository.getTask(dateOnly.id)!!.dueAt)
        assertEquals(emptyList<String>(), titles(TaskFilter.OVERDUE))

        repository.restoreDueDates(listOf(late, morning, dateOnly))
        assertEquals(listOf(late, morning, dateOnly), listOf(late, morning, dateOnly).map { repository.getTask(it.id) })
    }

    @Test
    fun reorderingListsSavesTheNewOrder() = runTest {
        repository.addList("Work", 0)
        repository.addList("Groceries", 0)
        val ids = repository.lists.first().map { it.id }

        repository.reorderLists(listOf(ids[2], ids[0], ids[1]))

        assertEquals(listOf("Groceries", "Personal", "Work"), repository.lists.first().map { it.name })
    }

    private fun sub(title: String, isDone: Boolean = false) = Subtask(taskId = 0, title = title, isDone = isDone, position = 0)

    private suspend fun firstListId() = repository.lists.first().first().id
}
