package io.github.moudjib16.sahl.feature.todo.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.notifications.canPostNotifications
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.TimeDialog
import io.github.moudjib16.sahl.core.ui.timeText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.moved
import io.github.moudjib16.sahl.core.ui.reorderSemantics
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.Priority
import io.github.moudjib16.sahl.feature.todo.data.Repeat
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import sh.calvin.reorderable.ReorderableColumn

@Composable
internal fun TaskEditScreen(onBack: () -> Unit, viewModel: TaskEditViewModel = hiltViewModel()) {
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    val defaultReminderTime by viewModel.defaultReminderTime.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel.isFinished) {
        if (viewModel.isFinished) onBack()
    }
    TaskEditContent(
        form = viewModel.form,
        lists = lists,
        isNew = viewModel.isNew,
        defaultReminderTime = defaultReminderTime,
        onFormChange = viewModel::update,
        onSave = viewModel::save,
        onBack = onBack,
    )
}

private enum class Picker { DUE_DATE, DUE_TIME, REMINDER_DATE, REMINDER_TIME }

private val DefaultDueTime: LocalTime = LocalTime.of(9, 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskEditContent(
    form: TaskForm?,
    lists: List<TaskList>,
    isNew: Boolean,
    defaultReminderTime: LocalTime,
    onFormChange: (TaskForm) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.Close, contentDescription = stringResource(R.string.todo_close))
                    }
                },
                title = { Text(stringResource(if (isNew) R.string.todo_new_task else R.string.todo_edit_task)) },
                actions = {
                    TextButton(onClick = onSave, enabled = form?.canSave == true) {
                        Text(stringResource(R.string.todo_save))
                    }
                },
            )
        },
    ) { padding ->
        if (form == null) return@Scaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            TaskTextFields(form, isNew, onFormChange)
            SubtaskFields(form, onFormChange)
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            TaskFields(form, lists, defaultReminderTime, onFormChange)
        }
    }
}

