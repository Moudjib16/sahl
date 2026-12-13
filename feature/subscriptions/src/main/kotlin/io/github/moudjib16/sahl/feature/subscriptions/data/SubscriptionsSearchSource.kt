package io.github.moudjib16.sahl.feature.subscriptions.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.common.matchingSnippet
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.subscriptions.R
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionEditRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class SubscriptionsSearchSource internal constructor(
    private val repository: SubscriptionsRepository,
    private val preferences: UserPreferencesRepository,
    private val cycleLabel: (BillingCycle) -> String,
    private val statusLabel: (SubscriptionStatus) -> String,
) : SearchSource {
    @Inject
    constructor(
        repository: SubscriptionsRepository,
        preferences: UserPreferencesRepository,
        @ApplicationContext context: Context,
    ) : this(
        repository = repository,
        preferences = preferences,
        cycleLabel = { cycle -> context.getString(cycle.shortLabelRes) },
        statusLabel = { status -> context.getString(status.labelRes) },
    )

    override val featureId: String = "subscriptions"

    override fun search(query: String): Flow<List<SearchResult>> {
        if (query.isBlank()) return flowOf(emptyList())
        return combine(repository.search(query), preferences.currencyCode) { items, currency ->
            items.map { item ->
                val price = "${MoneyFormatter.format(item.amountMinor, currency)} / ${cycleLabel(item.cycle)}"
                val base = if (item.status == SubscriptionStatus.ACTIVE) price else "${statusLabel(item.status)} · $price"
                val noteSnippet = matchingSnippet(item.note, query)
                SearchResult(
                    title = item.name,
                    detail = if (noteSnippet != null) "$base · $noteSnippet" else base,
                    route = SubscriptionEditRoute(subscriptionId = item.id),
                )
            }
        }
    }
}

internal val BillingCycle.shortLabelRes: Int
    get() = when (this) {
        BillingCycle.WEEKLY -> R.string.subscriptions_cycle_weekly_short
        BillingCycle.MONTHLY -> R.string.subscriptions_cycle_monthly_short
        BillingCycle.QUARTERLY -> R.string.subscriptions_cycle_quarterly_short
        BillingCycle.YEARLY -> R.string.subscriptions_cycle_yearly_short
    }

internal val SubscriptionStatus.labelRes: Int
    get() = when (this) {
        SubscriptionStatus.ACTIVE -> R.string.subscriptions_status_active
        SubscriptionStatus.PAUSED -> R.string.subscriptions_status_paused
        SubscriptionStatus.CANCELLED -> R.string.subscriptions_status_cancelled
    }
