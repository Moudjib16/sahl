package io.github.moudjib16.sahl.feature.budget.ui

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import io.github.moudjib16.sahl.feature.budget.data.Transfer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.time.YearMonth
import javax.inject.Inject

/** The Budget screen's state: the month every tab shows, and each tab's data for that month. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val repository: BudgetRepository,
    private val preferences: UserPreferencesRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val month: StateFlow<YearMonth> = savedStateHandle.getStateFlow(KEY_MONTH, YearMonth.from(repository.today()))
    private val accountId = savedStateHandle.getStateFlow<Long?>(KEY_ACCOUNT, null)
    private val categoryId = savedStateHandle.getStateFlow<Long?>(KEY_CATEGORY, null)

    private val monthEntries: Flow<Pair<List<Transaction>, List<Transfer>>> = combine(month, accountId, categoryId, ::Triple)
        .flatMapLatest { (month, accountId, categoryId) ->
            // Transfers have no category, so choosing one hides them.
            val transfers = if (categoryId == null) repository.observeTransfers(month, accountId) else flowOf(emptyList())
            combine(repository.observeTransactions(month, accountId, categoryId), transfers, ::Pair)
        }

    val transactions: StateFlow<TransactionsUiState> = combine(
        monthEntries,
        repository.accounts,
        repository.categories,
        preferences.currencyCode,
        combine(accountId, categoryId, ::Pair),
    ) { (transactions, transfers), accounts, categories, currencyCode, (accountId, categoryId) ->
        TransactionsUiState(
            days = transactionDays(transactions, accounts, categories, transfers, accountId),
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

    private val _deleted = Channel<DayRow>(Channel.BUFFERED)

    /** Rows just deleted, for the screen to offer Undo. */
    val deleted: Flow<DayRow> = _deleted.receiveAsFlow()

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** Short results to show in a snackbar, as string resources. */
    val messages: Flow<Int> = _messages.receiveAsFlow()

    init {
        // Opening Budget catches up on recurring transactions without waiting for the daily worker.
        viewModelScope.launch { repository.addDueRecurring() }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            @StringRes val message = try {
                val text = repository.csv(preferences.currencyCode.first())
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw FileNotFoundException(uri.toString())
                    output.bufferedWriter().use { it.write(text) }
                }
                R.string.budget_csv_exported
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                R.string.budget_csv_failed
            }
            _messages.send(message)
        }
    }

    fun showMonth(month: YearMonth) {
        savedStateHandle[KEY_MONTH] = month
    }

    fun filterByAccount(accountId: Long?) {
        savedStateHandle[KEY_ACCOUNT] = accountId
    }

    fun filterByCategory(categoryId: Long?) {
        savedStateHandle[KEY_CATEGORY] = categoryId
    }

    fun delete(row: DayRow) {
        viewModelScope.launch {
            when (row) {
                is TransactionRow -> repository.deleteTransaction(row.transaction)
                is TransferRow -> repository.deleteTransfer(row.transfer)
            }
            _deleted.send(row)
        }
    }

    /** Sets the shown month's limit for a category; null removes it. */
    fun setLimit(categoryId: Long, limitMinor: Long?) {
        val month = month.value
        viewModelScope.launch { repository.setBudget(categoryId, month, limitMinor) }
    }

    fun restore(row: DayRow) {
        viewModelScope.launch {
            when (row) {
                is TransactionRow -> repository.restoreTransaction(row.transaction)
                is TransferRow -> repository.restoreTransfer(row.transfer)
            }
        }
    }

    private companion object {
        const val KEY_MONTH = "month"
        const val KEY_ACCOUNT = "accountId"
        const val KEY_CATEGORY = "categoryId"
    }
}
