package io.github.moudjib16.sahl.feature.counter.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarMarker
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.counter.R
import io.github.moudjib16.sahl.feature.counter.data.Counter
import kotlinx.coroutines.launch
import java.time.Instant

@Composable
internal fun CountersScreen(onOpenCounter: (Long) -> Unit, viewModel: CountersViewModel = hiltViewModel()) {
    val counters by viewModel.counters.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.counter_deleted)
    val undoLabel = stringResource(R.string.counter_undo)

    LaunchedEffect(viewModel) {
        viewModel.deleted.collect { counter ->
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(deletedMessage, undoLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    viewModel.undoDelete(counter)
                }
            }
        }
    }

    CountersContent(
        counters = counters,
        snackbarHostState = snackbarHostState,
        onOpenCounter = { onOpenCounter(it.id) },
        onAdd = viewModel::add,
        onUpdate = viewModel::update,
        onMove = viewModel::move,
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CountersContent(
    counters: List<Counter>?,
    snackbarHostState: SnackbarHostState,
    onOpenCounter: (Counter) -> Unit,
    onAdd: (name: String, color: Int, step: Int, target: Int?) -> Unit,
    onUpdate: (Counter) -> Unit,
    onMove: (Counter, offset: Int) -> Unit,
    onDelete: (Counter) -> Unit,
) {
    // An id rather than the counter, so the open dialog survives rotation; 0 means a new counter.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = { TopAppBar(navigationIcon = { BackToHomeButton() }, title = { Text(stringResource(R.string.counter_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingId = 0L }) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.counter_new))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (counters == null) return@Scaffold
        if (counters.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.counter_empty_title),
                message = stringResource(R.string.counter_empty_message),
                modifier = Modifier.padding(padding),
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            itemsIndexed(counters, key = { _, counter -> counter.id }) { index, counter ->
                CounterRow(
                    counter = counter,
                    canMoveUp = index > 0,
                    canMoveDown = index < counters.lastIndex,
                    onClick = { onOpenCounter(counter) },
                    onEdit = { editingId = counter.id },
                    onMove = { offset -> onMove(counter, offset) },
                    onDelete = { onDelete(counter) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        val editing = counters.firstOrNull { it.id == editingId }
        if (editingId == 0L || editing != null) {
            CounterDialog(
                initial = editing,
                onDismiss = { editingId = null },
                onSave = { name, color, step, target ->
                    if (editing == null) {
                        onAdd(name, color, step, target)
                    } else {
                        onUpdate(editing.copy(name = name, color = color, step = step, target = target))
                    }
                    editingId = null
                },
            )
        }
    }
}

@Composable
private fun CounterRow(
    counter: Counter,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMove: (offset: Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = rememberCountFormat()
    val color = Color(counter.color)
    val summary = counterSummary(counter, format)
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = { StarMarker(color) },
        headlineContent = { Text(counter.name) },
        supportingContent = {
            val target = counter.target
            if (summary != null || target != null) {
                Column {
                    if (summary != null) Text(summary)
                    if (target != null) {
                        LinearProgressIndicator(
                            progress = { (counter.count.toFloat() / target).coerceAtMost(1f) },
                            color = color,
                            trackColor = color.copy(alpha = 0.3f),
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                    }
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = format.format(counter.count),
                    // Tabular figures keep the number from shifting sideways as it changes.
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                )
                RowMenu(counter.name, canMoveUp, canMoveDown, onEdit, onMove, onDelete)
            }
        },
    )
}

@Composable
private fun RowMenu(
    name: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMove: (offset: Int) -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.counter_more_options, name))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.counter_edit)) },
                leadingIcon = { Icon(SahlIcons.Edit, contentDescription = null) },
                onClick = { onEdit(); expanded = false },
            )
            if (canMoveUp) {
                DropdownMenuItem(text = { Text(stringResource(R.string.counter_move_up)) }, onClick = { onMove(-1); expanded = false })
            }
            if (canMoveDown) {
                DropdownMenuItem(text = { Text(stringResource(R.string.counter_move_down)) }, onClick = { onMove(1); expanded = false })
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.counter_delete)) },
                leadingIcon = { Icon(SahlIcons.Delete, contentDescription = null) },
                onClick = { onDelete(); expanded = false },
            )
        }
    }
}

@Preview
@Composable
private fun CountersContentPreview() {
    val now = Instant.parse("2026-12-09T08:00:00Z")
    SahlTheme {
        CountersContent(
            counters = listOf(
                Counter(id = 1, name = "Dhikr", count = 21, target = 33, color = SwatchColors[0], position = 0, updatedAt = now),
                Counter(id = 2, name = "Pool laps", count = 14, step = 2, color = SwatchColors[3], position = 1, updatedAt = now),
                Counter(id = 3, name = "Water glasses", count = 1250, color = SwatchColors[5], position = 2, updatedAt = now),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onOpenCounter = {},
            onAdd = { _, _, _, _ -> },
            onUpdate = {},
            onMove = { _, _ -> },
            onDelete = {},
        )
    }
}
