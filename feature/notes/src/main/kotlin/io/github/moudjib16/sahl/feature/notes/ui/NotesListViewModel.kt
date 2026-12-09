package io.github.moudjib16.sahl.feature.notes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.notes.data.Note
import io.github.moudjib16.sahl.feature.notes.data.NotesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotesListViewModel @Inject constructor(
    private val repository: NotesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Compose state rather than a flow, so the search field never moves its cursor.
    var query by mutableStateOf(savedStateHandle[KEY_QUERY] ?: "")
        private set

    /** Null until the first read, so the empty state does not flash on open. */
    val notes: StateFlow<List<Note>?> = snapshotFlow { query }
        .flatMapLatest(repository::observe)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _deleted = Channel<Note>(Channel.BUFFERED)

    /** Each deleted note, as it was, for the undo snackbar. */
    val deleted: Flow<Note> = _deleted.receiveAsFlow()

    fun updateQuery(query: String) {
        this.query = query
        savedStateHandle[KEY_QUERY] = query
    }

    fun togglePinned(note: Note) {
        viewModelScope.launch { repository.setPinned(note.id, !note.pinned) }
    }

    fun delete(note: Note) {
        viewModelScope.launch {
            repository.delete(note)
            _deleted.send(note)
        }
    }

    fun undoDelete(note: Note) {
        viewModelScope.launch { repository.restore(note) }
    }

    private companion object {
        const val KEY_QUERY = "query"
    }
}
