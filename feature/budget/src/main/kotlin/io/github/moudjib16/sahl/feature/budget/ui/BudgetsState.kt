package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.BudgetLine

enum class BudgetStatus { NO_LIMIT, ON_TRACK, NEAR_LIMIT, OVER_LIMIT }

/** Above 80% of the limit is near it, above 100% is over; whole-number math, so no rounding at the edges. */
internal fun budgetStatus(spentMinor: Long, limitMinor: Long?): BudgetStatus = when {
    limitMinor == null -> BudgetStatus.NO_LIMIT
    spentMinor > limitMinor -> BudgetStatus.OVER_LIMIT
    spentMinor * 5 > limitMinor * 4 -> BudgetStatus.NEAR_LIMIT
    else -> BudgetStatus.ON_TRACK
}

val BudgetLine.status: BudgetStatus get() = budgetStatus(spentMinor, limitMinor)

data class BudgetsUiState(
    val lines: List<BudgetLine> = emptyList(),
    val currencyCode: String = "DZD",
    val isLoading: Boolean = true,
) {
    private val limited: List<BudgetLine> get() = lines.filter { it.limitMinor != null }

    val totalLimitMinor: Long get() = limited.sumOf { it.limitMinor ?: 0 }

    /** What is left across categories that have a limit; spending elsewhere does not count against it. */
    val leftMinor: Long get() = totalLimitMinor - limited.sumOf { it.spentMinor }

    val hasLimits: Boolean get() = limited.isNotEmpty()

    /** All of the month's expenses, whether or not their category has a limit. */
    val spentMinor: Long get() = lines.sumOf { it.spentMinor }

    /** The month as a whole against the sum of its limits. */
    val totalStatus: BudgetStatus get() = budgetStatus(limited.sumOf { it.spentMinor }, totalLimitMinor.takeIf { hasLimits })
}

/** Categories with a limit first, most used first so the ones running out lead; then the rest by spending. */
internal fun List<BudgetLine>.sortedForDisplay(): List<BudgetLine> {
    val (limited, open) = partition { it.limitMinor != null }
    return limited.sortedByDescending { it.spentMinor.toDouble() / it.limitMinor!! } + open.sortedByDescending { it.spentMinor }
}
