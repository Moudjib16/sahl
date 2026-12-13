package io.github.moudjib16.sahl.feature.subscriptions.ui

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
import io.github.moudjib16.sahl.feature.subscriptions.R
import io.github.moudjib16.sahl.feature.subscriptions.data.Subscription
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionStatus
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsRepository
import io.github.moudjib16.sahl.feature.subscriptions.data.activeMonthlyMinor
import io.github.moudjib16.sahl.feature.subscriptions.data.daysUntilRenewal
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class SubscriptionsDashboardState(
    val currencyCode: String,
    val today: LocalDate,
    val totalCount: Int,
    val activeCount: Int,
    val monthlyTotalMinor: Long,
    val nextRenewal: Subscription?,
)

@HiltViewModel
class SubscriptionsDashboardViewModel @Inject constructor(
    repository: SubscriptionsRepository,
    preferences: UserPreferencesRepository,
    clock: Clock,
) : ViewModel() {
    val state: StateFlow<SubscriptionsDashboardState?> = combine(
        repository.subscriptions,
        preferences.currencyCode,
        currentDate(clock),
    ) { all, currencyCode, today ->
        val active = all.filter { it.status == SubscriptionStatus.ACTIVE }
        SubscriptionsDashboardState(
            currencyCode = currencyCode,
            today = today,
            totalCount = all.size,
            activeCount = active.size,
            monthlyTotalMinor = active.activeMonthlyMinor(),
            nextRenewal = active.minByOrNull { it.nextRenewalDate },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun SubscriptionsDashboardCard(onOpen: () -> Unit, viewModel: SubscriptionsDashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.subscriptions_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        val summary = state ?: return@SummaryCard
        if (summary.activeCount == 0) {
            val emptyRes = if (summary.totalCount == 0) R.string.subscriptions_none_yet else R.string.subscriptions_none_active
            Text(stringResource(emptyRes), style = MaterialTheme.typography.headlineSmall)
            return@SummaryCard
        }
        MoneyText(
            amountMinor = summary.monthlyTotalMinor,
            currencyCode = summary.currencyCode,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.subscriptions_per_month),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        summary.nextRenewal?.let { next ->
            val days = next.daysUntilRenewal(summary.today)
            val (dueText, color) = renewalLabel(next, days)
            val line = when {
                days <= 1L -> "${next.name} · $dueText"
                else -> stringResource(R.string.subscriptions_dashboard_next, next.name, pluralStringResource(R.plurals.subscriptions_days_count, days.toInt(), days.toInt()))
            }
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
        }
    }
}
