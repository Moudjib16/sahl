package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Recurring
import io.github.moudjib16.sahl.feature.budget.data.Repeat
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun RecurringScreen(onBack: () -> Unit, viewModel: RecurringViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RecurringContent(state = state, onBack = onBack, onStop = viewModel::stop)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecurringContent(state: RecurringUiState?, onBack: () -> Unit, onStop: (Recurring) -> Unit) {
    // An id rather than the rule, so the open dialog survives rotation.
    var stoppingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.budget_back))
                    }
                },
                title = { Text(stringResource(R.string.budget_recurring)) },
            )
        },
    ) { padding ->
        if (state == null) return@Scaffold
        if (state.rows.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.budget_recurring_empty_title),
                message = stringResource(R.string.budget_recurring_empty_message),
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            items(state.rows, key = { it.rule.id }) { row ->
                RecurringItem(row, state.currencyCode, onStop = { stoppingId = row.rule.id }, modifier = Modifier.animateItem())
            }
        }

        state.rows.firstOrNull { it.rule.id == stoppingId }?.let { row ->
            AlertDialog(
                onDismissRequest = { stoppingId = null },
                title = { Text(stringResource(R.string.budget_recurring_stop_title)) },
                text = { Text(stringResource(R.string.budget_recurring_stop_message, row.category.name)) },
                confirmButton = {
                    TextButton(onClick = { onStop(row.rule); stoppingId = null }) {
                        Text(stringResource(R.string.budget_recurring_stop))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { stoppingId = null }) { Text(stringResource(R.string.budget_cancel)) }
                },
            )
        }
    }
}

@Composable
private fun RecurringItem(row: RecurringRow, currencyCode: String, onStop: () -> Unit, modifier: Modifier = Modifier) {
    val rule = row.rule
    val colors = MaterialTheme.colorScheme
    ListItem(
        modifier = modifier,
        leadingContent = { CategoryBadge(row.category.icon, Color(row.category.color)) },
        headlineContent = {
            MoneyText(
                amountMinor = if (rule.type == TransactionType.INCOME) rule.amountMinor else -rule.amountMinor,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.titleMedium,
                color = if (rule.type == TransactionType.INCOME) colors.primary else colors.onSurface,
            )
        },
        overlineContent = { Text(listOfNotNull(row.category.name, rule.note).joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(
                text = stringResource(
                    R.string.budget_recurring_next,
                    stringResource(repeatLabel(rule.repeat)),
                    rule.nextDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized()),
                    row.account.name,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            TextButton(onClick = onStop) { Text(stringResource(R.string.budget_recurring_stop)) }
        },
    )
}

@Preview
@Composable
private fun RecurringContentPreview() {
    val cash = Account(id = 1, name = "Cash", type = AccountType.CASH)
    val home = Category(id = 1, name = "Rent", type = TransactionType.EXPENSE, icon = "home", color = SwatchColors[3])
    val salary = Category(id = 2, name = "Salary", type = TransactionType.INCOME, icon = "salary", color = SwatchColors[0])
    fun rule(id: Long, category: Category, amount: Long, repeat: Repeat) = RecurringRow(
        Recurring(id, 1, category.id, amount, category.type, null, repeat, LocalDate.of(2026, 1, 31), added = 11),
        category,
        cash,
    )
    SahlTheme {
        RecurringContent(
            state = RecurringUiState(
                rows = listOf(rule(1, home, 3_000_000, Repeat.MONTHLY), rule(2, salary, 8_500_000, Repeat.MONTHLY)),
                currencyCode = "DZD",
            ),
            onBack = {},
            onStop = {},
        )
    }
}
