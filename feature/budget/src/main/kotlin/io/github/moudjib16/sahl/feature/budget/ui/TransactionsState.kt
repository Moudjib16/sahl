package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountBalance
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import io.github.moudjib16.sahl.feature.budget.data.Transfer
import java.time.Instant
import java.time.LocalDate

/** One entry in a day of the list, with what it points to resolved, ready to draw. */
sealed interface DayRow {
    /** Unique across both tables, whose ids overlap. */
    val key: String
    val date: LocalDate
    val createdAt: Instant
}

data class TransactionRow(val transaction: Transaction, val category: Category, val account: Account) : DayRow {
    override val key get() = "transaction-${transaction.id}"
    override val date get() = transaction.date
    override val createdAt get() = transaction.createdAt
}

data class TransferRow(val transfer: Transfer, val from: Account, val to: Account) : DayRow {
    override val key get() = "transfer-${transfer.id}"
    override val date get() = transfer.date
    override val createdAt get() = transfer.createdAt
}

/** One day of the list; [netMinor] is how much that day changed the shown accounts' money. */
data class TransactionDay(val date: LocalDate, val netMinor: Long, val rows: List<DayRow>)

data class TransactionsUiState(
    val days: List<TransactionDay> = emptyList(),
    val incomeMinor: Long = 0,
    val expenseMinor: Long = 0,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val currencyCode: String = "DZD",
    val isLoading: Boolean = true,
) {
    val isFiltered: Boolean get() = accountId != null || categoryId != null
}

internal val Transaction.signedMinor: Long get() = if (type == TransactionType.INCOME) amountMinor else -amountMinor

/**
 * A transfer only moves money between the user's own accounts, so it counts for nothing unless
 * the list is narrowed to one of its two accounts.
 */
internal fun Transfer.signedMinor(accountId: Long?): Long = when (accountId) {
    toAccountId -> amountMinor
    fromAccountId -> -amountMinor
    else -> 0
}

/** Merges transactions and transfers, newest first, into days; [accountId] is the account filter, if any. */
internal fun transactionDays(
    transactions: List<Transaction>,
    accounts: List<AccountBalance>,
    categories: List<Category>,
    transfers: List<Transfer> = emptyList(),
    accountId: Long? = null,
): List<TransactionDay> {
    val accountsById = accounts.associate { it.account.id to it.account }
    val categoriesById = categories.associateBy { it.id }
    // Foreign keys guarantee every reference exists; skipping protects the list during a half-applied restore.
    val transactionRows = transactions.mapNotNull { transaction ->
        val category = categoriesById[transaction.categoryId] ?: return@mapNotNull null
        val account = accountsById[transaction.accountId] ?: return@mapNotNull null
        TransactionRow(transaction, category, account)
    }
    val transferRows = transfers.mapNotNull { transfer ->
        val from = accountsById[transfer.fromAccountId] ?: return@mapNotNull null
        val to = accountsById[transfer.toAccountId] ?: return@mapNotNull null
        TransferRow(transfer, from, to)
    }
    return (transactionRows + transferRows)
        .sortedWith(compareByDescending<DayRow> { it.date }.thenByDescending { it.createdAt })
        .groupBy { it.date }
        .map { (date, rows) -> TransactionDay(date, rows.sumOf { it.signedMinor(accountId) }, rows) }
}

private fun DayRow.signedMinor(accountId: Long?): Long = when (this) {
    is TransactionRow -> transaction.signedMinor
    is TransferRow -> transfer.signedMinor(accountId)
}
