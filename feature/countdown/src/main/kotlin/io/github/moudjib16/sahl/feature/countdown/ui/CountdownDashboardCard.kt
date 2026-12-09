package io.github.moudjib16.sahl.feature.countdown.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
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
import io.github.moudjib16.sahl.feature.countdown.R
import io.github.moudjib16.sahl.feature.countdown.data.Countdown
import io.github.moudjib16.sahl.feature.countdown.data.CountdownRepository
import io.github.moudjib16.sahl.feature.countdown.data.NextCountdown
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

@HiltViewModel
class CountdownDashboardViewModel @Inject constructor(repository: CountdownRepository) : ViewModel() {
    val next: StateFlow<NextCountdown?> =
        repository.next.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun CountdownDashboardCard(onOpen: () -> Unit, viewModel: CountdownDashboardViewModel = hiltViewModel()) {
    val next by viewModel.next.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.countdown_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        next?.let { (now, countdown) ->
            if (countdown == null) {
                Text(stringResource(R.string.countdown_none_upcoming), style = MaterialTheme.typography.headlineSmall)
            } else {
                NextContent(countdown, now)
            }
        }
    }
}

@Composable
private fun NextContent(countdown: Countdown, now: ZonedDateTime) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StarMarker(Color(countdown.color))
        Column {
            Text(
                text = timeLeftLabel(countdown, now),
                style = MaterialTheme.typography.headlineSmall,
                color = if (countdown.isToday(now)) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            )
            Text(countdown.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview
@Composable
private fun NextContentPreview() {
    val now = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, ZoneId.of("Africa/Algiers"))
    SahlTheme {
        SummaryCard(title = "Countdowns", onClick = {}) {
            NextContent(Countdown(title = "Algorithms exam", date = now.toLocalDate().plusDays(12), color = SwatchColors[0], createdAt = Instant.EPOCH), now)
        }
    }
}
