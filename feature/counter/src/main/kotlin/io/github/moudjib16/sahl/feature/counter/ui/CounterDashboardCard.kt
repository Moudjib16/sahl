package io.github.moudjib16.sahl.feature.counter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarMarker
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.confirm
import io.github.moudjib16.sahl.core.ui.rememberSahlHaptics
import io.github.moudjib16.sahl.core.ui.segmentTick
import io.github.moudjib16.sahl.feature.counter.R
import io.github.moudjib16.sahl.feature.counter.data.Counter
import io.github.moudjib16.sahl.feature.counter.data.CounterRepository
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CounterDashboardViewModel @Inject constructor(private val repository: CounterRepository) : ViewModel() {
    val latest: StateFlow<List<Counter>?> =
        repository.latest.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _targetReached = Channel<Unit>(Channel.BUFFERED)
    val targetReached: Flow<Unit> = _targetReached.receiveAsFlow()

    fun increment(counter: Counter) {
        viewModelScope.launch {
            if (repository.increment(counter.id)?.stepReachedTarget() == true) _targetReached.send(Unit)
        }
    }
}

@Composable
internal fun CounterDashboardCard(onOpen: () -> Unit, viewModel: CounterDashboardViewModel = hiltViewModel()) {
    val latest by viewModel.latest.collectAsStateWithLifecycle()
    val haptics = rememberSahlHaptics()
    LaunchedEffect(viewModel) {
        viewModel.targetReached.collect { haptics.confirm() }
    }
    SummaryCard(title = stringResource(R.string.counter_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        latest?.let { counters ->
            val counter = counters.firstOrNull()
            if (counter == null) {
                Text(stringResource(R.string.counter_empty_title), style = MaterialTheme.typography.headlineSmall)
            } else {
                LatestCounter(counter, onAdd = {
                    haptics.segmentTick()
                    viewModel.increment(counter)
                })
            }
        }
    }
}

@Composable
private fun LatestCounter(counter: Counter, onAdd: () -> Unit) {
    val format = rememberCountFormat()
    val addDescription = stringResource(R.string.counter_add_step_to, counter.step, counter.name)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StarMarker(Color(counter.color))
        Column(Modifier.weight(1f)) {
            Text(
                text = format.format(counter.count),
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = counter.target?.let { stringResource(R.string.counter_name_and_target, counter.name, format.format(it)) } ?: counter.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalButton(
            onClick = onAdd,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.semantics { contentDescription = addDescription },
        ) {
            Text(stringResource(R.string.counter_plus_step, counter.step))
        }
    }
}

@Preview
@Composable
private fun LatestCounterPreview() {
    SahlTheme {
        SummaryCard(title = "Counters", onClick = {}) {
            LatestCounter(Counter(name = "Dhikr", count = 21, target = 33, color = SwatchColors[0], position = 0, updatedAt = Instant.EPOCH), onAdd = {})
        }
    }
}
