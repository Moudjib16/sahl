package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.ListColors
import io.github.moudjib16.sahl.feature.todo.data.TaskList

@Composable
internal fun ManageListsScreen(onBack: () -> Unit, viewModel: ManageListsViewModel = hiltViewModel()) {
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    ManageListsContent(
        lists = lists,
        onBack = onBack,
        onAdd = viewModel::add,
        onUpdate = viewModel::update,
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
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            items(lists, key = { it.id }) { list ->
                ListItem(
                    modifier = Modifier
                        .animateItem()
                        .clickable { editingId = list.id },
                    leadingContent = { ListMarker(Color(list.color), Modifier.size(14.dp)) },
                    headlineContent = { Text(list.name) },
                    trailingContent = if (lists.size > 1) {
                        {
                            IconButton(onClick = { deletingId = list.id }) {
                                Icon(SahlIcons.Delete, contentDescription = stringResource(R.string.todo_delete_list, list.name))
                            }
                        }
                    } else {
                        null
                    },
                )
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
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: ListColors.first()) }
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListColors.forEachIndexed { index, swatch ->
                        ColorSwatch(
                            color = Color(swatch),
                            name = stringResource(ListColorNames[index]),
                            selected = swatch == color,
                            onClick = { color = swatch },
                        )
                    }
                }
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

/** A diamond tile; the selected one gets an outline in the text color. */
@Composable
private fun ColorSwatch(color: Color, name: String, selected: Boolean, onClick: () -> Unit) {
    val shape = CutCornerShape(50)
    val ring = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .then(if (selected) Modifier.border(2.dp, ring, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(if (selected) 24.dp else 30.dp)
                    .background(color, shape),
            )
        }
    }
}

private val ListColorNames = listOf(
    R.string.todo_color_teal,
    R.string.todo_color_saffron,
    R.string.todo_color_brick,
    R.string.todo_color_indigo,
    R.string.todo_color_olive,
    R.string.todo_color_plum,
    R.string.todo_color_sky,
    R.string.todo_color_slate,
)

@Preview
@Composable
private fun ManageListsContentPreview() {
    SahlTheme {
        ManageListsContent(
            lists = listOf(
                TaskList(id = 1, name = "Personal", color = ListColors[0], icon = "list", position = 0),
                TaskList(id = 2, name = "Work", color = ListColors[1], icon = "list", position = 1),
                TaskList(id = 3, name = "Groceries", color = ListColors[4], icon = "list", position = 2),
            ),
            onBack = {},
            onAdd = { _, _ -> },
            onUpdate = {},
            onDelete = {},
        )
    }
}
