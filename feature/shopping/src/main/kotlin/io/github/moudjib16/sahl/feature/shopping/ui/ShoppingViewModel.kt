package io.github.moudjib16.sahl.feature.shopping.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingItem
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingList
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShoppingUiState(
    val lists: List<ShoppingList> = emptyList(),
    /** Null only until the lists have loaded; there is always at least one. */
    val list: ShoppingList? = null,
    val toBuy: List<ShoppingItem> = emptyList(),
    val inCart: List<ShoppingItem> = emptyList(),
) {
    val isLoading get() = list == null
}

sealed interface ShoppingEvent {
    data class Checked(val item: ShoppingItem, val budgetRoute: Any) : ShoppingEvent
    data class Deleted(val item: ShoppingItem) : ShoppingEvent
    data class Cleared(val items: List<ShoppingItem>) : ShoppingEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ShoppingViewModel @Inject constructor(
    private val repository: ShoppingRepository,
    private val links: FeatureLinks,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // A selected list that has since been deleted falls back to the first one.
    private val currentList: Flow<ShoppingList> =
        combine(savedStateHandle.getStateFlow<Long?>(KEY_LIST, null), repository.lists) { id, lists ->
            lists.firstOrNull { it.id == id } ?: lists.firstOrNull()
        }.filterNotNull().distinctUntilChanged()

    val uiState: StateFlow<ShoppingUiState> = combine(
        repository.lists,
        currentList.flatMapLatest { list -> repository.items(list.id).map { list to it } },
    ) { lists, (list, items) ->
        val (inCart, toBuy) = items.partition { it.isChecked }
        ShoppingUiState(lists, list, toBuy, inCart)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingUiState())

    // Compose state rather than a flow: the fields read it back synchronously, so the cursor never jumps.
    var newName by mutableStateOf(savedStateHandle[KEY_NAME] ?: "")
        private set
    var newQuantity by mutableStateOf(savedStateHandle[KEY_QUANTITY] ?: "")
        private set

    private val _events = Channel<ShoppingEvent>(Channel.BUFFERED)
    val events: Flow<ShoppingEvent> = _events.receiveAsFlow()

    fun updateNewName(value: String) {
        newName = value
        savedStateHandle[KEY_NAME] = value
    }

    fun updateNewQuantity(value: String) {
        newQuantity = value
        savedStateHandle[KEY_QUANTITY] = value
    }

    /** Adds the typed item to the shown list and empties the fields for the next one. */
    fun addItem() {
        val list = uiState.value.list ?: return
        if (newName.isBlank()) return
        val name = newName
        val quantity = newQuantity
        updateNewName("")
        updateNewQuantity("")
        viewModelScope.launch { repository.addItem(list.id, name, quantity) }
    }

    fun toggle(item: ShoppingItem) {
        viewModelScope.launch {
            val checked = !item.isChecked
            repository.setChecked(item, checked)
            if (checked) {
                val note = if (item.quantity != null) "${item.name} (${item.quantity})" else item.name
                val route = links.routeFor(
                    FeatureIntent.RecordTransaction(
                        kind = TransactionKind.EXPENSE,
                        note = note,
                        categoryHint = "shopping",
                    ),
                )
                if (route != null) _events.send(ShoppingEvent.Checked(item, route))
            }
        }
    }

    fun updateItem(item: ShoppingItem, name: String, quantity: String) {
        viewModelScope.launch { repository.updateItem(item, name, quantity) }
    }

    fun delete(item: ShoppingItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
            _events.send(ShoppingEvent.Deleted(item))
        }
    }

    fun clearChecked() {
        val list = uiState.value.list ?: return
        viewModelScope.launch {
            val cleared = repository.clearChecked(list.id)
            if (cleared.isNotEmpty()) _events.send(ShoppingEvent.Cleared(cleared))
        }
    }

    fun undo(event: ShoppingEvent) {
        viewModelScope.launch {
            when (event) {
                is ShoppingEvent.Checked -> Unit
                is ShoppingEvent.Deleted -> repository.restore(listOf(event.item))
                is ShoppingEvent.Cleared -> repository.restore(event.items)
            }
        }
    }

    fun selectList(list: ShoppingList) {
        savedStateHandle[KEY_LIST] = list.id
    }

    fun addList(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { savedStateHandle[KEY_LIST] = repository.addList(name) }
    }

    fun renameList(list: ShoppingList, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.renameList(list, name) }
    }

    fun deleteList(list: ShoppingList) {
        // There is always a list to add to, so the last one stays.
        if (uiState.value.lists.size <= 1) return
        viewModelScope.launch { repository.deleteList(list) }
    }

    private companion object {
        const val KEY_LIST = "listId"
        const val KEY_NAME = "newName"
        const val KEY_QUANTITY = "newQuantity"
    }
}
