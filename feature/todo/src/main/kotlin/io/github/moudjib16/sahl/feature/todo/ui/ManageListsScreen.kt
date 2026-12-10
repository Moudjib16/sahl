package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.SwatchPicker
import io.github.moudjib16.sahl.core.ui.moved
import io.github.moudjib16.sahl.core.ui.reorderSemantics
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
internal fun ManageListsScreen(onBack: () -> Unit, viewModel: ManageListsViewModel = hiltViewModel()) {
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    ManageListsContent(
        lists = lists,
        onBack = onBack,
        onAdd = viewModel::add,
        onUpdate = viewModel::update,
        onReorder = viewModel::reorder,
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManageListsContent(
    lists: List<TaskList>?,
    onBack: () -> Unit,
    onAdd: (name: String, color: Int) -> Unit,
    onUpdate: (TaskList) -> Unit,
    onReorder: (ids: List<Long>) -> Unit,
    onDelete: (TaskList) -> Unit,
) {
    // Ids, not lists, so the open dialog survives rotation; 0 means a new list.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.todo_back))
                    }
                },
                title = { Text(stringResource(R.string.todo_lists_title)) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingId = 0L }) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.todo_new_list))
            }
        },
    ) { padding ->
        if (lists == null) return@Scaffold
        // Moved locally while dragging and saved when the drag ends; a new order from the database starts over.
        var ordered by remember(lists) { mutableStateOf(lists) }
        val lazyListState = rememberLazyListState()
        val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
            ordered = ordered.moved(from.index, to.index)
        }
        val moveAndSave = { from: Int, to: Int ->
            ordered = ordered.moved(from, to)
            onReorder(ordered.map { it.id })
        }
        LazyColumn(state = lazyListState, modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            items(ordered, key = { it.id }) { list ->
                ReorderableItem(reorderState, key = list.id) { isDragging ->
                    ListItem(
                        modifier = Modifier.clickable { editingId = list.id },
                        leadingContent = { ListMarker(Color(list.color), Modifier.size(14.dp)) },
                        headlineContent = { Text(list.name) },
                        trailingContent = if (ordered.size > 1) {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { deletingId = list.id }) {
                                        Icon(SahlIcons.Delete, contentDescription = stringResource(R.string.todo_delete_list, list.name))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .draggableHandle(onDragStopped = { onReorder(ordered.map { it.id }) })
                                            .reorderSemantics(list.name, ordered.indexOf(list), ordered.size, moveAndSave)
                                            .size(48.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(SahlIcons.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        } else {
                            null
                        },
                        shadowElevation = if (isDragging) 6.dp else 0.dp,
                    )
                }
            }
        }

        val editing = lists.firstOrNull { it.id == editingId }
        if (editingId == 0L || editing != null) {
            ListDialog(
                initial = editing,
                onDismiss = { editingId = null },
                onSave = { name, color ->
                    if (editing == null) onAdd(name, color) else onUpdate(editing.copy(name = name, color = color))
                    editingId = null
                },
            )
        }

        lists.firstOrNull { it.id == deletingId }?.let { list ->
            ConfirmDialog(
                title = stringResource(R.string.todo_delete_list_title, list.name),
                text = stringResource(R.string.todo_delete_list_message),
                confirmLabel = stringResource(R.string.todo_delete),
                onConfirm = { onDelete(list); deletingId = null },
                onDismiss = { deletingId = null },
            )
        }
    }
}

@Composable
private fun ListDialog(initial: TaskList?, onDismiss: () -> Unit, onSave: (name: String, color: Int) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: SwatchColors.first()) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.todo_new_list else R.string.todo_edit_list)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.todo_list_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                SwatchPicker(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, color) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.todo_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.todo_cancel)) } },
    )
}

@Preview
@Composable
private fun ManageListsContentPreview() {
    SahlTheme {
        ManageListsContent(
            lists = listOf(
                TaskList(id = 1, name = "Personal", color = SwatchColors[0], icon = "list", position = 0),
                TaskList(id = 2, name = "Work", color = SwatchColors[1], icon = "list", position = 1),
                TaskList(id = 3, name = "Groceries", color = SwatchColors[4], icon = "list", position = 2),
            ),
            onBack = {},
            onAdd = { _, _ -> },
            onUpdate = {},
            onReorder = {},
            onDelete = {},
        )
    }
}
