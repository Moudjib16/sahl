package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.BudgetLine
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Home card's view of the current month; it shares the Budgets tab's state so both always agree. */
@HiltViewModel
class BudgetDashboardViewModel @Inject constructor(
    private val repository: BudgetRepository,
    preferences: UserPreferencesRepository,
) : ViewModel() {
    init {
        // Home opens first, so recurring transactions are caught up here too before the totals show.
        viewModelScope.launch { repository.addDueRecurring() }
    }

    val state: StateFlow<BudgetsUiState?> =
        combine(repository.observeBudgetLines(YearMonth.from(repository.today())), preferences.currencyCode) { lines, currencyCode ->
            BudgetsUiState(lines, currencyCode, isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun BudgetDashboardCard(title: String, onOpen: () -> Unit, viewModel: BudgetDashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SummaryCard(title = title, onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        state?.let { MonthContent(it) }
    }
}

@Composable
private fun MonthContent(state: BudgetsUiState) {
    if (!state.hasLimits) {
        MoneyText(state.spentMinor, state.currencyCode, style = MaterialTheme.typography.headlineSmall)
        Caption(stringResource(R.string.budget_dashboard_spent))
        return
    }
    val over = state.leftMinor < 0
    MoneyText(
        amountMinor = if (over) -state.leftMinor else state.leftMinor,
        currencyCode = state.currencyCode,
        style = MaterialTheme.typography.headlineSmall,
        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
    Caption(stringResource(if (over) R.string.budget_dashboard_over else R.string.budget_dashboard_left))
    // Display only: the bar's fill is the one fraction here, and it never feeds back into money.
    val target = (state.totalLimitMinor - state.leftMinor).toFloat() / state.totalLimitMinor
    val progress by animateFloatAsState(target.coerceIn(0f, 1f), SahlMotion.progress<Float>(rememberReducedMotion()), label = "monthProgress")
    LinearProgressIndicator(
        progress = { progress },
        color = statusColor(state.totalStatus),
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    )
    Caption(
        stringResource(
            R.string.budget_dashboard_spent_total,
            MoneyFormatter.format(state.spentMinor, state.currencyCode),
        ),
    )
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview
@Composable
private fun MonthContentPreview() {
    fun line(name: String, limit: Long?, spent: Long) =
        BudgetLine(Category(name = name, type = TransactionType.EXPENSE, icon = "other", color = 0), limit, spent)
    SahlTheme {
        SummaryCard(title = "Budget", onClick = {}) {
            MonthContent(BudgetsUiState(listOf(line("Food", 20_000_00, 16_500_00), line("Rent", null, 30_000_00)), isLoading = false))
        }
    }
}
