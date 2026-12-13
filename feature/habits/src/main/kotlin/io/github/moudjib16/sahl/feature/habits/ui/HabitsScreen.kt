package io.github.moudjib16.sahl.feature.habits.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarCheckbox
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.habits.R
import io.github.moudjib16.sahl.feature.habits.data.Habit
import java.time.Instant
import java.time.LocalDate

@Composable
internal fun HabitsScreen(onOpenHabit: (Long) -> Unit, viewModel: HabitsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HabitsContent(
        uiState = uiState,
        onOpenHabit = { onOpenHabit(it.id) },
        onToggleToday = viewModel::toggleToday,
        onAdd = viewModel::add,
        onUpdate = viewModel::update,
        onSetArchived = viewModel::setArchived,
        onMove = viewModel::move,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitsContent(
    uiState: HabitsUiState,
    onOpenHabit: (Habit) -> Unit,
    onToggleToday: (Habit) -> Unit,
    onAdd: (name: String, color: Int, weekdays: Int) -> Unit,
    onUpdate: (Habit) -> Unit,
    onSetArchived: (Habit, Boolean) -> Unit,
    onMove: (Habit, offset: Int) -> Unit,
) {
    // An id rather than the habit, so the open dialog survives rotation; 0 means a new habit.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showNotToday by rememberSaveable { mutableStateOf(false) }
    var showArchived by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(navigationIcon = { BackToHomeButton() }, title = { Text(stringResource(R.string.habits_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingId = 0L }) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.habits_new))
            }
        },
    ) { padding ->
        if (uiState.isLoading) return@Scaffold
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            if (uiState.isEmpty) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.habits_empty_title),
                        message = stringResource(R.string.habits_empty_message),
                    )
                }
                return@LazyColumn
            }
            if (uiState.scheduled.isEmpty()) {
                item(key = "nothing") {
                    Text(
                        text = stringResource(R.string.habits_nothing_today),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
            }
            // Moving is within all active habits, so the order is the same on every day of the week.
            val active = (uiState.scheduled + uiState.notToday).map { it.habit }.sortedBy { it.position }
            val rowActions = { habit: Habit ->
                val index = active.indexOf(habit)
                RowActions(
                    canMoveUp = index > 0,
                    canMoveDown = index in 0 until active.lastIndex,
                    onEdit = { editingId = habit.id },
                    onMove = { offset -> onMove(habit, offset) },
                    onArchive = { onSetArchived(habit, !habit.archived) },
                )
            }
            habitRows(uiState.scheduled, onOpenHabit, onToggle = onToggleToday, rowActions)
            section(
                key = "notToday",
                rows = uiState.notToday,
                title = { stringResource(R.string.habits_not_today, it) },
                expanded = showNotToday,
                onToggleExpanded = { showNotToday = !showNotToday },
                onOpenHabit = onOpenHabit,
                rowActions = rowActions,
            )
            section(
                key = "archived",
                rows = uiState.archived,
                title = { stringResource(R.string.habits_archived, it) },
                expanded = showArchived,
                onToggleExpanded = { showArchived = !showArchived },
                onOpenHabit = onOpenHabit,
                rowActions = rowActions,
            )
        }

        val all = uiState.scheduled + uiState.notToday + uiState.archived
        val editing = all.firstOrNull { it.habit.id == editingId }?.habit
        if (editingId == 0L || editing != null) {
            HabitDialog(
                initial = editing,
                onDismiss = { editingId = null },
                onSave = { name, color, weekdays ->
                    if (editing == null) onAdd(name, color, weekdays) else onUpdate(editing.copy(name = name, color = color, weekdays = weekdays))
                    editingId = null
                },
            )
        }
    }
}

internal class RowActions(
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val onEdit: () -> Unit,
    val onMove: (offset: Int) -> Unit,
    val onArchive: () -> Unit,
)

