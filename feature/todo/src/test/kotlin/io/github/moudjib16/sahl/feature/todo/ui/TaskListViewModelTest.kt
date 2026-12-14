package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.todo.data.FakeReminderScheduler
import io.github.moudjib16.sahl.feature.todo.data.SeedDefaultList
import io.github.moudjib16.sahl.feature.todo.data.Task
import io.github.moudjib16.sahl.feature.todo.data.TaskFilter
import io.github.moudjib16.sahl.feature.todo.data.TodoDatabase
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TaskListViewModelTest {
    private lateinit var database: TodoDatabase
    private lateinit var repository: TodoRepository

    // 23:30 on 7 December in Algiers.
    private val clock = Clock.fixed(Instant.parse("2026-12-07T22:30:00Z"), ZoneId.of("Africa/Algiers"))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
            .addCallback(SeedDefaultList("Personal"))
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database, clock, FakeReminderScheduler())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(vararg saved: Pair<String, Any?>, links: FeatureLinks = FeatureLinks { null }) =
        TaskListViewModel(repository, links, SavedStateHandle(mapOf(*saved)))

    private suspend fun add(title: String, dueAt: String?, notes: String? = null, listId: Long? = null): Long =
        repository.saveTask(
            Task(
                listId = listId ?: repository.lists.first().first().id,
                title = title,
                notes = notes,
                dueAt = dueAt?.let(Instant::parse),
                createdAt = clock.instant(),
            ),
        )

    // Room delivers query results from its own threads, so states are awaited until they settle.
    // Titles are compared as a set: tasks created at the same fixed instant have no defined order.
    private suspend fun ReceiveTurbine<TaskListUiState>.awaitTitles(vararg titles: String): TaskListUiState {
        while (true) {
            val state = awaitItem()
            if (!state.isLoading && state.tasks.map { it.title }.toSet() == titles.toSet()) return state
        }
    }

    @Test
    fun startsOnTodayAndSwitchesFilters() = runTest {
        add("today", "2026-12-07T09:00:00Z")
        add("tomorrow", "2026-12-08T09:00:00Z")
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(TaskFilter.TODAY, awaitTitles("today").filter)

            viewModel.selectFilter(TaskFilter.UPCOMING)
            awaitTitles("tomorrow")
        }
    }

    @Test
    fun filterIsRestoredFromSavedState() = runTest {
        add("today", "2026-12-07T09:00:00Z")
        add("tomorrow", "2026-12-08T09:00:00Z")

        viewModel("filter" to TaskFilter.UPCOMING).uiState.test {
            assertEquals(TaskFilter.UPCOMING, awaitTitles("tomorrow").filter)
        }
    }

    @Test
    fun selectedListNarrowsTasksAndFallsBackWhenDeleted() = runTest {
        repository.addList("Work", 0)
        val work = repository.lists.first().first { it.name == "Work" }
        add("personal task", null)
        add("work task", null, listId = work.id)
        val viewModel = viewModel("filter" to TaskFilter.ALL)

        viewModel.uiState.test {
            awaitTitles("personal task", "work task")

            viewModel.selectList(work.id)
            assertEquals(work.id, awaitTitles("work task").selectedListId)

            repository.deleteList(work)
            assertNull(awaitTitles("personal task").selectedListId)
        }
    }

    @Test
    fun searchMatchesTitlesAndNotes() = runTest {
        add("buy bread", null)
        add("groceries", null, notes = "milk and bread")
        add("call the bank", null)
        val viewModel = viewModel("filter" to TaskFilter.ALL)

        viewModel.uiState.test {
            awaitTitles("call the bank", "groceries", "buy bread")

            viewModel.updateQuery("bread")
            // The query is Compose state; outside a running UI, snapshot changes must be announced by hand.
            Snapshot.sendApplyNotifications()
            awaitTitles("groceries", "buy bread")
        }
    }

    @Test
    fun completingSendsAnEventThatUndoes() = runTest {
        val task = repository.getTask(add("pay rent", "2026-12-07T09:00:00Z"))!!
        val viewModel = viewModel()

        viewModel.uiState.test {
            awaitTitles("pay rent")

            viewModel.setDone(task, true)
            awaitTitles()

            val event = viewModel.events.first()
            assertEquals(TaskListEvent.Completed(task, nextId = null), event)

            viewModel.undo(event)
            awaitTitles("pay rent")
        }
    }

    @Test
    fun completingAnAlreadyCompletedTaskSendsNoSecondEvent() = runTest {
        val task = repository.getTask(add("pay rent", "2026-12-07T09:00:00Z"))!!
        val viewModel = viewModel()

        viewModel.setDone(task, true)
        assertEquals(TaskListEvent.Completed(task, nextId = null), viewModel.events.first())

        viewModel.setDone(repository.getTask(task.id)!!, true)

        val other = repository.getTask(add("water plants", "2026-12-07T09:00:00Z"))!!
        viewModel.setDone(other, true)
        assertEquals(TaskListEvent.Completed(other, nextId = null), viewModel.events.first())
    }

    @Test
    fun movingOverdueTasksToTodayCanBeUndone() = runTest {
        add("late", "2026-12-06T09:00:00Z")
        val viewModel = viewModel("filter" to TaskFilter.OVERDUE)

        viewModel.uiState.test {
            awaitTitles("late")

            viewModel.moveOverdueToToday()
            awaitTitles()
            val event = viewModel.events.first()

            viewModel.undo(event)
            awaitTitles("late")
        }
    }

    @Test
    fun completingABillTaskOffersLoggingAnExpenseWhenBudgetIsVisible() = runTest {
        val bill = repository.getTask(add("Pay electricity bill", "2026-12-07T09:00:00Z"))!!
        val chore = repository.getTask(add("Water the plants", "2026-12-07T09:00:00Z"))!!
        var captured: FeatureIntent? = null
        val viewModel = viewModel(
            links = FeatureLinks { intent ->
                captured = intent
                "budget-bills"
            },
        )

        viewModel.setDone(bill, true)
        assertEquals(TaskListEvent.Completed(bill, nextId = null, budgetRoute = "budget-bills"), viewModel.events.first())
        assertEquals(
            FeatureIntent.RecordTransaction(TransactionKind.EXPENSE, note = "Pay electricity bill", categoryHint = "bills"),
            captured,
        )

        captured = null
        viewModel.setDone(chore, true)
        assertEquals(TaskListEvent.Completed(chore, nextId = null, budgetRoute = null), viewModel.events.first())
        assertNull(captured)
    }
}
