package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.feature.budget.R
import java.time.YearMonth
import java.time.format.DateTimeFormatter

internal enum class BudgetTab(val label: Int) {
    TRANSACTIONS(R.string.budget_tab_transactions),
    BUDGETS(R.string.budget_tab_budgets),
    STATS(R.string.budget_tab_stats),
}

@Composable
internal fun BudgetScreen(viewModel: BudgetViewModel = hiltViewModel()) {
    val month by viewModel.month.collectAsStateWithLifecycle()
    BudgetContent(month = month, onMonthChange = viewModel::showMonth)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BudgetContent(month: YearMonth, onMonthChange: (YearMonth) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(BudgetTab.TRANSACTIONS) }
    Scaffold(
        topBar = {
            Column {
                CenterAlignedTopAppBar(title = { MonthPicker(month, onMonthChange) })
                PrimaryTabRow(selectedTabIndex = tab.ordinal) {
                    BudgetTab.entries.forEach { entry ->
                        Tab(
                            selected = entry == tab,
                            onClick = { tab = entry },
                            text = { Text(stringResource(entry.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val monthName = month.format(MonthFormat)
        val (title, message) = when (tab) {
            BudgetTab.TRANSACTIONS -> stringResource(R.string.budget_empty_transactions_title, monthName) to
                stringResource(R.string.budget_empty_transactions_message)
            BudgetTab.BUDGETS -> stringResource(R.string.budget_empty_budgets_title) to
                stringResource(R.string.budget_empty_budgets_message)
            BudgetTab.STATS -> stringResource(R.string.budget_empty_stats_title) to
                stringResource(R.string.budget_empty_stats_message)
        }
        EmptyState(title = title, message = message, modifier = Modifier.padding(padding))
    }
}

// "LLLL" is the standalone month name, which some languages spell differently from the one inside a date.
private val MonthFormat = DateTimeFormatter.ofPattern("LLLL yyyy")

@Composable
private fun MonthPicker(month: YearMonth, onMonthChange: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
            Icon(SahlIcons.ChevronLeft, contentDescription = stringResource(R.string.budget_previous_month))
        }
        // The label slides the way the months move, so the direction of travel is visible.
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val forward = targetState > initialState
                slideInHorizontally { if (forward) it else -it } togetherWith slideOutHorizontally { if (forward) -it else it }
            },
            label = "month",
        ) { shown ->
            Text(shown.format(MonthFormat), style = MaterialTheme.typography.titleLarge)
        }
        IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
            Icon(SahlIcons.ChevronRight, contentDescription = stringResource(R.string.budget_next_month))
        }
    }
}

@Preview
@Composable
private fun BudgetContentPreview() {
    SahlTheme {
        BudgetContent(month = YearMonth.of(2026, 12), onMonthChange = {})
    }
}
