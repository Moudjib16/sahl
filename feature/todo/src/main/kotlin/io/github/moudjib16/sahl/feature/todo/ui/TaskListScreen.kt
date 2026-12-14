package io.github.moudjib16.sahl.feature.todo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarCheckbox
import io.github.moudjib16.sahl.core.ui.SwipeDismissThresholdHaptics
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.Priority
import io.github.moudjib16.sahl.feature.todo.data.Repeat
import io.github.moudjib16.sahl.feature.todo.data.SubtaskProgress
import io.github.moudjib16.sahl.feature.todo.data.Task
import io.github.moudjib16.sahl.feature.todo.data.TaskFilter
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import java.time.Instant
import kotlinx.coroutines.launch

@Composable
internal fun TaskListScreen(
    onAddTask: (listId: Long?) -> Unit,
    onOpenTask: (taskId: Long) -> Unit,
    onManageLists: () -> Unit,
    onNavigate: (Any) -> Unit,
    viewModel: TaskListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val completedMessage = stringResource(R.string.todo_task_completed)
    val deletedMessage = stringResource(R.string.todo_task_deleted)
    val undoLabel = stringResource(R.string.todo_undo)
    val logExpenseLabel = stringResource(R.string.todo_log_expense)
    val resources = LocalResources.current

    var pendingBillCompletion by remember { mutableStateOf<TaskListEvent.Completed?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is TaskListEvent.Completed -> completedMessage
                is TaskListEvent.Deleted -> deletedMessage
                is TaskListEvent.MovedToToday -> resources.getQuantityString(R.plurals.todo_moved_to_today, event.tasks.size, event.tasks.size)
            }
            val billEvent = (event as? TaskListEvent.Completed)?.takeIf { it.budgetRoute != null }
            val actionLabel = if (billEvent != null) logExpenseLabel else undoLabel
            // A newer event replaces the snackbar still showing, like most list apps do.
            snackbarHostState.currentSnackbarData?.dismiss()
            pendingBillCompletion = billEvent
            launch {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    withDismissAction = true,
                    duration = SnackbarDuration.Short,
                )
                if (pendingBillCompletion == billEvent) pendingBillCompletion = null
                if (result == SnackbarResult.ActionPerformed) {
                    if (billEvent?.budgetRoute != null) onNavigate(billEvent.budgetRoute) else viewModel.undo(event)
                }
            }
        }
    }

    TaskListContent(
        uiState = uiState,
        query = viewModel.query,
        snackbarHostState = snackbarHostState,
        billCompletion = pendingBillCompletion,
        onUndoBillCompletion = { event ->
            pendingBillCompletion = null
            snackbarHostState.currentSnackbarData?.dismiss()
            viewModel.undo(event)
        },
        onFilterSelect = viewModel::selectFilter,
        onListSelect = viewModel::selectList,
        onQueryChange = viewModel::updateQuery,
        onDoneChange = viewModel::setDone,
        onDelete = viewModel::delete,
        onMoveOverdueToToday = viewModel::moveOverdueToToday,
        onAddTask = { onAddTask(uiState.selectedListId) },
        onTaskClick = { onOpenTask(it.id) },
        onManageLists = onManageLists,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskListContent(
    uiState: TaskListUiState,
    query: String,
    snackbarHostState: SnackbarHostState,
    billCompletion: TaskListEvent.Completed? = null,
    onUndoBillCompletion: (TaskListEvent.Completed) -> Unit = {},
    onFilterSelect: (TaskFilter) -> Unit,
    onListSelect: (Long?) -> Unit,
    onQueryChange: (String) -> Unit,
    onDoneChange: (Task, Boolean) -> Unit,
    onDelete: (Task) -> Unit,
    onMoveOverdueToToday: () -> Unit,
    onAddTask: () -> Unit,
    onTaskClick: (Task) -> Unit,
    onManageLists: () -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { BackToHomeButton() },
                title = {
                    if (searching) {
                        SearchField(query, onQueryChange)
                    } else {
                        ListPicker(uiState.lists, uiState.selectedListId, onListSelect, onManageLists)
                    }
                },
                actions = {
                    if (searching) {
                        IconButton(onClick = { searching = false; onQueryChange("") }) {
                            Icon(SahlIcons.Close, contentDescription = stringResource(R.string.todo_close_search))
                        }
                    } else {
                        IconButton(onClick = { searching = true }) {
                            Icon(SahlIcons.Search, contentDescription = stringResource(R.string.todo_search))
                        }
                    }
                },
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                if (billCompletion != null) {
                    // Completing a bill task keeps Undo available beside the Budget shortcut.
                    Snackbar(
                        modifier = Modifier.padding(12.dp),
                        action = {
                            Row {
                                TextButton(
                                    onClick = { onUndoBillCompletion(billCompletion) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = SnackbarDefaults.actionColor),
                                ) {
                                    Text(stringResource(R.string.todo_undo))
                                }
                                TextButton(
                                    onClick = { data.performAction() },
                                    colors = ButtonDefaults.textButtonColors(contentColor = SnackbarDefaults.actionColor),
                                ) {
                                    Text(data.visuals.actionLabel.orEmpty())
                                }
                            }
                        },
                        dismissAction = {
                            IconButton(onClick = { data.dismiss() }) {
                                Icon(SahlIcons.Close, contentDescription = null)
                            }
                        },
                    ) {
                        Text(data.visuals.message)
                    }
                } else {
                    Snackbar(data)
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTask) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.todo_add_task))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            FilterRow(uiState.filter, onFilterSelect)
            when {
                uiState.isLoading -> Unit
                uiState.tasks.isEmpty() -> TaskListEmptyState(uiState.filter, query)
                else -> TaskColumn(uiState, onDoneChange, onDelete, onMoveOverdueToToday, onTaskClick)
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.todo_search_hint)) },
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

