package io.github.moudjib16.sahl.feature.debts.ui

import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.feature.debts.data.Debt
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import java.io.Serializable
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Currency

/** What the debt screen holds while the user types; Serializable so SavedStateHandle keeps it. */
data class DebtForm(
    val person: String = "",
    val direction: DebtDirection = DebtDirection.OWED_TO_ME,
    val amountText: String = "",
    val date: LocalDate,
    val dueDate: LocalDate? = null,
    val note: String = "",
) : Serializable {
    fun amountMinor(currencyCode: String): Long? = MoneyFormatter.parse(amountText, currencyCode)

    /** The amount may not drop below what has already been paid back, or the debt would be repaid more than it was. */
    fun canSave(currencyCode: String, paidMinor: Long): Boolean {
        val amount = amountMinor(currencyCode) ?: 0
        return person.isNotBlank() && amount > 0 && amount >= paidMinor
    }
}

/** Minor units as the user would type them: "1500", not "1500.00". */
internal fun amountText(amountMinor: Long, currencyCode: String): String =
    BigDecimal.valueOf(amountMinor, Currency.getInstance(currencyCode).defaultFractionDigits)
        .stripTrailingZeros()
        .toPlainString()

internal fun Debt.toForm(currencyCode: String) = DebtForm(
    person = person,
    direction = direction,
    amountText = amountText(amountMinor, currencyCode),
    date = date,
    dueDate = dueDate,
    note = note.orEmpty(),
)
