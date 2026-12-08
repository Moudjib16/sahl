package io.github.moudjib16.sahl.feature.budget.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

/** The Budget screen's state: the month every tab shows, and each tab's data for that month. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val repository: BudgetRepository,
    preferences: UserPreferencesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val month: StateFlow<YearMonth> = savedStateHandle.getStateFlow(KEY_MONTH, YearMonth.from(repository.today()))
    private val accountId = savedStateHandle.getStateFlow<Long?>(KEY_ACCOUNT, null)
    private val categoryId = savedStateHandle.getStateFlow<Long?>(KEY_CATEGORY, null)

    private val monthTransactions: Flow<List<Transaction>> = combine(month, accountId, categoryId, ::Triple)
        .flatMapLatest { (month, accountId, categoryId) -> repository.observeTransactions(month, accountId, categoryId) }

    val transactions: StateFlow<TransactionsUiState> = combine(
        monthTransactions,
        repository.accounts,
        repository.categories,
        preferences.currencyCode,
        combine(accountId, categoryId, ::Pair),
    ) { transactions, accounts, categories, currencyCode, (accountId, categoryId) ->
        TransactionsUiState(
            days = transactionDays(transactions, accounts, categories),
            incomeMinor = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
            expenseMinor = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
            // Archived ones stay available as filters while selected, so the chip can still name them.
            accounts = accounts.map { it.account }.filter { !it.archived || it.id == accountId },
            categories = categories.filter { !it.archived || it.id == categoryId },
            accountId = accountId,
            categoryId = categoryId,
            currencyCode = currencyCode,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    val budgets: StateFlow<BudgetsUiState> = combine(
        month.flatMapLatest { repository.observeBudgetLines(it) },
        preferences.currencyCode,
    ) { lines, currencyCode ->
        BudgetsUiState(lines.sortedForDisplay(), currencyCode, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    val stats: StateFlow<StatsUiState> = month.flatMapLatest { month ->
        val first = month.minusMonths(STATS_MONTHS - 1L)
        combine(
            repository.observeTransactionsBetween(first, month),
            repository.observeTotalBalanceBefore(month.atDay(1)),
            repository.categories,
            preferences.currencyCode,
        ) { transactions, startBalance, categories, currencyCode ->
            val inMonth = transactions.filter { YearMonth.from(it.date) == month }
            StatsUiState(
                spending = categorySpending(inMonth, categories),
                months = monthTotals(transactions, (0 until STATS_MONTHS).map { first.plusMonths(it.toLong()) }),
                balances = dailyBalances(startBalance, inMonth, month, repository.today()),
                currencyCode = currencyCode,
                isLoading = false,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    private val _deleted = Channel<Transaction>(Channel.BUFFERED)

    /** Transactions just deleted, for the screen to offer Undo. */
    val deleted: Flow<Transaction> = _deleted.receiveAsFlow()

    fun showMonth(month: YearMonth) {
        savedStateHandle[KEY_MONTH] = month
    }

    fun filterByAccount(accountId: Long?) {
        savedStateHandle[KEY_ACCOUNT] = accountId
    }

    fun filterByCategory(categoryId: Long?) {
        savedStateHandle[KEY_CATEGORY] = categoryId
    }

    fun delete(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            _deleted.send(transaction)
        }
    }

    /** Sets the shown month's limit for a category; null removes it. */
    fun setLimit(categoryId: Long, limitMinor: Long?) {
        val month = month.value
        viewModelScope.launch { repository.setBudget(categoryId, month, limitMinor) }
    }

    fun restore(transaction: Transaction) {
        viewModelScope.launch { repository.restoreTransaction(transaction) }
    }

    private companion object {
        const val KEY_MONTH = "month"
        const val KEY_ACCOUNT = "accountId"
        const val KEY_CATEGORY = "categoryId"
    }
}
