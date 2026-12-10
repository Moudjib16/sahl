package io.github.moudjib16.sahl.feature.timer.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.common.currentMinute
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.feature.timer.R
import io.github.moudjib16.sahl.feature.timer.data.ActiveTimer
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind
import io.github.moudjib16.sahl.feature.timer.data.TimerMachine
import io.github.moudjib16.sahl.feature.timer.data.TimerRepository
import io.github.moudjib16.sahl.feature.timer.data.TimerStatus
import io.github.moudjib16.sahl.feature.timer.data.focusStats
import io.github.moudjib16.sahl.feature.timer.data.weekStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

data class TimerCardState(
    val timer: ActiveTimer?,
    val minutesLeft: Int,
    val elapsed: Boolean,
    val todaySeconds: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimerDashboardViewModel @Inject constructor(
    repository: TimerRepository,
    preferences: UserPreferencesRepository,
    clock: Clock,
) : ViewModel() {
    private val todaySeconds: Flow<Int> = combine(currentDate(clock), preferences.weekStart, ::Pair).flatMapLatest { (today, firstDayOfWeek) ->
        val from = weekStart(today, firstDayOfWeek).atStartOfDay(clock.zone).toInstant()
        repository.sessionsSince(from).map { focusStats(it, today, clock.zone, firstDayOfWeek).todaySeconds }
    }

    /** Null until the first values have loaded. */
    val state: StateFlow<TimerCardState?> = combine(repository.timer, currentMinute(clock), todaySeconds) { timer, _, today ->
        val seconds = timer?.let { TimerMachine.remainingSeconds(it, clock.instant()) } ?: 0
        TimerCardState(timer, minutesLeft = (seconds + 59) / 60, elapsed = timer != null && seconds == 0, todaySeconds = today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun TimerDashboardCard(onOpen: () -> Unit, viewModel: TimerDashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.timer_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        val card = state ?: return@SummaryCard
        val timer = card.timer
        when (timer?.status) {
            TimerStatus.RUNNING, TimerStatus.PAUSED -> {
                Text(
                    text = when {
                        timer.status == TimerStatus.PAUSED -> stringResource(R.string.timer_card_paused, card.minutesLeft)
                        card.elapsed -> stringResource(R.string.timer_card_up)
                        else -> stringResource(R.string.timer_card_left, card.minutesLeft)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(kindName(timer.kind), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TimerStatus.DONE -> Text(
                text = stringResource(if (timer.kind == PhaseKind.FOCUS) R.string.timer_focus_finished else R.string.timer_break_finished),
                style = MaterialTheme.typography.headlineSmall,
            )
            null -> if (card.todaySeconds == 0) {
                Text(stringResource(R.string.timer_card_none), style = MaterialTheme.typography.headlineSmall)
            } else {
                Text(stringResource(R.string.timer_card_today, duration(card.todaySeconds)), style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
