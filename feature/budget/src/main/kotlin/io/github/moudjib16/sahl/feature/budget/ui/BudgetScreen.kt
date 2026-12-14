package io.github.moudjib16.sahl.feature.budget.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

internal enum class BudgetTab(val label: Int) {
    TRANSACTIONS(R.string.budget_tab_transactions),
    BUDGETS(R.string.budget_tab_budgets),
    STATS(R.string.budget_tab_stats),
}

@Composable
internal fun BudgetScreen(
    onAddTransaction: () -> Unit,
    onOpenTransaction: (transactionId: Long) -> Unit,
    onOpenTransfer: (transferId: Long) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    viewModel: BudgetViewModel = hiltViewModel(),
) {
    val month by viewModel.month.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.budget_transaction_deleted)
    val transferDeletedMessage = stringResource(R.string.budget_transfer_deleted)
    val context = LocalContext.current
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }
    val undoLabel = stringResource(R.string.budget_undo)

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(context.getString(it)) }
    }
    LaunchedEffect(viewModel) {
        viewModel.deleted.collect { row ->
            // A newer deletion replaces the snackbar still showing.
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (row is TransferRow) transferDeletedMessage else deletedMessage
            launch {
                if (snackbarHostState.showSnackbar(message, undoLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    viewModel.restore(row)
                }
            }
        }
    }

    BudgetContent(
        month = month,
        transactions = transactions,
        budgets = budgets,
        stats = stats,
        snackbarHostState = snackbarHostState,
        onMonthChange = viewModel::showMonth,
        onAccountFilter = viewModel::filterByAccount,
        onCategoryFilter = viewModel::filterByCategory,
        onDeleteTransaction = viewModel::delete,
        onSetLimit = viewModel::setLimit,
        onAddTransaction = onAddTransaction,
        onOpenTransaction = { row ->
            when (row) {
                is TransactionRow -> onOpenTransaction(row.transaction.id)
                is TransferRow -> onOpenTransfer(row.transfer.id)
            }
        },
        onOpenAccounts = onOpenAccounts,
        onOpenCategories = onOpenCategories,
        onOpenRecurring = onOpenRecurring,
        onExportCsv = { csvLauncher.launch("sahl-budget-${LocalDate.now()}.csv") },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BudgetContent(
    month: YearMonth,
    transactions: TransactionsUiState,
    budgets: BudgetsUiState,
    stats: StatsUiState,
    snackbarHostState: SnackbarHostState,
    onMonthChange: (YearMonth) -> Unit,
    onAccountFilter: (Long?) -> Unit,
    onCategoryFilter: (Long?) -> Unit,
    onDeleteTransaction: (DayRow) -> Unit,
    onSetLimit: (categoryId: Long, limitMinor: Long?) -> Unit,
    onAddTransaction: () -> Unit,
    onOpenTransaction: (DayRow) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onExportCsv: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(BudgetTab.TRANSACTIONS) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTransaction) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.budget_add_transaction))
            }
        },
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    navigationIcon = { BackToHomeButton() },
                    title = { MonthPicker(month, onMonthChange) },
                    actions = { BudgetMenu(onOpenAccounts, onOpenCategories, onOpenRecurring, onExportCsv) },
                )
                PrimaryTabRow(selectedTabIndex = tab.ordinal) {
                    BudgetTab.entries.forEach { entry ->
                        Tab(
                            selected = entry == tab,
                            onClick = { tab = entry },
                            text = {
                                // At large font sizes "Transactions" would break mid-word; shrink it to fit one line instead.
                                Text(
                                    text = stringResource(entry.label),
                                    maxLines = 1,
                                    autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = LocalTextStyle.current.fontSize),
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        when (tab) {
            BudgetTab.TRANSACTIONS -> TransactionsTab(
                state = transactions,
                month = month,
                onAccountFilter = onAccountFilter,
                onCategoryFilter = onCategoryFilter,
                onDelete = onDeleteTransaction,
                onOpen = onOpenTransaction,
                contentPadding = padding,
            )
            BudgetTab.BUDGETS -> BudgetsTab(
                state = budgets,
                onSetLimit = onSetLimit,
                contentPadding = padding,
            )
            BudgetTab.STATS -> StatsTab(state = stats, contentPadding = padding)
        }
    }
}

// "LLLL" is the standalone month name, which some languages spell differently from the one inside a date.
internal val MonthFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("LLLL yyyy")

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
            Text(shown.format(MonthFormat.localized()), style = MaterialTheme.typography.titleLarge)
        }
        IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
            Icon(SahlIcons.ChevronRight, contentDescription = stringResource(R.string.budget_next_month))
        }
    }
}

@Preview
@Composable
private fun BudgetContentPreview() {
    val cash = Account(id = 1, name = "Cash", type = AccountType.CASH)
    val food = Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = SwatchColors[1])
    val salary = Category(id = 2, name = "Salary", type = TransactionType.INCOME, icon = "salary", color = SwatchColors[0])
    fun row(id: Long, category: Category, amount: Long, day: Int, note: String? = null) = TransactionRow(
        Transaction(id, 1, category.id, amount, category.type, LocalDate.of(2026, 12, day), note, Instant.EPOCH),
        category,
        cash,
    )
    val days = listOf(
        TransactionDay(LocalDate.of(2026, 12, 7), -165_000, listOf(row(1, food, 120_000, 7, "Groceries"), row(2, food, 45_000, 7))),
        TransactionDay(LocalDate.of(2026, 12, 1), 8_500_000, listOf(row(3, salary, 8_500_000, 1))),
    )
    SahlTheme {
        BudgetContent(
            month = YearMonth.of(2026, 12),
            transactions = TransactionsUiState(
                days = days,
                incomeMinor = 8_500_000,
                expenseMinor = 165_000,
                accounts = listOf(cash),
                categories = listOf(food, salary),
                isLoading = false,
            ),
            budgets = BudgetsUiState(isLoading = false),
            stats = StatsUiState(isLoading = false),
            snackbarHostState = remember { SnackbarHostState() },
            onMonthChange = {},
            onAccountFilter = {},
            onCategoryFilter = {},
            onDeleteTransaction = {},
            onSetLimit = { _, _ -> },
            onAddTransaction = {},
            onOpenTransaction = {},
            onOpenAccounts = {},
            onOpenCategories = {},
            onOpenRecurring = {},
            onExportCsv = {},
        )
    }
}

/** Less frequent destinations: managing accounts, categories and recurring transactions, and the CSV export. */
@Composable
private fun BudgetMenu(onOpenAccounts: () -> Unit, onOpenCategories: () -> Unit, onOpenRecurring: () -> Unit, onExportCsv: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.budget_more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.budget_accounts)) },
                onClick = { expanded = false; onOpenAccounts() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.budget_categories)) },
                onClick = { expanded = false; onOpenCategories() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.budget_recurring)) },
                onClick = { expanded = false; onOpenRecurring() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.budget_export_csv)) },
                onClick = { expanded = false; onExportCsv() },
            )
        }
    }
}
