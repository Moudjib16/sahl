package io.github.moudjib16.sahl.feature.budget.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Recurring
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecurringRow(val rule: Recurring, val category: Category, val account: Account)

data class RecurringUiState(val rows: List<RecurringRow>, val currencyCode: String)

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val repository: BudgetRepository,
    preferences: UserPreferencesRepository,
) : ViewModel() {

    /** Null until loaded, so the empty state does not flash on open. */
    val state: StateFlow<RecurringUiState?> = combine(
        repository.recurring,
        repository.accounts,
        repository.categories,
        preferences.currencyCode,
    ) { rules, accounts, categories, currencyCode ->
        val accountsById = accounts.associate { it.account.id to it.account }
        val categoriesById = categories.associateBy { it.id }
        val rows = rules
            .mapNotNull { rule ->
                RecurringRow(rule, categoriesById[rule.categoryId] ?: return@mapNotNull null, accountsById[rule.accountId] ?: return@mapNotNull null)
            }
            .sortedBy { it.rule.nextDate }
        RecurringUiState(rows, currencyCode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun stop(rule: Recurring) {
        viewModelScope.launch { repository.stopRecurring(rule) }
    }
}