/** Rows outside today's list have no checkbox: ticking them is done from their calendar. */
private fun LazyListScope.habitRows(
    rows: List<HabitRow>,
    onOpenHabit: (Habit) -> Unit,
    onToggle: ((Habit) -> Unit)?,
    rowActions: (Habit) -> RowActions,
) {
    itemsIndexed(rows, key = { _, row -> row.habit.id }) { _, row ->
        HabitRowItem(
            row = row,
            onClick = { onOpenHabit(row.habit) },
            onToggle = onToggle?.let { toggle -> { toggle(row.habit) } },
            actions = rowActions(row.habit),
            modifier = Modifier.animateItem(),
        )
    }
}

private fun LazyListScope.section(
    key: String,
    rows: List<HabitRow>,
    title: @Composable (count: Int) -> String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenHabit: (Habit) -> Unit,
    rowActions: (Habit) -> RowActions,
) {
    if (rows.isEmpty()) return
    item(key = key) { SectionHeader(title(rows.size), expanded, onToggleExpanded, Modifier.animateItem()) }
    if (expanded) habitRows(rows, onOpenHabit, onToggle = null, rowActions)
}

@Composable
private fun HabitRowItem(
    row: HabitRow,
    onClick: () -> Unit,
    onToggle: (() -> Unit)?,
    actions: RowActions,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = if (onToggle != null) 8.dp else 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onToggle != null) {
            StarCheckbox(
                checked = row.doneToday,
                onCheckedChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onToggle()
                },
                color = Color(row.habit.color),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 8.dp),
        ) {
            Text(
                text = row.habit.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (row.habit.archived) colors.onSurfaceVariant else colors.onSurface,
            )
            Text(
                text = if (row.streak > 0) pluralStringResource(R.plurals.habits_streak, row.streak, row.streak) else scheduleText(row.habit),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        RowMenu(row.habit.name, row.habit.archived, actions)
    }
}

@Composable
private fun RowMenu(name: String, archived: Boolean, actions: RowActions) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.habits_more_options, name))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.habits_edit)) },
                leadingIcon = { Icon(SahlIcons.Edit, contentDescription = null) },
                onClick = { actions.onEdit(); expanded = false },
            )
            if (!archived && actions.canMoveUp) {
                DropdownMenuItem(text = { Text(stringResource(R.string.habits_move_up)) }, onClick = { actions.onMove(-1); expanded = false })
            }
            if (!archived && actions.canMoveDown) {
                DropdownMenuItem(text = { Text(stringResource(R.string.habits_move_down)) }, onClick = { actions.onMove(1); expanded = false })
            }
            DropdownMenuItem(
                text = { Text(stringResource(if (archived) R.string.habits_unarchive else R.string.habits_archive)) },
                leadingIcon = { Icon(SahlIcons.Archive, contentDescription = null) },
                onClick = { actions.onArchive(); expanded = false },
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "sectionChevron")
    val state = stringResource(if (expanded) R.string.habits_hide_section else R.string.habits_show_section)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics {
                stateDescription = state
                heading()
            }
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(SahlIcons.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
    }
}

@Preview
@Composable
private fun HabitsContentPreview() {
    fun habit(id: Long, name: String, color: Int, weekdays: Int = 127) =
        Habit(id = id, name = name, color = SwatchColors[color], weekdays = weekdays, position = id.toInt(), createdAt = Instant.EPOCH)
    SahlTheme {
        HabitsContent(
            uiState = HabitsUiState(
                today = LocalDate.of(2026, 12, 9),
                scheduled = listOf(
                    HabitRow(habit(1, "Read 10 pages", 0), doneToday = true, streak = 12),
                    HabitRow(habit(2, "Walk", 3), doneToday = false, streak = 0),
                ),
                notToday = listOf(HabitRow(habit(3, "Swim", 6, weekdays = 0b0100010), doneToday = false, streak = 3)),
            ),
            onOpenHabit = {},
            onToggleToday = {},
            onAdd = { _, _, _ -> },
            onUpdate = {},
            onSetArchived = { _, _ -> },
            onMove = { _, _ -> },
        )
    }
}
