package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SwipeDismissThresholdHaptics
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
internal fun TransactionsTab(
    state: TransactionsUiState,
    month: YearMonth,
    onAccountFilter: (Long?) -> Unit,
    onCategoryFilter: (Long?) -> Unit,
    onDelete: (DayRow) -> Unit,
    onOpen: (DayRow) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(Modifier.padding(contentPadding)) {
        MonthTotals(state)
        Filters(state, onAccountFilter, onCategoryFilter)
        when {
            state.isLoading -> Unit
            state.days.isEmpty() && state.isFiltered -> EmptyState(
                title = stringResource(R.string.budget_empty_filtered_title),
                message = stringResource(R.string.budget_empty_filtered_message),
            )
            state.days.isEmpty() -> EmptyState(
                title = stringResource(R.string.budget_empty_transactions_title, month.format(MonthFormat.localized())),
                message = stringResource(R.string.budget_empty_transactions_message),
            )
            else -> TransactionList(state, onDelete, onOpen)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthTotals(state: TransactionsUiState) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Total(stringResource(R.string.budget_income), state.incomeMinor, state.currencyCode, MaterialTheme.colorScheme.primary)
        Total(stringResource(R.string.budget_spent), state.expenseMinor, state.currencyCode, MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Total(label: String, amountMinor: Long, currencyCode: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(amountMinor, currencyCode, style = MaterialTheme.typography.titleLarge, color = color)
    }
}

@Composable
private fun Filters(state: TransactionsUiState, onAccountFilter: (Long?) -> Unit, onCategoryFilter: (Long?) -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterDropdown(
            allLabel = stringResource(R.string.budget_all_accounts),
            options = state.accounts.map { it.id to it.name },
            selectedId = state.accountId,
            onSelect = onAccountFilter,
        )
        FilterDropdown(
            allLabel = stringResource(R.string.budget_all_categories),
            options = state.categories.map { it.id to it.name },
            selectedId = state.categoryId,
            onSelect = onCategoryFilter,
        )
    }
}

/** A chip naming the current choice; tapping it opens the options, with "all" first. */
@Composable
private fun FilterDropdown(allLabel: String, options: List<Pair<Long, String>>, selectedId: Long?, onSelect: (Long?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selectedId != null,
            onClick = { expanded = true },
            label = { Text(options.firstOrNull { it.first == selectedId }?.second ?: allLabel) },
            trailingIcon = { Icon(SahlIcons.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(allLabel) }, onClick = { onSelect(null); expanded = false })
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
}

@Composable
private fun TransactionList(state: TransactionsUiState, onDelete: (DayRow) -> Unit, onOpen: (DayRow) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        state.days.forEach { day ->
            item(key = "day-${day.date}") {
                DayHeader(day, state.currencyCode, Modifier.animateItem())
            }
            items(day.rows, key = { it.key }) { row ->
                SwipeToDeleteRow(
                    onDelete = { onDelete(row) },
                    modifier = Modifier.animateItem(),
                ) {
                    when (row) {
                        is TransactionRow -> TransactionItem(row, state.currencyCode) { onOpen(row) }
                        is TransferRow -> TransferItem(row, state.accountId, state.currencyCode) { onOpen(row) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(day: TransactionDay, currencyCode: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayLabel(day.date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        MoneyText(day.netMinor, currencyCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    SwipeDismissThresholdHaptics(state)
    val deleteLabel = stringResource(R.string.budget_delete)
    SwipeToDismissBox(
        state = state,
        modifier = modifier.semantics {
            // Swipes are invisible to TalkBack, so delete is also offered as a custom action.
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(SahlIcons.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
        onDismiss = { if (it == SwipeToDismissBoxValue.EndToStart) onDelete() },
    ) {
        content()
    }
}

@Composable
private fun TransactionItem(row: TransactionRow, currencyCode: String, onClick: () -> Unit) {
    val transaction = row.transaction
    val colors = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { CategoryBadge(row.category.icon, Color(row.category.color)) },
        headlineContent = { Text(row.category.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(
                text = listOfNotNull(row.account.name, transaction.note).joinToString(" · "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            MoneyText(
                amountMinor = transaction.signedMinor,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.titleMedium,
                color = if (transaction.type == TransactionType.INCOME) colors.primary else colors.onSurface,
            )
        },
        colors = ListItemDefaults.colors(containerColor = colors.surface),
    )
}

/** "Cash → Bank". The amount is signed only when the list is narrowed to one of the two accounts. */
@Composable
private fun TransferItem(row: TransferRow, accountId: Long?, currencyCode: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val signed = row.transfer.signedMinor(accountId)
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Badge(SahlIcons.Swap, colors.surfaceContainerHighest) },
        headlineContent = { Text("${row.from.name} → ${row.to.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(row.transfer.note ?: stringResource(R.string.budget_transfer), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            MoneyText(
                amountMinor = if (signed == 0L) row.transfer.amountMinor else signed,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.titleMedium,
                color = if (signed > 0) colors.primary else colors.onSurfaceVariant,
            )
        },
        colors = ListItemDefaults.colors(containerColor = colors.surface),
    )
}

/** The category's icon on a tile of its color, with the icon in black or white for contrast. */
@Composable
internal fun CategoryBadge(icon: String, color: Color, modifier: Modifier = Modifier) {
    Badge(categoryIcon(icon), color, modifier)
}

@Composable
private fun Badge(icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(color, CutCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (color.luminance() > 0.4f) Color.Black else Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

private val DayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM")

@Composable
private fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.budget_today)
        today.minusDays(1) -> stringResource(R.string.budget_yesterday)
        else -> date.format(DayFormat.localized())
    }
}
