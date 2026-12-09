package io.github.moudjib16.sahl.feature.habits.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.eightPointStarPath
import io.github.moudjib16.sahl.feature.habits.R
import io.github.moudjib16.sahl.feature.habits.data.Habit
import io.github.moudjib16.sahl.feature.habits.data.HabitStats
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

@Composable
internal fun HabitDetailScreen(onBack: () -> Unit, viewModel: HabitDetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel.isFinished) { if (viewModel.isFinished) onBack() }
    val state = uiState ?: return
    HabitDetailContent(
        state = state,
        month = viewModel.month ?: YearMonth.from(state.today),
        onBack = onBack,
        onShowMonth = viewModel::showMonth,
        onToggle = viewModel::toggle,
        onUpdate = viewModel::update,
        onSetArchived = viewModel::setArchived,
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitDetailContent(
    state: HabitDetailUiState,
    month: YearMonth,
    onBack: () -> Unit,
    onShowMonth: (YearMonth) -> Unit,
    onToggle: (LocalDate) -> Unit,
    onUpdate: (Habit) -> Unit,
    onSetArchived: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val habit = state.habit

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.habits_back))
                    }
                },
                title = { Text(habit.name) },
                actions = {
                    DetailMenu(
                        archived = habit.archived,
                        onEdit = { editing = true },
                        onArchive = { onSetArchived(!habit.archived) },
                        onDelete = { deleting = true },
                    )
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text(scheduleText(habit), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatsRow(state.stats)
            MonthCalendar(
                month = month,
                habit = habit,
                done = state.done,
                today = state.today,
                start = state.start,
                onShowMonth = onShowMonth,
                onToggle = onToggle,
            )
        }
    }

    if (editing) {
        HabitDialog(
            initial = habit,
            onDismiss = { editing = false },
            onSave = { name, color, weekdays ->
                onUpdate(habit.copy(name = name, color = color, weekdays = weekdays))
                editing = false
            },
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.habits_delete_title, habit.name),
            text = stringResource(R.string.habits_delete_message),
            confirmLabel = stringResource(R.string.habits_delete),
            onConfirm = { deleting = false; onDelete() },
            onDismiss = { deleting = false },
        )
    }
}

@Composable
private fun StatsRow(stats: HabitStats) {
    val percent = remember { NumberFormat.getPercentInstance() }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Stat(stats.currentStreak.toString(), stringResource(R.string.habits_current_streak), Modifier.weight(1f))
        Stat(stats.bestStreak.toString(), stringResource(R.string.habits_best_streak), Modifier.weight(1f))
        Stat(stats.rate?.let(percent::format) ?: stringResource(R.string.habits_no_rate), stringResource(R.string.habits_rate), Modifier.weight(1f))
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * The month as a grid starting on the locale's first weekday. Done days are filled stars in the
 * habit's color; scheduled days that have passed undone are outlines; unscheduled days are dimmed.
 */
@Composable
private fun MonthCalendar(
    month: YearMonth,
    habit: Habit,
    done: Set<LocalDate>,
    today: LocalDate,
    start: LocalDate,
    onShowMonth: (YearMonth) -> Unit,
    onToggle: (LocalDate) -> Unit,
) {
    val locale = currentLocale()
    val weekdays = weekdaysFor(locale)
    val title = remember(month, locale) { month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)) }
    val leading = weekdays.indexOf(month.atDay(1).dayOfWeek)
    val cells = List(leading) { null } + (1..month.lengthOfMonth()).map(month::atDay)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onShowMonth(month.minusMonths(1)) }) {
                Icon(SahlIcons.ChevronLeft, contentDescription = stringResource(R.string.habits_previous_month))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { onShowMonth(month.plusMonths(1)) }, enabled = month < YearMonth.from(today)) {
                Icon(SahlIcons.ChevronRight, contentDescription = stringResource(R.string.habits_next_month))
            }
        }
        Row {
            weekdays.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        DayCell(
                            date = date,
                            done = date in done,
                            scheduled = habit.isScheduledOn(date),
                            isToday = date == today,
                            // Missed only counts from the day the habit started up to yesterday.
                            missed = !date.isBefore(start) && date.isBefore(today),
                            enabled = !date.isAfter(today),
                            color = Color(habit.color),
                            onToggle = { onToggle(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    done: Boolean,
    scheduled: Boolean,
    isToday: Boolean,
    missed: Boolean,
    enabled: Boolean,
    color: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val outline = colors.outline
    val dateText = remember(date) { date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) }
    val description = stringResource(if (done) R.string.habits_day_done else R.string.habits_day_not_done, dateText)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .toggleable(value = done, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = description }
            .drawBehind {
                val star = eightPointStarPath(center, size.minDimension / 2 - 4.dp.toPx())
                when {
                    done -> drawPath(star, color)
                    scheduled && missed -> drawPath(star, outline, style = Stroke(1.dp.toPx(), join = StrokeJoin.Round))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else null,
            color = when {
                done -> Color.White
                !scheduled || !enabled -> colors.onSurfaceVariant.copy(alpha = 0.5f)
                else -> colors.onSurface
            },
        )
    }
}

@Composable
private fun DetailMenu(archived: Boolean, onEdit: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.habits_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.habits_edit)) },
                leadingIcon = { Icon(SahlIcons.Edit, contentDescription = null) },
                onClick = { onEdit(); expanded = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (archived) R.string.habits_unarchive else R.string.habits_archive)) },
                leadingIcon = { Icon(SahlIcons.Archive, contentDescription = null) },
                onClick = { onArchive(); expanded = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.habits_delete)) },
                leadingIcon = { Icon(SahlIcons.Delete, contentDescription = null) },
                onClick = { onDelete(); expanded = false },
            )
        }
    }
}

@Preview
@Composable
private fun HabitDetailContentPreview() {
    val today = LocalDate.of(2026, 12, 9)
    val habit = Habit(id = 1, name = "Read 10 pages", color = SwatchColors[0], position = 0, createdAt = Instant.EPOCH)
    SahlTheme {
        HabitDetailContent(
            state = HabitDetailUiState(
                habit = habit,
                today = today,
                start = LocalDate.of(2026, 11, 20),
                done = (1..9).filter { it != 4 }.map { LocalDate.of(2026, 12, it) }.toSet(),
                stats = HabitStats(currentStreak = 5, bestStreak = 12, rate = 0.85f),
            ),
            month = YearMonth.of(2026, 12),
            onBack = {},
            onShowMonth = {},
            onToggle = {},
            onUpdate = {},
            onSetArchived = {},
            onDelete = {},
        )
    }
}
