package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.todo.data.Subtask
import io.github.moudjib16.sahl.feature.todo.data.SubtaskProgress
import io.github.moudjib16.sahl.feature.todo.data.Task
import io.github.moudjib16.sahl.feature.todo.data.TaskFilter
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository
import io.github.moudjib16.sahl.feature.todo.data.isBillTask
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskListUiState(
    val filter: TaskFilter = TaskFilter.TODAY,
    val lists: List<TaskList> = emptyList(),
    val selectedListId: Long? = null,
    val tasks: List<Task> = emptyList(),
    val subtaskProgress: Map<Long, SubtaskProgress> = emptyMap(),
    val isLoading: Boolean = true,
)

sealed interface TaskListEvent {
    /** [nextId] is the occurrence created by completing a repeating task; [budgetRoute] is set for bill tasks when Budget is visible. */
    data class Completed(val task: Task, val nextId: Long?, val budgetRoute: Any? = null) : TaskListEvent
    data class Deleted(val task: Task, val subtasks: List<Subtask>) : TaskListEvent
    data class MovedToToday(val tasks: List<Task>) : TaskListEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val repository: TodoRepository,
    private val links: FeatureLinks,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val filter = savedStateHandle.getStateFlow(KEY_FILTER, TaskFilter.TODAY)
    // A selected list that has since been deleted falls back to all lists.
    private val listId = combine(savedStateHandle.getStateFlow<Long?>(KEY_LIST, null), repository.lists) { id, lists ->
        id?.takeIf { lists.any { it.id == id } }
    }.distinctUntilChanged()

    // Compose state rather than a flow: the search field reads it back synchronously,
    // which keeps the cursor from jumping while typing.
    var query by mutableStateOf(savedStateHandle[KEY_QUERY] ?: "")
        private set

    private val tasks: Flow<List<Task>> = combine(filter, listId, snapshotFlow { query }, ::Triple)
        .flatMapLatest { (filter, listId, query) -> repository.observeTasks(filter, listId, query) }

    val uiState: StateFlow<TaskListUiState> =
        combine(filter, listId, repository.lists, tasks, repository.subtaskProgress) { filter, listId, lists, tasks, progress ->
            TaskListUiState(filter, lists, listId, tasks, progress, isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    private val _events = Channel<TaskListEvent>(Channel.BUFFERED)
    val events: Flow<TaskListEvent> = _events.receiveAsFlow()

    fun selectFilter(filter: TaskFilter) {
        savedStateHandle[KEY_FILTER] = filter
    }

    fun selectList(listId: Long?) {
        savedStateHandle[KEY_LIST] = listId
    }

    fun updateQuery(query: String) {
        this.query = query
        savedStateHandle[KEY_QUERY] = query
    }

    fun setDone(task: Task, isDone: Boolean) {
        // The swipe box refires its dismiss callback on recomposition while the row is still
        // returning; completing an already-completed task must not write or emit again.
        if (task.isDone == isDone) return
        viewModelScope.launch {
            val nextId = repository.setDone(task, isDone)
            if (isDone) {
                val route = if (isBillTask(task.title)) {
                    links.routeFor(
                        FeatureIntent.RecordTransaction(
                            kind = TransactionKind.EXPENSE,
                            note = task.title,
                            categoryHint = "bills",
                        ),
                    )
                } else {
                    null
                }
                _events.send(TaskListEvent.Completed(task, nextId, budgetRoute = route))
            }
        }
    }

    fun delete(task: Task) {
        viewModelScope.launch {
            val subtasks = repository.deleteTask(task)
            _events.send(TaskListEvent.Deleted(task, subtasks))
        }
    }

    /** Moves the overdue tasks on screen, so a chosen list or search narrows what moves. */
    fun moveOverdueToToday() {
        val state = uiState.value
        if (state.filter != TaskFilter.OVERDUE || state.tasks.isEmpty()) return
        viewModelScope.launch {
            repository.moveToToday(state.tasks)
            _events.send(TaskListEvent.MovedToToday(state.tasks))
        }
    }

    fun undo(event: TaskListEvent) {
        viewModelScope.launch {
            when (event) {
                is TaskListEvent.Completed -> repository.undoDone(event.task, event.nextId)
                is TaskListEvent.Deleted -> repository.restoreTask(event.task, event.subtasks)
                is TaskListEvent.MovedToToday -> repository.restoreDueDates(event.tasks)
            }
        }
    }

    private companion object {
        const val KEY_FILTER = "filter"
        const val KEY_LIST = "listId"
        const val KEY_QUERY = "query"
    }
}
