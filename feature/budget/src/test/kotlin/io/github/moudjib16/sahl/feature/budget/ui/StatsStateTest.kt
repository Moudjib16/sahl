package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class StatsStateTest {
    private val food = Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = 0)
    private val rent = Category(id = 2, name = "Rent", type = TransactionType.EXPENSE, icon = "home", color = 0)
    private val salary = Category(id = 3, name = "Salary", type = TransactionType.INCOME, icon = "salary", color = 0)

    private fun t(category: Category, amountMinor: Long, date: String) =
        Transaction(accountId = 1, categoryId = category.id, amountMinor = amountMinor, type = category.type, date = LocalDate.parse(date), createdAt = Instant.EPOCH)

    @Test
    fun spendingIsGroupedByCategoryLargestFirstWithoutIncome() {
        val spending = categorySpending(
            listOf(t(food, 1_000, "2026-12-01"), t(rent, 30_000, "2026-12-02"), t(food, 500, "2026-12-03"), t(salary, 90_000, "2026-12-01")),
            listOf(food, rent, salary),
        )

        assertEquals(listOf("Rent" to 30_000L, "Food" to 1_500L), spending.map { it.category.name to it.amountMinor })
    }

    @Test
    fun monthTotalsKeepEmptyMonths() {
        val totals = monthTotals(
            listOf(t(salary, 90_000, "2026-10-28"), t(food, 1_000, "2026-12-05")),
            listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)),
        )

        assertEquals(listOf(90_000L to 0L, 0L to 0L, 0L to 1_000L), totals.map { it.incomeMinor to it.expenseMinor })
    }

    @Test
    fun dailyBalancesRunFromTheStartingTotalAndStopAtToday() {
        val balances = dailyBalances(
            startBalanceMinor = 10_000,
            monthTransactions = listOf(t(salary, 5_000, "2026-12-02"), t(food, 2_000, "2026-12-02"), t(food, 1_000, "2026-12-04")),
            month = YearMonth.of(2026, 12),
            today = LocalDate.parse("2026-12-04"),
        )

        assertEquals(listOf(10_000L, 13_000L, 13_000L, 12_000L), balances.map { it.balanceMinor })
    }

    @Test
    fun aFutureMonthHasNoBalanceLine() {
        assertEquals(emptyList<DayBalance>(), dailyBalances(0, emptyList(), YearMonth.of(2027, 1), LocalDate.parse("2026-12-08")))
    }
}
