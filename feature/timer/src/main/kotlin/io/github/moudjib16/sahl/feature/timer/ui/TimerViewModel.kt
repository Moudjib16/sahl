package io.github.moudjib16.sahl.feature.timer.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.timer.data.ActiveTimer
import io.github.moudjib16.sahl.feature.timer.data.FocusStats
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind
import io.github.moudjib16.sahl.feature.timer.data.StudySession
import io.github.moudjib16.sahl.feature.timer.data.TimerMachine
import io.github.moudjib16.sahl.feature.timer.data.TimerRepository
import io.github.moudjib16.sahl.feature.timer.data.TimerSettings
import io.github.moudjib16.sahl.feature.timer.data.TimerStatus
import io.github.moudjib16.sahl.feature.timer.data.focusStats
import io.github.moudjib16.sahl.feature.timer.data.weekStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

data class TimerUiState(
    val isLoading: Boolean = true,
    val settings: TimerSettings = TimerSettings(),
    /** Null when idle. */
    val timer: ActiveTimer? = null,
    val remainingSeconds: Int = 0,
    val stats: FocusStats = FocusStats(),
    val recentSessions: List<StudySession> = emptyList(),
    val keepScreenOn: Boolean = false,
) {
    /** What would start next: a focus from idle, or the phase after the one that just ended. */
    val nextKind: PhaseKind
        get() = if (timer == null) PhaseKind.FOCUS else TimerMachine.nextKind(timer, settings)

    /** How much of the running phase has passed, 0 to 1; 0 when idle. */
    val progress: Float
        get() = timer?.takeIf { it.status != TimerStatus.DONE && it.plannedSeconds > 0 }
            ?.let { 1f - remainingSeconds.toFloat() / it.plannedSeconds }
            ?: 0f
}

/** A moment at the start of every second, for as long as it is collected. */
internal fun seconds(clock: Clock): Flow<Instant> = flow {
    while (true) {
        val now = clock.instant()
        emit(now)
        delay(1000 - now.toEpochMilli() % 1000)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimerViewModel @Inject constructor(
    private val repository: TimerRepository,
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val weekData: Flow<Pair<FocusStats, List<StudySession>>> =
        combine(currentDate(clock), preferences.weekStart, ::Pair).flatMapLatest { (today, firstDayOfWeek) ->
            val from = weekStart(today, firstDayOfWeek).atStartOfDay(clock.zone).toInstant()
            repository.sessionsSince(from).map { sessions ->
                focusStats(sessions, today, clock.zone, firstDayOfWeek) to sessions
            }
        }

    val uiState: StateFlow<TimerUiState> = combine(
        repository.timer,
        repository.settings,
        seconds(clock),
        weekData,
        preferences.timerKeepScreenOn,
    ) { timer, settings, now, (stats, sessions), keepScreenOn ->
        TimerUiState(
            isLoading = false,
            settings = settings,
            timer = timer,
            remainingSeconds = timer?.let { TimerMachine.remainingSeconds(it, now) } ?: 0,
            stats = stats,
            recentSessions = sessions,
            keepScreenOn = keepScreenOn,
        )
    }.distinctUntilChanged()
        // The alarm ends a phase when the app is closed; with the screen open this notices first, and a
        // phase whose alarm was missed ends the moment the screen opens.
        .onEach { if (it.timer?.status == TimerStatus.RUNNING && it.remainingSeconds == 0) repository.finishIfElapsed() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerUiState())

    // Compose state rather than a flow: the field reads it back synchronously, so the cursor never jumps.
    var label by mutableStateOf(savedStateHandle[KEY_LABEL] ?: "")
        private set

    fun updateLabel(value: String) {
        label = value
        savedStateHandle[KEY_LABEL] = value
    }

    private val _deleted = Channel<StudySession>(Channel.BUFFERED)
    val deleted: Flow<StudySession> = _deleted.receiveAsFlow()

    fun start() = viewModelScope.launch { repository.start(label) }
    fun pause() = viewModelScope.launch { repository.pause() }
    fun resume() = viewModelScope.launch { repository.resume() }
    fun skip() = viewModelScope.launch { repository.skip() }
    fun stop() = viewModelScope.launch { repository.stop() }
    fun deleteSession(session: StudySession) = viewModelScope.launch {
        repository.deleteSession(session.id)
        _deleted.send(session)
    }
    fun undoDeleteSession(session: StudySession) = viewModelScope.launch {
        repository.restoreSession(session)
    }
    fun saveSettings(settings: TimerSettings, keepScreenOn: Boolean) = viewModelScope.launch {
        repository.saveSettings(settings)
        preferences.setTimerKeepScreenOn(keepScreenOn)
    }

    private companion object {
        const val KEY_LABEL = "label"
    }
}
