package io.github.moudjib16.sahl.feature.timer.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.common.Digits
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.notifications.canPostNotifications
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarDial
import io.github.moudjib16.sahl.core.ui.animateChevron
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.core.ui.timeText
import io.github.moudjib16.sahl.feature.timer.R
import io.github.moudjib16.sahl.feature.timer.data.ActiveTimer
import io.github.moudjib16.sahl.feature.timer.data.FocusStats
import io.github.moudjib16.sahl.feature.timer.data.LabelTime
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind
import io.github.moudjib16.sahl.feature.timer.data.StudySession
import io.github.moudjib16.sahl.feature.timer.data.TimerSettings
import io.github.moudjib16.sahl.feature.timer.data.TimerStatus
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun TimerScreen(viewModel: TimerViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.timer_session_deleted)
    val undoLabel = stringResource(R.string.timer_undo)
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(context.canPostNotifications()) }
    // The user may switch notifications on in Android settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsAllowed = context.canPostNotifications() }
    LaunchedEffect(viewModel) {
        viewModel.deleted.collect { session ->
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(deletedMessage, undoLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    viewModel.undoDeleteSession(session)
                }
            }
        }
    }
    // Whatever the answer, the timer starts; the hint on screen explains a denial.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
        viewModel.start()
    }
    TimerContent(
        state = state,
        label = viewModel.label,
        notificationsAllowed = notificationsAllowed,
        snackbarHostState = snackbarHostState,
        onLabelChange = viewModel::updateLabel,
        onStart = {
            if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.start()
            }
        },
        onPause = viewModel::pause,
        onResume = viewModel::resume,
        onSkip = viewModel::skip,
        onStop = viewModel::stop,
        onDeleteSession = viewModel::deleteSession,
        onSaveSettings = viewModel::saveSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimerContent(
    state: TimerUiState,
    label: String,
    notificationsAllowed: Boolean,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onLabelChange: (String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onDeleteSession: (StudySession) -> Unit = {},
    onSaveSettings: (TimerSettings, keepScreenOn: Boolean) -> Unit,
) {
    var editingSettings by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { TopAppBar(navigationIcon = { BackToHomeButton() }, title = { Text(stringResource(R.string.timer_title)) }) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        // Only while a phase counts down: a paused or finished timer lets the phone sleep as usual.
        val awake = state.keepScreenOn && state.timer?.status == TimerStatus.RUNNING
        Column(
            modifier = Modifier
                .then(if (awake) Modifier.keepScreenOn() else Modifier)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Dial(state)
            Controls(state, label, onLabelChange, onStart, onPause, onResume, onSkip, onStop, onEditSettings = { editingSettings = true })
            if (!notificationsAllowed && state.timer != null) {
                Text(
                    text = stringResource(R.string.timer_notifications_off),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Stats(state.stats, state.recentSessions, onDeleteSession)
        }
    }
    if (editingSettings) {
        SettingsDialog(
            initial = state.settings,
            initialKeepScreenOn = state.keepScreenOn,
            onDismiss = { editingSettings = false },
            onSave = { settings, keepScreenOn -> onSaveSettings(settings, keepScreenOn); editingSettings = false },
        )
    }
}

@Composable
private fun Dial(state: TimerUiState) {
    val timer = state.timer
    val kind = timer?.kind ?: PhaseKind.FOCUS
    val finished = timer?.status == TimerStatus.DONE
    val color = if (kind == PhaseKind.FOCUS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    StarDial(
        progress = state.progress,
        reached = finished,
        color = color,
        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val seconds = if (timer == null) state.settings.focusMinutes * 60 else state.remainingSeconds
            Text(
                text = clock(seconds),
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = when {
                    finished -> stringResource(if (kind == PhaseKind.FOCUS) R.string.timer_focus_finished else R.string.timer_break_finished)
                    timer?.status == TimerStatus.PAUSED -> stringResource(R.string.timer_notification_paused, clock(seconds))
                    else -> kindName(kind)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (timer?.label != null) {
                Text(timer.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Controls(
    state: TimerUiState,
    label: String,
    onLabelChange: (String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onEditSettings: () -> Unit,
) {
    val timer = state.timer
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (timer?.status) {
            null -> {
                OutlinedTextField(
                    value = label,
                    onValueChange = onLabelChange,
                    label = { Text(stringResource(R.string.timer_label_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                AssistChip(
                    onClick = onEditSettings,
                    label = {
                        Text(
                            stringResource(
                                R.string.timer_lengths,
                                pluralStringResource(R.plurals.timer_minutes, state.settings.focusMinutes, state.settings.focusMinutes),
                                pluralStringResource(R.plurals.timer_minutes, state.settings.shortBreakMinutes, state.settings.shortBreakMinutes),
                            ),
                        )
                    },
                )
                Button(onClick = onStart) { Text(stringResource(R.string.timer_start)) }
            }
            TimerStatus.RUNNING -> {
                Button(onClick = onPause) { Text(stringResource(R.string.timer_pause)) }
                EndButtons(onSkip, onStop)
            }
            TimerStatus.PAUSED -> {
                Button(onClick = onResume) { Text(stringResource(R.string.timer_resume)) }
                EndButtons(onSkip, onStop)
            }
            TimerStatus.DONE -> {
                val next = state.nextKind
                Button(onClick = onStart) {
                    Text(stringResource(R.string.timer_start_phase_minutes, kindName(next), state.settings.minutesFor(next)))
                }
                TextButton(onClick = onStop) { Text(stringResource(R.string.timer_stop)) }
            }
        }
    }
}

@Composable
private fun EndButtons(onSkip: () -> Unit, onStop: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onSkip) { Text(stringResource(R.string.timer_skip)) }
        TextButton(onClick = onStop) { Text(stringResource(R.string.timer_stop)) }
    }
}

@Composable
private fun Stats(stats: FocusStats, recentSessions: List<StudySession>, onDeleteSession: (StudySession) -> Unit) {
    var sessionsExpanded by rememberSaveable { mutableStateOf(false) }
    val reduced = rememberReducedMotion()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (stats.weekSeconds == 0) {
            Text(
                text = stringResource(R.string.timer_stats_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            return@Column
        }
        StatRow(stringResource(R.string.timer_today), duration(stats.todaySeconds), emphasised = true)
        StatRow(stringResource(R.string.timer_this_week), duration(stats.weekSeconds), emphasised = true)
        stats.byLabel.take(MaxLabels).forEach { (name, seconds) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatRow(name ?: stringResource(R.string.timer_no_label), duration(seconds), emphasised = false)
                ShareBar(seconds.toFloat() / stats.weekSeconds)
            }
        }
        if (recentSessions.isNotEmpty()) {
            val chevron by animateChevron(sessionsExpanded)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { sessionsExpanded = !sessionsExpanded }
                    .semantics {
                        if (sessionsExpanded) collapse { sessionsExpanded = false; true } else expand { sessionsExpanded = true; true }
                    }
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.timer_recent_sessions, recentSessions.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = SahlIcons.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevron),
                )
            }
            AnimatedVisibility(
                visible = sessionsExpanded,
                enter = SahlMotion.expandEnter(reduced),
                exit = SahlMotion.expandExit(reduced),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    recentSessions.forEach { session ->
                        SessionRow(session, onDelete = { onDeleteSession(session) })
                    }
                }
            }
        }
    }
}

private val SessionDateFormat = DateTimeFormatter.ofPattern("EEE d MMM")

@Composable
private fun SessionRow(session: StudySession, onDelete: () -> Unit) {
    val zoned = session.startedAt.atZone(ZoneId.systemDefault())
    val whenText = "${zoned.toLocalDate().format(SessionDateFormat.localized())} · ${timeText(zoned.toLocalTime())}"
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.label ?: stringResource(R.string.timer_no_label),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = whenText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = duration(session.actualSeconds),
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = SahlIcons.Delete,
                contentDescription = stringResource(R.string.timer_delete_session),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val MaxLabels = 5

/** The label's share of the week; the row above already says the time, so TalkBack skips the bar. */
@Composable
private fun ShareBar(fraction: Float) {
    val progress by animateFloatAsState(fraction, SahlMotion.progress<Float>(rememberReducedMotion()), label = "labelShare")
    LinearProgressIndicator(
        progress = { progress },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
    )
}

@Composable
private fun StatRow(name: String, value: String, emphasised: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = name,
            style = if (emphasised) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = if (emphasised) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = (if (emphasised) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge).copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun SettingsDialog(
    initial: TimerSettings,
    initialKeepScreenOn: Boolean,
    onDismiss: () -> Unit,
    onSave: (TimerSettings, keepScreenOn: Boolean) -> Unit,
) {
    var focus by rememberSaveable { mutableStateOf(Digits.localize(initial.focusMinutes.toString())) }
    var shortBreak by rememberSaveable { mutableStateOf(Digits.localize(initial.shortBreakMinutes.toString())) }
    var longBreak by rememberSaveable { mutableStateOf(Digits.localize(initial.longBreakMinutes.toString())) }
    var every by rememberSaveable { mutableStateOf(Digits.localize(initial.longBreakEvery.toString())) }
    var keepScreenOn by rememberSaveable { mutableStateOf(initialKeepScreenOn) }
    val edited = TimerSettings(
        focusMinutes = focus.toIntOrNull() ?: 0,
        shortBreakMinutes = shortBreak.toIntOrNull() ?: 0,
        longBreakMinutes = longBreak.toIntOrNull() ?: 0,
        longBreakEvery = every.toIntOrNull() ?: 0,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(focus, R.string.timer_setting_focus, TimerSettings.FocusRange) { focus = it }
                NumberField(shortBreak, R.string.timer_setting_short_break, TimerSettings.ShortBreakRange) { shortBreak = it }
                NumberField(longBreak, R.string.timer_setting_long_break, TimerSettings.LongBreakRange) { longBreak = it }
                NumberField(every, R.string.timer_setting_every, TimerSettings.EveryRange) { every = it }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = keepScreenOn, role = Role.Switch, onValueChange = { keepScreenOn = it })
                        .heightIn(min = 48.dp)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.timer_setting_keep_screen_on), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = keepScreenOn, onCheckedChange = null)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(edited, keepScreenOn) }, enabled = edited.isValid) { Text(stringResource(R.string.timer_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.timer_cancel)) } },
    )
}

@Composable
private fun NumberField(value: String, label: Int, range: IntRange, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(3)) },
        label = { Text(stringResource(label)) },
        supportingText = { Text(Digits.localize("${range.first}–${range.last}")) },
        isError = value.toIntOrNull() !in range,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview
@Composable
private fun TimerContentPreview() {
    SahlTheme {
        TimerContent(
            state = TimerUiState(
                isLoading = false,
                timer = ActiveTimer(
                    kind = PhaseKind.FOCUS,
                    label = "Organic chemistry",
                    status = TimerStatus.RUNNING,
                    startedAt = Instant.EPOCH,
                    plannedSeconds = 1500,
                    endAt = Instant.EPOCH,
                ),
                remainingSeconds = 1013,
                stats = FocusStats(5400, 12_600, listOf(LabelTime("Organic chemistry", 9000), LabelTime(null, 3600))),
            ),
            label = "",
            notificationsAllowed = true,
            onLabelChange = {},
            onStart = {},
            onPause = {},
            onResume = {},
            onSkip = {},
            onStop = {},
            onSaveSettings = { _, _ -> },
        )
    }
}
