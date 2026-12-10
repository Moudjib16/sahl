package io.github.moudjib16.sahl.feature.todo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ManageListsViewModel @Inject constructor(
    private val repository: TodoRepository,
) : ViewModel() {

    val lists: StateFlow<List<TaskList>?> =
        repository.lists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun add(name: String, color: Int) {
        viewModelScope.launch { repository.addList(name, color) }
    }

    fun update(list: TaskList) {
        viewModelScope.launch { repository.updateList(list) }
    }

    fun reorder(ids: List<Long>) {
        viewModelScope.launch { repository.reorderLists(ids) }
    }

    fun delete(list: TaskList) {
        // New tasks always need a list, so the last one stays.
        if ((lists.value?.size ?: 0) <= 1) return
        viewModelScope.launch { repository.deleteList(list) }
    }
}
