package io.github.moudjib16.sahl.feature.notes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.notes.NoteEditRoute
import io.github.moudjib16.sahl.feature.notes.data.NotesRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** How long typing has to pause before the note is saved. */
internal const val SaveDelayMillis = 500L

/**
 * Saves as the user types, so there is no Save button. Only the note's id goes into
 * [SavedStateHandle]: the text could be too large for the saved-state bundle, and it is already in
 * the database by the time Android may kill the process, because the screen saves when it stops.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class NoteEditViewModel @Inject constructor(
    private val repository: NotesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** 0 until the note exists, so a new note is created once and then updated. */
    var noteId by mutableLongStateOf(savedStateHandle[KEY_ID] ?: savedStateHandle.toRoute<NoteEditRoute>().noteId)
        private set

    // Compose state rather than a flow: the text fields read it back synchronously, which keeps
    // the cursor from jumping while typing.
    var title by mutableStateOf("")
        private set
    var body by mutableStateOf("")
        private set
    var pinned by mutableStateOf(false)
        private set

    /** False until an existing note has loaded, so nothing is saved over it with empty text. */
    var isLoaded by mutableStateOf(noteId == 0L)
        private set

    /** Set once the screen should close. */
    var isFinished by mutableStateOf(false)
        private set

    private val saveLock = Mutex()

    /** Set after deleting, so a save still on its way cannot bring the note back. */
    private var discarded = false

    init {
        viewModelScope.launch {
            if (noteId != 0L) {
                val stored = repository.get(noteId)
                if (stored == null) {
                    isFinished = true
                    return@launch
                }
                title = stored.title
                body = stored.body
                pinned = stored.pinned
                isLoaded = true
            }
            snapshotFlow { title to body }.drop(1).debounce(SaveDelayMillis).collect { save() }
        }
    }

    fun updateTitle(value: String) {
        title = value
    }

    fun updateBody(value: String) {
        body = value
    }

    /** Called when the screen stops (back, home, another app), without waiting for the typing pause. */
    fun saveNow() {
        // viewModelScope runs on Main.immediate, so this starts at once and reaches NonCancellable
        // before the screen's ViewModel can be cleared; the write then finishes even if it is.
        viewModelScope.launch { withContext(NonCancellable) { save() } }
    }

    /** Leaves the editor; a note left empty is deleted rather than kept as a blank row. */
    fun close() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                save()
                if (isLoaded && noteId != 0L && title.isBlank() && body.isBlank()) delete()
            }
            isFinished = true
        }
    }

    fun togglePinned() {
        val id = noteId.takeIf { it != 0L } ?: return
        pinned = !pinned
        viewModelScope.launch { repository.setPinned(id, pinned) }
    }

    fun deleteNote() {
        viewModelScope.launch {
            withContext(NonCancellable) { delete() }
            isFinished = true
        }
    }

    private suspend fun save() = saveLock.withLock {
        if (!isLoaded || discarded) return@withLock
        val id = repository.save(noteId, title, body)
        if (id != noteId) {
            noteId = id
            savedStateHandle[KEY_ID] = id
        }
    }

    private suspend fun delete() = saveLock.withLock {
        discarded = true
        if (noteId != 0L) repository.delete(noteId)
    }

    private companion object {
        const val KEY_ID = "savedNoteId"
    }
}
