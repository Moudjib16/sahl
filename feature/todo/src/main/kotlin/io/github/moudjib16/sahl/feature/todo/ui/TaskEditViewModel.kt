package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.todo.TaskEditRoute
import io.github.moudjib16.sahl.feature.todo.data.Task
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class TaskEditViewModel @Inject constructor(
    private val repository: TodoRepository,
    preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<TaskEditRoute>()
    val isNew = route.taskId == 0L
    private var original: Task? = null

    /** Null until the task (or the default list for a new one) has loaded. */
    var form by mutableStateOf(savedStateHandle.get<TaskForm>(KEY_FORM))
        private set

    /** Set once the screen should close: after saving, or when the task no longer exists. */
    var isFinished by mutableStateOf(false)
        private set

    val lists: StateFlow<List<TaskList>> =
        repository.lists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Where the reminder time picker starts; eager so it is read before the user gets to the picker. */
    val defaultReminderTime: StateFlow<LocalTime> =
        preferences.defaultReminderTime.stateIn(viewModelScope, SharingStarted.Eagerly, LocalTime.of(9, 0))

    init {
        viewModelScope.launch {
            original = if (isNew) null else repository.getTask(route.taskId)
            if (!isNew && original == null) {
                isFinished = true
                return@launch
            }
            // After process death the saved form wins over the stored task.
            if (form == null) {
                update(original?.let { it.toForm(clock.zone, repository.getSubtasks(it.id)) } ?: TaskForm(listId = route.listId ?: repository.lists.first().first().id))
            }
        }
    }

    fun update(form: TaskForm) {
        this.form = form
        savedStateHandle[KEY_FORM] = form
    }

    fun save() {
        val form = form?.takeIf { it.canSave } ?: return
        viewModelScope.launch {
            repository.saveTask(form.toTask(original, clock.zone, clock.instant()), form.subtasksToSave())
            isFinished = true
        }
    }

    private companion object {
        const val KEY_FORM = "form"
    }
}
