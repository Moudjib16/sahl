package io.github.moudjib16.sahl.feature.habits.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.ui.StarTile
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.feature.habits.R
import io.github.moudjib16.sahl.feature.habits.data.HabitsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Today's scheduled habits, each with its color and whether it is done; [hasHabits] tells "none yet" from "none today". */
data class TodayHabits(val habits: List<Pair<Int, Boolean>>, val hasHabits: Boolean) {
    val done get() = habits.count { it.second }
}

@HiltViewModel
class HabitsDashboardViewModel @Inject constructor(repository: HabitsRepository) : ViewModel() {
    val today: StateFlow<TodayHabits?> =
        combine(repository.today, repository.habits, repository.checks) { today, habits, checks ->
            val done = checks.datesByHabit()
            val active = habits.filter { !it.archived }
            TodayHabits(
                active.filter { it.isScheduledOn(today) }.map { it.color to (today in done[it.id].orEmpty()) },
                hasHabits = active.isNotEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private const val MaxTiles = 10

@Composable
internal fun HabitsDashboardCard(onOpen: () -> Unit, viewModel: HabitsDashboardViewModel = hiltViewModel()) {
    val today by viewModel.today.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.habits_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        val state = today ?: return@SummaryCard
        val headline = when {
            !state.hasHabits -> stringResource(R.string.habits_empty_title)
            state.habits.isEmpty() -> stringResource(R.string.habits_nothing_today)
            state.done == state.habits.size -> stringResource(R.string.habits_card_all_done)
            else -> stringResource(R.string.habits_card_progress, state.done, state.habits.size)
        }
        Text(headline, style = MaterialTheme.typography.headlineSmall)
        if (state.habits.isNotEmpty()) {
            // The headline already says how many are done; the stars only show it.
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                state.habits.take(MaxTiles).forEach { (color, done) -> StarTile(filled = done, color = Color(color)) }
            }
        }
    }
}
