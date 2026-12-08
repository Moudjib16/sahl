package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountBalance
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.LocalDate

/** A transaction with the account and category it points to, ready to draw. */
data class TransactionRow(val transaction: Transaction, val category: Category, val account: Account)

/** One day of the list; [netMinor] is that day's income minus its expenses. */
data class TransactionDay(val date: LocalDate, val netMinor: Long, val rows: List<TransactionRow>)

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

/** Groups transactions, already newest first, into days that keep that order. */
internal fun transactionDays(
    transactions: List<Transaction>,
    accounts: List<AccountBalance>,
    categories: List<Category>,
): List<TransactionDay> {
    val accountsById = accounts.associate { it.account.id to it.account }
    val categoriesById = categories.associateBy { it.id }
    return transactions
        .mapNotNull { transaction ->
            // Foreign keys guarantee both exist; skipping protects the list during a half-applied restore.
            val category = categoriesById[transaction.categoryId] ?: return@mapNotNull null
            val account = accountsById[transaction.accountId] ?: return@mapNotNull null
            TransactionRow(transaction, category, account)
        }
        .groupBy { it.transaction.date }
        .map { (date, rows) -> TransactionDay(date, rows.sumOf { it.transaction.signedMinor }, rows) }
}
