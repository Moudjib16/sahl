package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.todo.data.Task
import io.github.moudjib16.sahl.feature.todo.data.TaskFilter
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository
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
    val isLoading: Boolean = true,
)

sealed interface TaskListEvent {
    val task: Task

    data class Completed(override val task: Task) : TaskListEvent
    data class Deleted(override val task: Task) : TaskListEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val repository: TodoRepository,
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
        combine(filter, listId, repository.lists, tasks) { filter, listId, lists, tasks ->
            TaskListUiState(filter, lists, listId, tasks, isLoading = false)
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
        viewModelScope.launch {
            repository.setDone(task, isDone)
            if (isDone) _events.send(TaskListEvent.Completed(task))
        }
    }

    fun delete(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            _events.send(TaskListEvent.Deleted(task))
        }
    }

    fun undo(event: TaskListEvent) {
        viewModelScope.launch {
            when (event) {
                // The event holds the task as it was before completing, so saving it restores that state.
                is TaskListEvent.Completed -> repository.saveTask(event.task)
                is TaskListEvent.Deleted -> repository.restoreTask(event.task)
            }
        }
    }

    private companion object {
        const val KEY_FILTER = "filter"
        const val KEY_LIST = "listId"
        const val KEY_QUERY = "query"
    }
}
