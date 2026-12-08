package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.io.Serializable
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Currency

/** What the transaction screen holds while the user types; Serializable so SavedStateHandle keeps it. */
data class TransactionForm(
    val amountText: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val categoryId: Long = 0,
    val accountId: Long = 0,
    val date: LocalDate,
    val note: String = "",
) : Serializable {
    fun amountMinor(currencyCode: String): Long? = MoneyFormatter.parse(amountText, currencyCode)

    fun canSave(currencyCode: String): Boolean =
        (amountMinor(currencyCode) ?: 0) > 0 && categoryId != 0L && accountId != 0L
}

/** Minor units as the user would type them: "1500", not "1500.00". */
internal fun amountText(amountMinor: Long, currencyCode: String): String =
    BigDecimal.valueOf(amountMinor, Currency.getInstance(currencyCode).defaultFractionDigits)
        .stripTrailingZeros()
        .toPlainString()

internal fun Transaction.toForm(currencyCode: String): TransactionForm = TransactionForm(
    amountText = amountText(amountMinor, currencyCode),
    type = type,
    categoryId = categoryId,
    accountId = accountId,
    date = date,
    note = note.orEmpty(),
)

/** Applies the form to [original], or builds a new transaction; call only when [TransactionForm.canSave]. */
internal fun TransactionForm.toTransaction(original: Transaction?, currencyCode: String, now: Instant): Transaction {
    val base = original ?: Transaction(accountId = accountId, categoryId = categoryId, amountMinor = 0, type = type, date = date, createdAt = now)
    return base.copy(
        accountId = accountId,
        categoryId = categoryId,
        amountMinor = requireNotNull(amountMinor(currencyCode)),
        type = type,
        date = date,
        note = note.trim().ifEmpty { null },
    )
}