@Composable
private fun ListPicker(
    lists: List<TaskList>,
    selectedListId: Long?,
    onListSelect: (Long?) -> Unit,
    onManageLists: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = lists.firstOrNull { it.id == selectedListId }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(
                text = selected?.name ?: stringResource(R.string.todo_all_lists),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                SahlIcons.ExpandMore,
                contentDescription = stringResource(R.string.todo_choose_list),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.todo_all_lists)) },
                onClick = { onListSelect(null); expanded = false },
            )
            lists.forEach { list ->
                DropdownMenuItem(
                    text = { Text(list.name) },
                    leadingIcon = { ListMarker(Color(list.color)) },
                    onClick = { onListSelect(list.id); expanded = false },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.todo_manage_lists)) },
                leadingIcon = { Icon(SahlIcons.Edit, contentDescription = null) },
                onClick = { onManageLists(); expanded = false },
            )
        }
    }
}

@Composable
private fun FilterRow(selected: TaskFilter, onFilterSelect: (TaskFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TaskFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onFilterSelect(filter) },
                label = { Text(stringResource(filter.label)) },
            )
        }
    }
}

@Composable
private fun TaskListEmptyState(filter: TaskFilter, query: String) {
    if (query.isNotBlank()) {
        EmptyState(
            title = stringResource(R.string.todo_empty_search_title),
            message = stringResource(R.string.todo_empty_search_message, query.trim()),
        )
        return
    }
    val (title, message) = when (filter) {
        TaskFilter.TODAY -> R.string.todo_empty_today_title to R.string.todo_empty_today_message
        TaskFilter.UPCOMING -> R.string.todo_empty_upcoming_title to R.string.todo_empty_upcoming_message
        TaskFilter.OVERDUE -> R.string.todo_empty_overdue_title to R.string.todo_empty_overdue_message
        TaskFilter.COMPLETED -> R.string.todo_empty_completed_title to R.string.todo_empty_completed_message
        TaskFilter.ALL -> R.string.todo_empty_all_title to R.string.todo_empty_all_message
    }
    EmptyState(title = stringResource(title), message = stringResource(message))
}