@Composable
private fun TaskTextFields(form: TaskForm, isNew: Boolean, onFormChange: (TaskForm) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    if (isNew) LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    val colors = transparentFieldColors()
    TextField(
        value = form.title,
        onValueChange = { onFormChange(form.copy(title = it)) },
        placeholder = { Text(stringResource(R.string.todo_title_hint)) },
        textStyle = MaterialTheme.typography.headlineSmall,
        keyboardOptions = sentences,
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )
    TextField(
        value = form.notes,
        onValueChange = { onFormChange(form.copy(notes = it)) },
        placeholder = { Text(stringResource(R.string.todo_notes_hint)) },
        minLines = 2,
        keyboardOptions = sentences,
        colors = colors,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
)

@Composable
private fun SubtaskFields(form: TaskForm, onFormChange: (TaskForm) -> Unit) {
    // The row added last takes the focus once it is composed.
    var focusKey by remember { mutableStateOf<Long?>(null) }
    val addSubtask = {
        val added = form.withNewSubtask()
        focusKey = added.subtasks.last().key
        onFormChange(added)
    }
    val move = { from: Int, to: Int -> onFormChange(form.copy(subtasks = form.subtasks.moved(from, to))) }
    FieldRow(SahlIcons.Checklist, stringResource(R.string.todo_subtasks)) {
        ReorderableColumn(list = form.subtasks, onSettle = move) { index, draft, _ ->
            key(draft.key) {
                ReorderableItem {
                    SubtaskRow(
                        draft = draft,
                        requestFocus = draft.key == focusKey,
                        onFocused = { focusKey = null },
                        onChange = { changed -> onFormChange(form.copy(subtasks = form.subtasks.map { if (it.key == draft.key) changed else it })) },
                        onRemove = { onFormChange(form.copy(subtasks = form.subtasks - draft)) },
                        onNext = addSubtask.takeIf { index == form.subtasks.lastIndex },
                        handle = Modifier
                            .draggableHandle()
                            .reorderSemantics(draft.title.ifBlank { stringResource(R.string.todo_subtask_hint) }, index, form.subtasks.size, move),
                    )
                }
            }
        }
        AssistChip(onClick = addSubtask, label = { Text(stringResource(R.string.todo_add_subtask)) }, leadingIcon = { Icon(SahlIcons.Add, null) })
    }
}

@Composable
private fun SubtaskRow(
    draft: SubtaskDraft,
    requestFocus: Boolean,
    onFocused: () -> Unit,
    onChange: (SubtaskDraft) -> Unit,
    onRemove: () -> Unit,
    onNext: (() -> Unit)?,
    handle: Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    if (requestFocus) {
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            onFocused()
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = draft.isDone, onCheckedChange = { onChange(draft.copy(isDone = it)) })
        TextField(
            value = draft.title,
            onValueChange = { onChange(draft.copy(title = it)) },
            placeholder = { Text(stringResource(R.string.todo_subtask_hint)) },
            singleLine = true,
            textStyle = if (draft.isDone) {
                MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                MaterialTheme.typography.bodyLarge
            },
            // On the last row, Next starts another subtask, which makes typing a checklist quick.
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = if (onNext != null) KeyboardActions(onNext = { onNext() }) else KeyboardActions.Default,
            colors = transparentFieldColors(),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
        )
        IconButton(onClick = onRemove) {
            Icon(SahlIcons.Close, contentDescription = stringResource(R.string.todo_remove_subtask))
        }
        Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(SahlIcons.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskFields(form: TaskForm, lists: List<TaskList>, defaultReminderTime: LocalTime, onFormChange: (TaskForm) -> Unit) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    // The reminder is picked in two dialogs; this holds the date between them.
    var reminderDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

    FieldRow(SahlIcons.Calendar, stringResource(R.string.todo_due)) {
        if (form.dueDate == null) {
            AssistChip(onClick = { picker = Picker.DUE_DATE }, label = { Text(stringResource(R.string.todo_add_date)) })
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InputChip(selected = true, onClick = { picker = Picker.DUE_DATE }, label = { Text(dateLabel(form.dueDate)) })
                if (form.dueTime == null) {
                    AssistChip(onClick = { picker = Picker.DUE_TIME }, label = { Text(stringResource(R.string.todo_add_time)) })
                } else {
                    InputChip(selected = true, onClick = { picker = Picker.DUE_TIME }, label = { Text(timeText(form.dueTime)) })
                }
                IconButton(onClick = { onFormChange(form.withoutDueDate()) }) {
                    Icon(SahlIcons.Close, contentDescription = stringResource(R.string.todo_remove_due))
                }
            }
        }
    }

    FieldRow(SahlIcons.Repeat, stringResource(R.string.todo_repeat)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Repeat.entries.forEach { repeat ->
                FilterChip(
                    selected = form.repeat == repeat,
                    onClick = { onFormChange(form.withRepeat(repeat, LocalDate.now())) },
                    label = { Text(stringResource(repeat.optionLabel)) },
                )
            }
        }
    }

    FieldRow(SahlIcons.Flag, stringResource(R.string.todo_priority)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Priority.entries.forEachIndexed { index, priority ->
                SegmentedButton(
                    selected = form.priority == priority,
                    onClick = { onFormChange(form.copy(priority = priority)) },
                    shape = SegmentedButtonDefaults.itemShape(index, Priority.entries.size),
                    label = { Text(stringResource(priority.optionLabel)) },
                )
            }
        }
    }

    FieldRow(SahlIcons.Lists, stringResource(R.string.todo_list)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            lists.forEach { list ->
                FilterChip(
                    selected = form.listId == list.id,
                    onClick = { onFormChange(form.copy(listId = list.id)) },
                    label = { Text(list.name) },
                    leadingIcon = { ListMarker(Color(list.color)) },
                )
            }
        }
    }

    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(context.canPostNotifications()) }
    // Whatever the answer, the reminder can still be set; the hint below explains a denial.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
        picker = Picker.REMINDER_DATE
    }
    val pickReminder = {
        if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            picker = Picker.REMINDER_DATE
        }
    }

    FieldRow(SahlIcons.Notifications, stringResource(R.string.todo_reminder)) {
        if (form.reminder == null) {
            AssistChip(onClick = pickReminder, label = { Text(stringResource(R.string.todo_add_reminder)) })
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InputChip(
                    selected = true,
                    onClick = pickReminder,
                    label = { Text(dateTimeLabel(form.reminder.toLocalDate(), form.reminder.toLocalTime())) },
                )
                IconButton(onClick = { onFormChange(form.copy(reminder = null)) }) {
                    Icon(SahlIcons.Close, contentDescription = stringResource(R.string.todo_remove_reminder))
                }
            }
            if (!notificationsAllowed) {
                Text(
                    text = stringResource(R.string.todo_notifications_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    when (picker) {
        Picker.DUE_DATE -> DateDialog(
            initial = form.dueDate ?: LocalDate.now(),
            onDismiss = { picker = null },
            onConfirm = { onFormChange(form.copy(dueDate = it)); picker = null },
        )
        Picker.DUE_TIME -> TimeDialog(
            initial = form.dueTime ?: DefaultDueTime,
            onDismiss = { picker = null },
            onConfirm = { onFormChange(form.copy(dueTime = it)); picker = null },
        )
        Picker.REMINDER_DATE -> DateDialog(
            initial = form.reminder?.toLocalDate() ?: form.dueDate ?: LocalDate.now(),
            onDismiss = { picker = null },
            onConfirm = { reminderDate = it; picker = Picker.REMINDER_TIME },
            fromToday = true,
        )
        Picker.REMINDER_TIME -> TimeDialog(
            initial = form.reminder?.toLocalTime() ?: form.dueTime ?: defaultReminderTime,
            onDismiss = { picker = null },
            onConfirm = { time ->
                reminderDate?.let { onFormChange(form.copy(reminder = LocalDateTime.of(it, time))) }
                picker = null
            },
        )
        null -> Unit
    }
}

@Composable
private fun FieldRow(icon: ImageVector, label: String, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

private val Repeat.optionLabel: Int
    get() = when (this) {
        Repeat.NONE -> R.string.todo_repeat_none
        Repeat.DAILY -> R.string.todo_repeat_daily
        Repeat.WEEKLY -> R.string.todo_repeat_weekly
        Repeat.MONTHLY -> R.string.todo_repeat_monthly
        Repeat.YEARLY -> R.string.todo_repeat_yearly
    }

private val Priority.optionLabel: Int
    get() = when (this) {
        Priority.NONE -> R.string.todo_priority_option_none
        Priority.LOW -> R.string.todo_priority_option_low
        Priority.MEDIUM -> R.string.todo_priority_option_medium
        Priority.HIGH -> R.string.todo_priority_option_high
    }

@Preview
@Composable
private fun TaskEditContentPreview() {
    val lists = listOf(
        TaskList(id = 1, name = "Personal", color = 0xFF12807A.toInt(), icon = "list", position = 0),
        TaskList(id = 2, name = "Work", color = 0xFFE0A526.toInt(), icon = "list", position = 1),
    )
    SahlTheme {
        TaskEditContent(
            form = TaskForm(
                title = "Pay the electricity bill",
                dueDate = LocalDate.now(),
                priority = Priority.HIGH,
                listId = 1,
                repeat = Repeat.MONTHLY,
                subtasks = listOf(SubtaskDraft(1, "Read the meter", isDone = true), SubtaskDraft(2, "Pay at the post office")),
            ),
            lists = lists,
            isNew = false,
            defaultReminderTime = LocalTime.of(9, 0),
            onFormChange = {},
            onSave = {},
            onBack = {},
        )
    }
}
