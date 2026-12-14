package io.github.moudjib16.sahl.feature.notes.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.feature.notes.R
import io.github.moudjib16.sahl.feature.notes.data.Note
import io.github.moudjib16.sahl.feature.notes.data.NotesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

private const val CardNotes = 3

@HiltViewModel
class NotesDashboardViewModel @Inject constructor(repository: NotesRepository) : ViewModel() {
    val latest: StateFlow<List<Note>?> =
        repository.observeLatest(CardNotes).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun NotesDashboardCard(
    onOpen: () -> Unit,
    onOpenNote: (Long) -> Unit,
    viewModel: NotesDashboardViewModel = hiltViewModel(),
) {
    val latest by viewModel.latest.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.notes_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        val notes = latest ?: return@SummaryCard
        if (notes.isEmpty()) {
            Text(stringResource(R.string.notes_empty_title), style = MaterialTheme.typography.headlineSmall)
        }
        notes.forEach { note ->
            Text(
                text = note.heading(),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onOpenNote(note.id) }
                    .padding(vertical = 6.dp),
            )
        }
        FilledTonalButton(onClick = { onOpenNote(0) }, modifier = Modifier.padding(top = 4.dp)) {
            Icon(SahlIcons.Add, contentDescription = null)
            Text(stringResource(R.string.notes_new), modifier = Modifier.padding(start = 8.dp))
        }
    }
}
