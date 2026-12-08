package io.github.moudjib16.sahl.feature.budget.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountBalance
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountsUiState(val accounts: List<AccountBalance>, val currencyCode: String) {
    val active: List<AccountBalance> get() = accounts.filter { !it.account.archived }
    val archived: List<AccountBalance> get() = accounts.filter { it.account.archived }
    val totalMinor: Long get() = active.sumOf { it.balanceMinor }
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val repository: BudgetRepository,
    preferences: UserPreferencesRepository,
) : ViewModel() {

    val state: StateFlow<AccountsUiState?> = combine(repository.accounts, preferences.currencyCode, ::AccountsUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(account: Account) {
        // New transactions always need an account, so the last active one cannot be archived.
        if (account.archived && state.value?.active?.singleOrNull()?.account?.id == account.id) return
        viewModelScope.launch { repository.saveAccount(account) }
    }
}
