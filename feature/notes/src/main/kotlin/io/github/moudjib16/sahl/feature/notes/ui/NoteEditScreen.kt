package io.github.moudjib16.sahl.feature.notes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.feature.notes.R

@Composable
internal fun NoteEditScreen(onBack: () -> Unit, viewModel: NoteEditViewModel = hiltViewModel()) {
    // Back, home and switching apps all stop the screen; the text is saved before anything else can happen.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }
    BackHandler(onBack = viewModel::close)
    LaunchedEffect(viewModel.isFinished) { if (viewModel.isFinished) onBack() }
    val share = rememberShareNote()

    NoteEditContent(
        title = viewModel.title,
        body = viewModel.body,
        pinned = viewModel.pinned,
        isNew = viewModel.noteId == 0L,
        isLoaded = viewModel.isLoaded,
        onTitleChange = viewModel::updateTitle,
        onBodyChange = viewModel::updateBody,
        onBack = viewModel::close,
        onTogglePinned = viewModel::togglePinned,
        onShare = { share(viewModel.title, viewModel.body) },
        onDelete = viewModel::deleteNote,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteEditContent(
    title: String,
    body: String,
    pinned: Boolean,
    isNew: Boolean,
    isLoaded: Boolean,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onBack: () -> Unit,
    onTogglePinned: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val hasText = title.isNotBlank() || body.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.notes_back))
                    }
                },
                title = {},
                actions = {
                    // Pinning, sharing and deleting need a saved note, which exists once something is typed.
                    if (!isNew) {
                        IconToggleButton(checked = pinned, onCheckedChange = { onTogglePinned() }) {
                            Icon(
                                imageVector = SahlIcons.Star,
                                contentDescription = stringResource(if (pinned) R.string.notes_unpin else R.string.notes_pin),
                                tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onShare, enabled = hasText) {
                        Icon(SahlIcons.Share, contentDescription = stringResource(R.string.notes_share))
                    }
                    if (!isNew) {
                        IconButton(onClick = { confirmingDelete = true }) {
                            Icon(SahlIcons.Delete, contentDescription = stringResource(R.string.notes_delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (!isLoaded) return@Scaffold
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { if (isNew) focusRequester.requestFocus() }
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize(),
        ) {
            PlainField(
                value = title,
                onValueChange = onTitleChange,
                placeholder = stringResource(R.string.notes_title_hint),
                style = MaterialTheme.typography.headlineSmall,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            PlainField(
                value = body,
                onValueChange = onBodyChange,
                placeholder = stringResource(R.string.notes_body_hint),
                style = MaterialTheme.typography.bodyLarge,
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }

    if (confirmingDelete) {
        ConfirmDialog(
            title = stringResource(R.string.notes_delete_title),
            text = stringResource(R.string.notes_delete_message),
            confirmLabel = stringResource(R.string.notes_delete),
            onConfirm = { confirmingDelete = false; onDelete() },
            onDismiss = { confirmingDelete = false },
        )
    }
}

/** A text field without a box or underline, so the note reads like a page. */
@Composable
private fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    style: TextStyle,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = style) },
        textStyle = style,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier,
    )
}

@Preview
@Composable
private fun NoteEditContentPreview() {
    SahlTheme {
        NoteEditContent(
            title = "Couscous",
            body = "Semolina, chickpeas, carrots, turnips.\nSteam the semolina three times.",
            pinned = true,
            isNew = false,
            isLoaded = true,
            onTitleChange = {},
            onBodyChange = {},
            onBack = {},
            onTogglePinned = {},
            onShare = {},
            onDelete = {},
        )
    }
}
