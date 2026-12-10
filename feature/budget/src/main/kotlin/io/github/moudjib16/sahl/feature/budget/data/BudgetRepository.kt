package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.feature.budget.recurring.RecurringScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** One expense category's month: its limit, if one is set, and what was spent. */
data class BudgetLine(val category: Category, val limitMinor: Long?, val spentMinor: Long)

@Singleton
class BudgetRepository @Inject constructor(
    private val database: BudgetDatabase,
    private val clock: Clock,
    private val scheduler: RecurringScheduler,
) {
    private val accountDao = database.accountDao()
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val transferDao = database.transferDao()
    private val recurringDao = database.recurringDao()
    private val budgetDao = database.budgetDao()

    val accounts: Flow<List<AccountBalance>> = accountDao.observeWithBalances()
    val categories: Flow<List<Category>> = categoryDao.observeAll()
    val recurring: Flow<List<Recurring>> = recurringDao.observeAll()

    fun today(): LocalDate = LocalDate.now(clock)

    fun observeTransactions(month: YearMonth, accountId: Long? = null, categoryId: Long? = null): Flow<List<Transaction>> =
        transactionDao.observe(month.atDay(1), month.plusMonths(1).atDay(1), accountId, categoryId)

    /** Every transaction from the start of [from] to the end of [through]. */
    fun observeTransactionsBetween(from: YearMonth, through: YearMonth): Flow<List<Transaction>> =
        transactionDao.observe(from.atDay(1), through.plusMonths(1).atDay(1), null, null)

    /** The total of all accounts at the start of [date]: starting balances plus everything recorded before it. */
    fun observeTotalBalanceBefore(date: LocalDate): Flow<Long> =
        combine(accounts, transactionDao.observeNetBefore(date)) { accounts, net -> accounts.sumOf { it.account.initialBalanceMinor } + net }

    fun observeTransfers(month: YearMonth, accountId: Long? = null): Flow<List<Transfer>> =
        transferDao.observe(month.atDay(1), month.plusMonths(1).atDay(1), accountId)

    suspend fun getTransaction(id: Long): Transaction? = transactionDao.getById(id)

    /**
     * Inserts a new transaction (id 0) or updates an existing one, and returns its id. A new
     * transaction with a [repeat] also starts a recurring rule, with itself as the first occurrence.
     */
    suspend fun saveTransaction(transaction: Transaction, repeat: Repeat? = null): Long {
        if (transaction.id != 0L) return transaction.id.also { transactionDao.update(transaction) }
        if (repeat == null) return transactionDao.insert(transaction)
        val id = database.withTransaction {
            recurringDao.insert(
                Recurring(
                    accountId = transaction.accountId,
                    categoryId = transaction.categoryId,
                    amountMinor = transaction.amountMinor,
                    type = transaction.type,
                    note = transaction.note,
                    repeat = repeat,
                    startDate = transaction.date,
                    added = 1,
                ),
            )
            transactionDao.insert(transaction)
        }
        scheduler.ensureScheduled()
        // A start date in the past may already have later occurrences due.
        addDueRecurring()
        return id
    }

    /** Ends a rule; the transactions it already added stay. */
    suspend fun stopRecurring(rule: Recurring) = recurringDao.delete(rule)

    /**
     * Records every occurrence that is due by today, missed ones included. It runs in one database
     * transaction, so the worker and an opening screen calling it at once cannot add a date twice.
     */
    suspend fun addDueRecurring() {
        database.withTransaction {
            val today = today()
            for (rule in recurringDao.getAll()) {
                var added = rule.added
                while (rule.repeat.dateAfter(rule.startDate, added) <= today) {
                    transactionDao.insert(rule.occurrenceOn(rule.repeat.dateAfter(rule.startDate, added)))
                    added++
                }
                if (added != rule.added) recurringDao.update(rule.copy(added = added))
            }
        }
    }

    private fun Recurring.occurrenceOn(date: LocalDate) = Transaction(
        accountId = accountId,
        categoryId = categoryId,
        amountMinor = amountMinor,
        type = type,
        date = date,
        note = note,
        createdAt = clock.instant(),
    )

    /** Everything recorded, as CSV; read in one transaction so a save meanwhile cannot half appear. */
    suspend fun csv(currencyCode: String): String = database.withTransaction {
        budgetCsv(transactionDao.getAll(), transferDao.getAll(), accountDao.getAll(), categoryDao.getAll(), currencyCode)
    }

    suspend fun getTransfer(id: Long): Transfer? = transferDao.getById(id)

    /** Inserts a new transfer (id 0) or updates an existing one, and returns its id. */
    suspend fun saveTransfer(transfer: Transfer): Long =
        if (transfer.id == 0L) transferDao.insert(transfer) else transfer.id.also { transferDao.update(transfer) }

    suspend fun deleteTransfer(transfer: Transfer) = transferDao.delete(transfer)

    /** Puts a deleted transfer back with its original id, for undo. */
    suspend fun restoreTransfer(transfer: Transfer) {
        transferDao.insert(transfer)
    }

    suspend fun deleteTransaction(transaction: Transaction) = transactionDao.delete(transaction)

    /** Puts a deleted transaction back with its original id, for undo. */
    suspend fun restoreTransaction(transaction: Transaction) {
        transactionDao.insert(transaction)
    }

    suspend fun saveAccount(account: Account): Long {
        val trimmed = account.copy(name = account.name.trim())
        return if (trimmed.id == 0L) accountDao.insert(trimmed) else trimmed.id.also { accountDao.update(trimmed) }
    }

    suspend fun saveCategory(category: Category): Long {
        val trimmed = category.copy(name = category.name.trim())
        return if (trimmed.id == 0L) categoryDao.insert(trimmed) else trimmed.id.also { categoryDao.update(trimmed) }
    }

    /**
     * A month from now on that has no limits yet starts with the previous ones. Past months are
     * left as they were, so browsing history never changes their totals.
     */
    fun observeBudgetLines(month: YearMonth): Flow<List<BudgetLine>> =
        combine(categories, budgetDao.observeForMonth(month), observeTransactions(month), ::budgetLines)
            .onStart { if (month >= YearMonth.from(today())) budgetDao.copyLatestInto(month) }

    /** Sets a category's limit for [month]; a null or zero limit removes it. */
    suspend fun setBudget(categoryId: Long, month: YearMonth, limitMinor: Long?) {
        if (limitMinor == null || limitMinor <= 0) {
            budgetDao.delete(categoryId, month)
        } else {
            budgetDao.upsert(Budget(categoryId = categoryId, month = month, limitMinor = limitMinor))
        }
    }
}

/**
 * Lines for every active expense category, plus archived ones that still have a limit or
 * spending this month, so nothing that affects the month's totals is hidden.
 */
internal fun budgetLines(categories: List<Category>, budgets: List<Budget>, transactions: List<Transaction>): List<BudgetLine> {
    val limits = budgets.associate { it.categoryId to it.limitMinor }
    val spent = transactions
        .filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.categoryId }
        .mapValues { (_, items) -> items.sumOf { it.amountMinor } }
    return categories
        .filter { it.type == TransactionType.EXPENSE }
        .map { BudgetLine(it, limits[it.id], spent[it.id] ?: 0) }
        .filter { !it.category.archived || it.limitMinor != null || it.spentMinor > 0 }
}
