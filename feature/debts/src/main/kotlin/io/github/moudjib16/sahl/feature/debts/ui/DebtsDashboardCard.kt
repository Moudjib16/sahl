package io.github.moudjib16.sahl.feature.debts.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.feature.debts.R
import io.github.moudjib16.sahl.feature.debts.data.DebtsRepository
import io.github.moudjib16.sahl.feature.debts.data.netMinor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

data class DebtsDashboardState(
    val currencyCode: String,
    val netMinor: Long,
    val debtCount: Int,
    val openCount: Int,
    val overdueCount: Int,
)

@HiltViewModel
class DebtsDashboardViewModel @Inject constructor(
    repository: DebtsRepository,
    preferences: UserPreferencesRepository,
    clock: Clock,
) : ViewModel() {
    /** Null until the first values have loaded. */
    val state: StateFlow<DebtsDashboardState?> = combine(
        repository.summaries,
        preferences.currencyCode,
        currentDate(clock),
    ) { summaries, currencyCode, today ->
        DebtsDashboardState(
            currencyCode = currencyCode,
            netMinor = summaries.netMinor(),
            debtCount = summaries.size,
            openCount = summaries.count { !it.isSettled },
            overdueCount = summaries.count { it.isOverdue(today) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun DebtsDashboardCard(onOpen: () -> Unit, viewModel: DebtsDashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.debts_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        val summary = state ?: return@SummaryCard
        if (summary.openCount == 0) {
            // Nothing open can mean nothing was ever written down, or everything was paid back.
            Text(stringResource(if (summary.debtCount == 0) R.string.debts_none_yet else R.string.debts_all_clear), style = MaterialTheme.typography.headlineSmall)
            return@SummaryCard
        }
        MoneyText(
            amountMinor = summary.netMinor,
            currencyCode = summary.currencyCode,
            style = MaterialTheme.typography.headlineSmall,
            color = if (summary.netMinor > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.debts_net),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (summary.overdueCount > 0) {
            Text(
                text = pluralStringResource(R.plurals.debts_overdue_count, summary.overdueCount, summary.overdueCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
