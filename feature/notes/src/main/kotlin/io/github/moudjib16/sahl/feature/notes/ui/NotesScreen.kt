package io.github.moudjib16.sahl.feature.notes.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarMarker
import io.github.moudjib16.sahl.feature.notes.R
import io.github.moudjib16.sahl.feature.notes.data.Note
import kotlinx.coroutines.launch
import java.time.Instant

@Composable
internal fun NotesScreen(onOpenNote: (Long) -> Unit, viewModel: NotesListViewModel = hiltViewModel()) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.notes_deleted)
    val undoLabel = stringResource(R.string.notes_undo)
    val share = rememberShareNote()

    LaunchedEffect(viewModel) {
        viewModel.deleted.collect { note ->
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(deletedMessage, undoLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    viewModel.undoDelete(note)
                }
            }
        }
    }

    NotesContent(
        notes = notes,
        query = viewModel.query,
        snackbarHostState = snackbarHostState,
        onQueryChange = viewModel::updateQuery,
        onOpenNote = { onOpenNote(it.id) },
        onNewNote = { onOpenNote(0) },
        onTogglePinned = viewModel::togglePinned,
        onShare = { share(it.title, it.body) },
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotesContent(
    notes: List<Note>?,
    query: String,
    snackbarHostState: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onOpenNote: (Note) -> Unit,
    onNewNote: () -> Unit,
    onTogglePinned: (Note) -> Unit,
    onShare: (Note) -> Unit,
    onDelete: (Note) -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { BackToHomeButton() },
                title = { if (searching) SearchField(query, onQueryChange) else Text(stringResource(R.string.notes_title)) },
                actions = {
                    if (searching) {
                        IconButton(onClick = { searching = false; onQueryChange("") }) {
                            Icon(SahlIcons.Close, contentDescription = stringResource(R.string.notes_close_search))
                        }
                    } else {
                        IconButton(onClick = { searching = true }) {
                            Icon(SahlIcons.Search, contentDescription = stringResource(R.string.notes_search))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewNote) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.notes_new))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (notes == null) return@Scaffold
        if (notes.isEmpty()) {
            val searchingWithText = query.isNotBlank()
            EmptyState(
                title = stringResource(if (searchingWithText) R.string.notes_no_match_title else R.string.notes_empty_title),
                message = stringResource(if (searchingWithText) R.string.notes_no_match_message else R.string.notes_empty_message),
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        val (pinned, others) = notes.partition { it.pinned }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            // Section titles only help once there is something to tell apart.
            val sections = pinned.isNotEmpty() && others.isNotEmpty()
            if (sections) item(key = "pinned") { SectionTitle(stringResource(R.string.notes_pinned), Modifier.animateItem()) }
            noteRows(pinned, onOpenNote, onTogglePinned, onShare, onDelete)
            if (sections) item(key = "others") { SectionTitle(stringResource(R.string.notes_others), Modifier.animateItem()) }
            noteRows(others, onOpenNote, onTogglePinned, onShare, onDelete)
        }
    }
}

private fun LazyListScope.noteRows(
    notes: List<Note>,
    onOpen: (Note) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onShare: (Note) -> Unit,
    onDelete: (Note) -> Unit,
) {
    items(notes, key = { it.id }) { note ->
        NoteRow(
            note = note,
            onClick = { onOpen(note) },
            onTogglePinned = { onTogglePinned(note) },
            onShare = { onShare(note) },
            onDelete = { onDelete(note) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun NoteRow(
    note: Note,
    onClick: () -> Unit,
    onTogglePinned: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heading = note.heading()
    val preview = note.preview()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.pinned) StarMarker(MaterialTheme.colorScheme.primary, Modifier.padding(end = 8.dp))
                Text(heading, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (preview.isNotEmpty()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = note.editedText(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        RowMenu(heading, note.pinned, onTogglePinned, onShare, onDelete)
    }
}

@Composable
private fun RowMenu(heading: String, pinned: Boolean, onTogglePinned: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.notes_more_options, heading))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (pinned) R.string.notes_unpin else R.string.notes_pin)) },
                leadingIcon = { Icon(SahlIcons.Star, contentDescription = null) },
                onClick = { onTogglePinned(); expanded = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.notes_share)) },
                leadingIcon = { Icon(SahlIcons.Share, contentDescription = null) },
                onClick = { onShare(); expanded = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.notes_delete)) },
                leadingIcon = { Icon(SahlIcons.Delete, contentDescription = null) },
                onClick = { onDelete(); expanded = false },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.notes_search_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )
}

@Preview
@Composable
private fun NotesContentPreview() {
    val now = Instant.parse("2026-12-09T10:00:00Z")
    SahlTheme {
        NotesContent(
            notes = listOf(
                Note(id = 1, title = "Couscous", body = "Semolina, chickpeas, carrots, turnips.", pinned = true, createdAt = now, updatedAt = now),
                Note(id = 2, title = "", body = "Call the bank\nAsk about the card fees", createdAt = now, updatedAt = now),
                Note(id = 3, title = "Books", body = "The Prophet, Season of Migration to the North", createdAt = now, updatedAt = now),
            ),
            query = "",
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {},
            onOpenNote = {},
            onNewNote = {},
            onTogglePinned = {},
            onShare = {},
            onDelete = {},
        )
    }
}