@Composable
private fun TaskColumn(
    uiState: TaskListUiState,
    onDoneChange: (Task, Boolean) -> Unit,
    onDelete: (Task) -> Unit,
    onMoveOverdueToToday: () -> Unit,
    onTaskClick: (Task) -> Unit,
) {
    val listColors = remember(uiState.lists) { uiState.lists.associate { it.id to Color(it.color) } }
    val showListMarker = uiState.selectedListId == null && uiState.lists.size > 1
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        if (uiState.filter == TaskFilter.OVERDUE) {
            item(key = "move-to-today") {
                Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = onMoveOverdueToToday) {
                        Icon(SahlIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.todo_move_to_today), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        items(uiState.tasks, key = { it.id }) { task ->
            SwipeableTaskRow(
                task = task,
                progress = uiState.subtaskProgress[task.id],
                listColor = listColors[task.listId].takeIf { showListMarker },
                onDoneChange = { onDoneChange(task, it) },
                onDelete = { onDelete(task) },
                onClick = { onTaskClick(task) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRow(
    task: Task,
    progress: SubtaskProgress?,
    listColor: Color?,
    onDoneChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSwipeToDismissBoxState()
    SwipeDismissThresholdHaptics(state)
    val scope = rememberCoroutineScope()
    val completeLabel = stringResource(R.string.todo_complete)
    val deleteLabel = stringResource(R.string.todo_delete)
    SwipeToDismissBox(
        state = state,
        modifier = modifier.semantics {
            // Swipes are invisible to TalkBack, so the same actions are offered as custom actions.
            customActions = listOfNotNull(
                CustomAccessibilityAction(completeLabel) { onDoneChange(true); true }.takeUnless { task.isDone },
                CustomAccessibilityAction(deleteLabel) { onDelete(); true },
            )
        },
        enableDismissFromStartToEnd = !task.isDone,
        backgroundContent = { SwipeBackground(state.dismissDirection) },
        onDismiss = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    // onDismiss refires on recomposition while the row is still off-screen; once the
                    // task reads done, leave the running return animation alone instead of restarting it.
                    if (!task.isDone) {
                        onDoneChange(true)
                        // Under "All" the completed task stays in the list, so the row has to slide back.
                        scope.launch { state.reset() }
                    }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    // The swipe state is saved under the task's key; undo brings the same key back, and a
                    // saved "dismissed" state would delete the task again at once.
                    scope.launch { state.snapTo(SwipeToDismissBoxValue.Settled) }
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
    ) {
        TaskRow(task, progress, listColor, onDoneChange, onClick)
    }
}

@Composable
private fun SwipeBackground(direction: SwipeToDismissBoxValue) {
    val colors = MaterialTheme.colorScheme
    val (container, content, icon, alignment) = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> SwipeStyle(colors.primaryContainer, colors.onPrimaryContainer, SahlIcons.Check, Alignment.CenterStart)
        SwipeToDismissBoxValue.EndToStart -> SwipeStyle(colors.errorContainer, colors.onErrorContainer, SahlIcons.Delete, Alignment.CenterEnd)
        SwipeToDismissBoxValue.Settled -> return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(container)
            .padding(horizontal = 24.dp),
        contentAlignment = alignment,
    ) {
        Icon(icon, contentDescription = null, tint = content)
    }
}

private data class SwipeStyle(
    val container: Color,
    val content: Color,
    val icon: ImageVector,
    val alignment: Alignment,
)

@Composable
private fun TaskRow(task: Task, progress: SubtaskProgress?, listColor: Color?, onDoneChange: (Boolean) -> Unit, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { StarCheckbox(checked = task.isDone, onCheckedChange = onDoneChange) },
        headlineContent = {
            Text(
                text = task.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                color = if (task.isDone) colors.onSurfaceVariant else colors.onSurface,
            )
        },
        supportingContent = if (task.dueAt != null || progress != null) {
            {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (listColor != null) ListMarker(listColor)
                    task.dueAt?.let { dueAt ->
                        val overdue = !task.isDone && dueAt.isBefore(Instant.now())
                        Text(
                            text = dueLabel(dueAt),
                            color = if (overdue) colors.error else colors.onSurfaceVariant,
                        )
                    }
                    if (task.reminderAt != null) RowIcon(SahlIcons.Notifications, stringResource(R.string.todo_has_reminder))
                    if (task.repeat != Repeat.NONE) RowIcon(SahlIcons.Repeat, stringResource(R.string.todo_repeats))
                    if (progress != null) SubtaskCount(progress)
                }
            }
        } else {
            null
        },
        trailingContent = priorityLabel(task.priority)?.let { label ->
            {
                Icon(
                    SahlIcons.Flag,
                    contentDescription = stringResource(label),
                    tint = if (task.priority == Priority.HIGH) colors.error else colors.tertiary,
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = colors.surface),
    )
}

@Composable
private fun RowIcon(icon: ImageVector, description: String) {
    Icon(icon, contentDescription = description, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SubtaskCount(progress: SubtaskProgress) {
    val description = stringResource(R.string.todo_subtask_progress_description, progress.done, progress.total)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Icon(SahlIcons.Checklist, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = stringResource(R.string.todo_subtask_progress, progress.done, progress.total),
            color = if (progress.done == progress.total) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@StringRes
private fun priorityLabel(priority: Priority): Int? = when (priority) {
    Priority.NONE -> null
    Priority.LOW -> R.string.todo_priority_low
    Priority.MEDIUM -> R.string.todo_priority_medium
    Priority.HIGH -> R.string.todo_priority_high
}

@get:StringRes
private val TaskFilter.label: Int
    get() = when (this) {
        TaskFilter.TODAY -> R.string.todo_filter_today
        TaskFilter.UPCOMING -> R.string.todo_filter_upcoming
        TaskFilter.OVERDUE -> R.string.todo_filter_overdue
        TaskFilter.COMPLETED -> R.string.todo_filter_completed
        TaskFilter.ALL -> R.string.todo_filter_all
    }

@Preview
@Composable
private fun TaskListContentPreview() {
    val now = Instant.now()
    val lists = listOf(
        TaskList(id = 1, name = "Personal", color = 0xFF12807A.toInt(), icon = "list", position = 0),
        TaskList(id = 2, name = "Work", color = 0xFFE0A526.toInt(), icon = "list", position = 1),
    )
    val tasks = listOf(
        Task(id = 1, listId = 1, title = "Pay the electricity bill", dueAt = now.minusSeconds(3_600), priority = Priority.HIGH, createdAt = now),
        Task(id = 2, listId = 2, title = "Send the weekly report", dueAt = now.plusSeconds(7_200), reminderAt = now, repeat = Repeat.WEEKLY, createdAt = now),
        Task(id = 3, listId = 1, title = "Buy bread", isDone = true, createdAt = now),
    )
    SahlTheme {
        TaskListContent(
            uiState = TaskListUiState(
                filter = TaskFilter.ALL,
                lists = lists,
                tasks = tasks,
                subtaskProgress = mapOf(2L to SubtaskProgress(2, done = 1, total = 3)),
                isLoading = false,
            ),
            query = "",
            snackbarHostState = remember { SnackbarHostState() },
            onFilterSelect = {},
            onListSelect = {},
            onQueryChange = {},
            onDoneChange = { _, _ -> },
            onDelete = {},
            onMoveOverdueToToday = {},
            onAddTask = {},
            onTaskClick = {},
            onManageLists = {},
        )
    }
}
