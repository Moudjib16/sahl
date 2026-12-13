package io.github.moudjib16.sahl.feature.subscriptions.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.subscriptions.data.Subscription
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionStatus
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsRepository
import io.github.moudjib16.sahl.feature.subscriptions.data.activeMonthlyMinor
import io.github.moudjib16.sahl.feature.subscriptions.data.activeYearlyMinor
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

enum class SubscriptionFilter { ACTIVE, PAUSED, CANCELLED, ALL }

data class SubscriptionsUiState(
    val currencyCode: String? = null,
    val today: LocalDate = LocalDate.MIN,
    val filter: SubscriptionFilter = SubscriptionFilter.ACTIVE,
    val all: List<Subscription> = emptyList(),
    val visible: List<Subscription> = emptyList(),
    val monthlyTotalMinor: Long = 0,
    val yearlyTotalMinor: Long = 0,
) {
    val isLoading get() = currencyCode == null
    val activeCount get() = all.count { it.status == SubscriptionStatus.ACTIVE }
}

sealed interface SubscriptionsEvent {
    data class MarkedPaid(val previous: Subscription, val budgetRoute: Any?) : SubscriptionsEvent
    data class Deleted(val subscription: Subscription) : SubscriptionsEvent
}

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    private val repository: SubscriptionsRepository,
    private val links: FeatureLinks,
    preferences: UserPreferencesRepository,
    clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val filter = savedStateHandle.getStateFlow(KEY_FILTER, SubscriptionFilter.ACTIVE)

    val uiState: StateFlow<SubscriptionsUiState> = combine(
        repository.subscriptions,
        preferences.currencyCode,
        currentDate(clock),
        filter,
    ) { all, currencyCode, today, currentFilter ->
        val visible = when (currentFilter) {
            SubscriptionFilter.ACTIVE -> all.filter { it.status == SubscriptionStatus.ACTIVE }
            SubscriptionFilter.PAUSED -> all.filter { it.status == SubscriptionStatus.PAUSED }
            SubscriptionFilter.CANCELLED -> all.filter { it.status == SubscriptionStatus.CANCELLED }
            SubscriptionFilter.ALL -> all.sortedWith(
                compareBy<Subscription>({ it.status.ordinal }, { it.nextRenewalDate }, { it.name.lowercase() }),
            )
        }
        SubscriptionsUiState(
            currencyCode = currencyCode,
            today = today,
            filter = currentFilter,
            all = all,
            visible = visible,
            monthlyTotalMinor = all.activeMonthlyMinor(),
            yearlyTotalMinor = all.activeYearlyMinor(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubscriptionsUiState())

    private val _events = Channel<SubscriptionsEvent>(Channel.BUFFERED)
    val events: Flow<SubscriptionsEvent> = _events.receiveAsFlow()

    fun selectFilter(filter: SubscriptionFilter) {
        savedStateHandle[KEY_FILTER] = filter
    }

    fun markPaid(subscription: Subscription) {
        viewModelScope.launch {
            repository.markPaid(subscription)
            val route = links.routeFor(
                FeatureIntent.RecordTransaction(
                    kind = TransactionKind.EXPENSE,
                    amountMinor = subscription.amountMinor,
                    date = repository.today(),
                    note = subscription.name,
                    categoryHint = "bills",
                ),
            )
            _events.send(SubscriptionsEvent.MarkedPaid(previous = subscription, budgetRoute = route))
        }
    }

    fun setStatus(subscription: Subscription, status: SubscriptionStatus) {
        viewModelScope.launch { repository.setStatus(subscription, status) }
    }

    fun delete(subscription: Subscription) {
        viewModelScope.launch {
            repository.delete(subscription)
            _events.send(SubscriptionsEvent.Deleted(subscription))
        }
    }

    fun undo(event: SubscriptionsEvent) {
        viewModelScope.launch {
            when (event) {
                is SubscriptionsEvent.MarkedPaid -> repository.restore(event.previous)
                is SubscriptionsEvent.Deleted -> repository.restore(event.subscription)
            }
        }
    }

    private companion object {
        const val KEY_FILTER = "filter"
    }
}
