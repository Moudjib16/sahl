package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.core.ui.eightPointStarPath
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.TodaySummary
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TodoDashboardViewModel @Inject constructor(repository: TodoRepository) : ViewModel() {
    val summary: StateFlow<TodaySummary?> =
        repository.observeToday().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun TodoDashboardCard(onOpen: () -> Unit, viewModel: TodoDashboardViewModel = hiltViewModel()) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.todo_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        summary?.let { TodayContent(it) }
    }
}

private const val MaxTiles = 8

@Composable
private fun TodayContent(summary: TodaySummary) {
    val headline = when {
        summary.open > 0 -> pluralStringResource(R.plurals.todo_dashboard_open, summary.open, summary.open)
        summary.dueToday > 0 -> stringResource(R.string.todo_dashboard_all_done)
        else -> stringResource(R.string.todo_dashboard_nothing_due)
    }
    Text(headline, style = MaterialTheme.typography.headlineSmall)
    if (summary.overdue > 0) {
        Text(
            text = pluralStringResource(R.plurals.todo_dashboard_overdue, summary.overdue, summary.overdue),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (summary.dueToday > 0) {
        DayProgressTiles(done = summary.doneToday, total = summary.dueToday, modifier = Modifier.padding(top = 6.dp))
    }
}

/** One star per task due today, filled as each is done; long days show the first few and a count. */
@Composable
private fun DayProgressTiles(done: Int, total: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.todo_dashboard_progress, done, total)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(minOf(total, MaxTiles)) { index -> StarTile(filled = index < done) }
        if (total > MaxTiles) {
            Text(
                text = stringResource(R.string.todo_dashboard_more, total - MaxTiles),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StarTile(filled: Boolean) {
    val fill by animateFloatAsState(if (filled) 1f else 0f, tween(durationMillis = 400), label = "starTile")
    val outline = MaterialTheme.colorScheme.outline
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(18.dp)) {
        val strokeWidth = 1.dp.toPx()
        val star = eightPointStarPath(center, size.minDimension / 2 - strokeWidth)
        drawPath(star, outline, style = Stroke(strokeWidth, join = StrokeJoin.Round))
        scale(fill, pivot = center) { drawPath(star, color) }
    }
}

@Preview
@Composable
private fun TodayContentPreview() {
    SahlTheme {
        SummaryCard(title = "Tasks", onClick = {}) {
            TodayContent(TodaySummary(dueToday = 11, doneToday = 3, overdue = 2))
        }
    }
}
