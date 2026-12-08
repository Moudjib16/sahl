package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.LocalDate
import java.time.YearMonth

data class CategorySpend(val category: Category, val amountMinor: Long)

data class MonthTotals(val month: YearMonth, val incomeMinor: Long, val expenseMinor: Long)

/** The total of all accounts at the end of one day. */
data class DayBalance(val date: LocalDate, val balanceMinor: Long)

data class StatsUiState(
    val spending: List<CategorySpend> = emptyList(),
    val months: List<MonthTotals> = emptyList(),
    val balances: List<DayBalance> = emptyList(),
    val currencyCode: String = "DZD",
    val isLoading: Boolean = true,
) {
    val spentMinor: Long get() = spending.sumOf { it.amountMinor }
    val isEmpty: Boolean get() = months.all { it.incomeMinor == 0L && it.expenseMinor == 0L }
}

/** How many months the income and expenses chart covers, ending with the month shown. */
internal const val STATS_MONTHS = 6

/** The month's expenses per category, largest first; categories with nothing spent are left out. */
internal fun categorySpending(monthTransactions: List<Transaction>, categories: List<Category>): List<CategorySpend> {
    val byId = categories.associateBy { it.id }
    return monthTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.categoryId }
        .mapNotNull { (id, items) -> byId[id]?.let { CategorySpend(it, items.sumOf { item -> item.amountMinor }) } }
        .sortedByDescending { it.amountMinor }
}

/** Income and expense totals for each of [months], including months with nothing recorded. */
internal fun monthTotals(transactions: List<Transaction>, months: List<YearMonth>): List<MonthTotals> {
    val byMonth = transactions.groupBy { YearMonth.from(it.date) }
    return months.map { month ->
        val items = byMonth[month].orEmpty()
        MonthTotals(
            month = month,
            incomeMinor = items.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
            expenseMinor = items.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
        )
    }
}

/**
 * End-of-day totals for [month], starting from [startBalanceMinor] (the total before the month),
 * up to [today] so the current month's line does not run flat into the future.
 */
internal fun dailyBalances(startBalanceMinor: Long, monthTransactions: List<Transaction>, month: YearMonth, today: LocalDate): List<DayBalance> {
    val lastDay = minOf(month.atEndOfMonth(), today)
    if (lastDay < month.atDay(1)) return emptyList()
    val netByDay = monthTransactions.groupBy { it.date }.mapValues { (_, items) -> items.sumOf { it.signedMinor } }
    var balance = startBalanceMinor
    return generateSequence(month.atDay(1)) { it.plusDays(1) }
        .takeWhile { it <= lastDay }
        .map { day ->
            balance += netByDay[day] ?: 0
            DayBalance(day, balance)
        }
        .toList()
}
