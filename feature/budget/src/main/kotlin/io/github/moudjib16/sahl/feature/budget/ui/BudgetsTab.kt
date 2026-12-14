package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.BudgetLine

@Composable
internal fun BudgetsTab(
    state: BudgetsUiState,
    onSetLimit: (categoryId: Long, limitMinor: Long?) -> Unit,
    contentPadding: PaddingValues,
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    if (state.isLoading) return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = contentPadding.calculateTopPadding(), bottom = 88.dp),
    ) {
        item(key = "summary") {
            if (state.hasLimits) {
                Summary(state, Modifier.animateItem())
            } else {
                EmptyState(
                    title = stringResource(R.string.budget_empty_budgets_title),
                    message = stringResource(R.string.budget_empty_budgets_message),
                    modifier = Modifier.animateItem(),
                )
            }
        }
        items(state.lines, key = { it.category.id }) { line ->
            BudgetRow(line, state.currencyCode, onClick = { editingId = line.category.id }, Modifier.animateItem())
        }
    }
    state.lines.firstOrNull { it.category.id == editingId }?.let { line ->
        LimitDialog(
            line = line,
            currencyCode = state.currencyCode,
            onDismiss = { editingId = null },
            onSave = { onSetLimit(line.category.id, it); editingId = null },
        )
    }
}

@Composable
private fun Summary(state: BudgetsUiState, modifier: Modifier = Modifier) {
    val over = state.leftMinor < 0
    Column(modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(if (over) R.string.budget_over_by else R.string.budget_left_this_month),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MoneyText(
            amountMinor = if (over) -state.leftMinor else state.leftMinor,
            currencyCode = state.currencyCode,
            style = MaterialTheme.typography.headlineMedium,
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.budget_of_total, MoneyFormatter.format(state.totalLimitMinor, state.currencyCode)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BudgetRow(line: BudgetLine, currencyCode: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val limit = line.limitMinor
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(line.category.icon, Color(line.category.color))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(line.category.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                MoneyText(line.spentMinor, currencyCode, style = MaterialTheme.typography.titleMedium)
            }
            if (limit == null) {
                Text(
                    text = stringResource(R.string.budget_no_limit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LimitProgress(line, limit)
                Text(
                    text = limitCaption(line, limit, currencyCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor(line.status),
                )
            }
        }
    }
}

@Composable
private fun LimitProgress(line: BudgetLine, limit: Long) {
    // Display only: the bar's fill is the one place a fraction is needed, and it never feeds back into money.
    val target = (line.spentMinor.toFloat() / limit).coerceIn(0f, 1f)
    val progress by animateFloatAsState(target, SahlMotion.progress<Float>(rememberReducedMotion()), label = "budgetProgress")
    LinearProgressIndicator(
        progress = { progress },
        color = statusColor(line.status),
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun statusColor(status: BudgetStatus): Color = when (status) {
    BudgetStatus.OVER_LIMIT -> MaterialTheme.colorScheme.error
    BudgetStatus.NEAR_LIMIT -> MaterialTheme.colorScheme.tertiary
    BudgetStatus.ON_TRACK, BudgetStatus.NO_LIMIT -> MaterialTheme.colorScheme.primary
}

@Composable
private fun limitCaption(line: BudgetLine, limit: Long, currencyCode: String): String {
    val left = limit - line.spentMinor
    return if (left >= 0) {
        stringResource(R.string.budget_left_of_limit, MoneyFormatter.format(left, currencyCode), MoneyFormatter.format(limit, currencyCode))
    } else {
        stringResource(R.string.budget_over_limit, MoneyFormatter.format(-left, currencyCode), MoneyFormatter.format(limit, currencyCode))
    }
}

@Composable
private fun LimitDialog(line: BudgetLine, currencyCode: String, onDismiss: () -> Unit, onSave: (Long?) -> Unit) {
    var text by rememberSaveable { mutableStateOf(line.limitMinor?.let { amountText(it, currencyCode) }.orEmpty()) }
    val limit = MoneyFormatter.parse(text, currencyCode)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budget_limit_for, line.category.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.budget_monthly_limit)) },
                    suffix = { Text(currencyCode) },
                    isError = text.isNotBlank() && limit == null,
                    supportingText = if (text.isNotBlank() && limit == null) {
                        { Text(stringResource(R.string.budget_invalid_amount)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (line.limitMinor != null) {
                    TextButton(onClick = { onSave(null) }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.budget_remove_limit))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(limit) }, enabled = (limit ?: 0) > 0) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}
