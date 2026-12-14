package io.github.moudjib16.sahl.feature.countdown.ui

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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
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
import io.github.moudjib16.sahl.core.ui.StarMarker
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.animateChevron
import io.github.moudjib16.sahl.feature.countdown.R
import io.github.moudjib16.sahl.feature.countdown.data.Countdown
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.launch

@Composable
internal fun CountdownsScreen(viewModel: CountdownListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val archivedMessage = stringResource(R.string.countdown_archived_message)
    val deletedMessage = stringResource(R.string.countdown_deleted)
    val undoLabel = stringResource(R.string.countdown_undo)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is CountdownEvent.Archived -> archivedMessage
                is CountdownEvent.Deleted -> deletedMessage
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(message, undoLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    viewModel.undo(event)
                }
            }
        }
    }

    CountdownsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onAdd = viewModel::add,
        onUpdate = viewModel::update,
        onArchive = viewModel::archive,
        onUnarchive = viewModel::unarchive,
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CountdownsContent(
    uiState: CountdownListUiState,
    snackbarHostState: SnackbarHostState,
    onAdd: (title: String, date: LocalDate, time: LocalTime?, inHours: Boolean, color: Int) -> Unit,
    onUpdate: (Countdown) -> Unit,
    onArchive: (Countdown) -> Unit,
    onUnarchive: (Countdown) -> Unit,
    onDelete: (Countdown) -> Unit,
) {
    // An id rather than the countdown, so the open dialog survives rotation; 0 means a new one.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showArchived by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(navigationIcon = { BackToHomeButton() }, title = { Text(stringResource(R.string.countdown_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingId = 0L }) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.countdown_new))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val now = uiState.now ?: return@Scaffold
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            if (uiState.upcoming.isEmpty() && uiState.past.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        // With only archived countdowns left, "yet" would be wrong.
                        title = stringResource(if (uiState.archived.isEmpty()) R.string.countdown_empty_title else R.string.countdown_nothing_ahead),
                        message = stringResource(R.string.countdown_empty_message),
                    )
                }
            }
            val open = { countdown: Countdown -> editingId = countdown.id }
            countdownRows(uiState.upcoming, now, open, onArchive, onDelete)
            if (uiState.past.isNotEmpty()) {
                item(key = "past") { SectionTitle(stringResource(R.string.countdown_past), Modifier.animateItem()) }
                countdownRows(uiState.past, now, open, onArchive, onDelete)
            }
            if (uiState.archived.isNotEmpty()) {
                item(key = "archived") {
                    ArchivedHeader(
                        count = uiState.archived.size,
                        expanded = showArchived,
                        onToggle = { showArchived = !showArchived },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (showArchived) countdownRows(uiState.archived, now, open, onUnarchive, onDelete)
            }
        }

        val all = uiState.upcoming + uiState.past + uiState.archived
        val editing = all.firstOrNull { it.id == editingId }
        if (editingId == 0L || editing != null) {
            CountdownDialog(
                initial = editing,
                defaultDate = now.toLocalDate().plusDays(1),
                onDismiss = { editingId = null },
                onSave = { title, date, time, inHours, color ->
                    if (editing == null) {
                        onAdd(title, date, time, inHours, color)
                    } else {
                        onUpdate(editing.copy(title = title, date = date, time = time, inHours = inHours, color = color))
                    }
                    editingId = null
                },
            )
        }
    }
}

/** [onToggleArchived] archives active countdowns and unarchives archived ones. */
private fun LazyListScope.countdownRows(
    countdowns: List<Countdown>,
    now: ZonedDateTime,
    onOpen: (Countdown) -> Unit,
    onToggleArchived: (Countdown) -> Unit,
    onDelete: (Countdown) -> Unit,
) {
    items(countdowns, key = { it.id }) { countdown ->
        CountdownRow(
            countdown = countdown,
            now = now,
            onClick = { onOpen(countdown) },
            onToggleArchived = { onToggleArchived(countdown) },
            onDelete = { onDelete(countdown) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun CountdownRow(
    countdown: Countdown,
    now: ZonedDateTime,
    onClick: () -> Unit,
    onToggleArchived: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val daysColor = when {
        countdown.archived || countdown.isPast(now) -> MaterialTheme.colorScheme.onSurfaceVariant
        countdown.isToday(now) -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StarMarker(Color(countdown.color))
        Column(
            Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            Text(
                text = countdown.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (countdown.archived) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text(timeLeftLabel(countdown, now), style = MaterialTheme.typography.headlineMedium, color = daysColor)
            Text(
                text = countdown.dateText(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RowMenu(countdown.title, countdown.archived, onToggleArchived, onDelete)
    }
}

@Composable
private fun RowMenu(title: String, archived: Boolean, onToggleArchived: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.countdown_more_options, title))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (archived) R.string.countdown_unarchive else R.string.countdown_archive)) },
                leadingIcon = { Icon(SahlIcons.Archive, contentDescription = null) },
                onClick = { onToggleArchived(); expanded = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.countdown_delete)) },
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
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun ArchivedHeader(count: Int, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateChevron(expanded)
    val state = stringResource(if (expanded) R.string.countdown_hide_archived else R.string.countdown_show_archived)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.countdown_archived, count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(SahlIcons.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
    }
}

@Preview
@Composable
private fun CountdownsContentPreview() {
    val now = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, ZoneId.of("Africa/Algiers"))
    val today = now.toLocalDate()
    fun countdown(id: Long, title: String, date: LocalDate, color: Int, archived: Boolean = false, time: LocalTime? = null, inHours: Boolean = false) =
        Countdown(id = id, title = title, date = date, time = time, inHours = inHours, color = SwatchColors[color], archived = archived, createdAt = Instant.EPOCH)
    SahlTheme {
        CountdownsContent(
            uiState = CountdownListUiState(
                now = now,
                upcoming = listOf(
                    countdown(1, "Driving test", today, 1),
                    countdown(2, "Algorithms exam", today.plusDays(1), 0, time = LocalTime.of(9, 0), inHours = true),
                    countdown(3, "Trip to Oran", today.plusDays(40), 3),
                ),
                past = listOf(countdown(4, "Sara's birthday", today.minusDays(3), 5)),
                archived = listOf(countdown(5, "Old exam", today.minusDays(60), 2, archived = true)),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onAdd = { _, _, _, _, _ -> },
            onUpdate = {},
            onArchive = {},
            onUnarchive = {},
            onDelete = {},
        )
    }
}
