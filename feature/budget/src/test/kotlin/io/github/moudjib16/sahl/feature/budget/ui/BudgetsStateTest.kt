package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.BudgetLine
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetsStateTest {
    private fun line(name: String, limit: Long?, spent: Long) =
        BudgetLine(Category(name = name, type = TransactionType.EXPENSE, icon = "other", color = 0), limit, spent)

    @Test
    fun statusChangesJustPastEightyAndOneHundredPercent() {
        assertEquals(BudgetStatus.NO_LIMIT, line("a", null, 500).status)
        assertEquals(BudgetStatus.ON_TRACK, line("a", 10_000, 8_000).status)
        assertEquals(BudgetStatus.NEAR_LIMIT, line("a", 10_000, 8_001).status)
        assertEquals(BudgetStatus.NEAR_LIMIT, line("a", 10_000, 10_000).status)
        assertEquals(BudgetStatus.OVER_LIMIT, line("a", 10_000, 10_001).status)
    }

    @Test
    fun leftCountsOnlyCategoriesWithALimit() {
        val state = BudgetsUiState(listOf(line("food", 20_000, 7_500), line("rent", 50_000, 60_000), line("other", null, 9_999)))

        assertEquals(70_000L, state.totalLimitMinor)
        assertEquals(2_500L, state.leftMinor)
        assertEquals(77_499L, state.spentMinor)
        assertEquals(BudgetStatus.NEAR_LIMIT, state.totalStatus)
    }

    @Test
    fun aMonthWithoutLimitsHasNoStatus() {
        assertEquals(BudgetStatus.NO_LIMIT, BudgetsUiState(listOf(line("other", null, 9_999))).totalStatus)
    }

    @Test
    fun limitedCategoriesComeFirstByShareUsed() {
        val sorted = listOf(line("open", null, 9_000), line("half", 100, 50), line("over", 100, 150), line("open small", null, 10))
            .sortedForDisplay()

        assertEquals(listOf("over", "half", "open", "open small"), sorted.map { it.category.name })
    }
}
