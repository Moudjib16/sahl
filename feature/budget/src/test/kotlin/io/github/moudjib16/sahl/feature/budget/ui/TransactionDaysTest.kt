package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountBalance
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TransactionDaysTest {
    private val cash = AccountBalance(Account(id = 1, name = "Cash", type = AccountType.CASH), balanceMinor = 0)
    private val food = Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = 0)
    private val salary = Category(id = 2, name = "Salary", type = TransactionType.INCOME, icon = "salary", color = 0)

    private fun transaction(id: Long, category: Category, amountMinor: Long, day: Int) =
        Transaction(id, 1, category.id, amountMinor, category.type, LocalDate.of(2026, 12, day), null, Instant.EPOCH)

    @Test
    fun groupsByDayKeepingOrderWithIncomeMinusExpensesAsTheNet() {
        val days = transactionDays(
            listOf(
                transaction(1, food, 1_500, day = 7),
                transaction(2, salary, 10_000, day = 7),
                transaction(3, food, 700, day = 3),
            ),
            listOf(cash),
            listOf(food, salary),
        )

        assertEquals(listOf(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 3)), days.map { it.date })
        assertEquals(listOf(8_500L, -700L), days.map { it.netMinor })
        assertEquals(listOf(1L, 2L), days.first().rows.map { it.transaction.id })
    }
}
