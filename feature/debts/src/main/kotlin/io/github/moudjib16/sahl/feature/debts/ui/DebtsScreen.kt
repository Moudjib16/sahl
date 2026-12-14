package io.github.moudjib16.sahl.feature.debts.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.feature.debts.R
import io.github.moudjib16.sahl.feature.debts.data.Debt
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import io.github.moudjib16.sahl.feature.debts.data.DebtSummary
import io.github.moudjib16.sahl.feature.debts.data.PersonBalance
import java.time.Instant
import java.time.LocalDate

@Composable
internal fun DebtsScreen(onAdd: (DebtDirection) -> Unit, onOpen: (Long) -> Unit, viewModel: DebtsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DebtsContent(
        uiState = uiState,
        onSelectView = viewModel::selectView,
        onShowSettled = viewModel::setShowSettled,
        onAdd = onAdd,
        onOpen = onOpen,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtsContent(
    uiState: DebtsUiState,
    onSelectView: (DebtsView) -> Unit,
    onShowSettled: (Boolean) -> Unit,
    onAdd: (DebtDirection) -> Unit,
    onOpen: (Long) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(navigationIcon = { BackToHomeButton() }, title = { Text(stringResource(R.string.debts_title)) }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAdd(if (uiState.view == DebtsView.I_OWE) DebtDirection.I_OWE else DebtDirection.OWED_TO_ME) },
            ) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.debts_new))
            }
        },
    ) { padding ->
        val currencyCode = uiState.currencyCode ?: return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") {
                Header(uiState, currencyCode, onSelectView, onShowSettled)
            }
            val isEmpty = if (uiState.view == DebtsView.PEOPLE) uiState.people.isEmpty() else uiState.debts.isEmpty()
            if (isEmpty) {
                item(key = "empty") { EmptyList(uiState) }
            }
            items(uiState.debts, key = { "debt-${it.debt.id}" }) { summary ->
                DebtRow(summary, uiState.today, currencyCode, onClick = { onOpen(summary.debt.id) }, modifier = Modifier.animateItem())
            }
            items(uiState.people, key = { "person-${it.person.lowercase()}" }) { balance ->
                PersonRow(balance, currencyCode, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun Header(uiState: DebtsUiState, currencyCode: String, onSelectView: (DebtsView) -> Unit, onShowSettled: (Boolean) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TotalTile(
                label = stringResource(R.string.debts_owed_to_me),
                amountMinor = uiState.owedToMeMinor,
                currencyCode = currencyCode,
                selected = !uiState.showSettled && uiState.view == DebtsView.OWED_TO_ME,
                onClick = { onSelectView(DebtsView.OWED_TO_ME) },
                modifier = Modifier.weight(1f),
            )
            TotalTile(
                label = stringResource(R.string.debts_i_owe),
                amountMinor = uiState.iOweMinor,
                currencyCode = currencyCode,
                selected = !uiState.showSettled && uiState.view == DebtsView.I_OWE,
                onClick = { onSelectView(DebtsView.I_OWE) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.debts_net), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MoneyText(
                amountMinor = uiState.netMinor,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.titleMedium,
                color = if (uiState.netMinor > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val people = uiState.view == DebtsView.PEOPLE
            FilterChip(
                selected = people,
                onClick = { onSelectView(if (people) DebtsView.OWED_TO_ME else DebtsView.PEOPLE) },
                label = { Text(stringResource(R.string.debts_people)) },
            )
            if (!people) {
                FilterChip(
                    selected = uiState.showSettled,
                    onClick = { onShowSettled(!uiState.showSettled) },
                    label = { Text(stringResource(R.string.debts_settled)) },
                )
            }
        }
    }
}

/** A total that also picks which direction the list shows; the picked one is filled. */
@Composable
private fun TotalTile(
    label: String,
    amountMinor: Long,
    currencyCode: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { role = Role.Tab },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            MoneyText(amountMinor, currencyCode, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DebtRow(summary: DebtSummary, today: LocalDate, currencyCode: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val debt = summary.debt
    val overdue = summary.isOverdue(today)
    val partlyPaid = !summary.isSettled && summary.paidMinor > 0
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(debt.person, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                MoneyText(
                    amountMinor = if (summary.isSettled) debt.amountMinor else summary.remainingMinor,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (debt.direction == DebtDirection.OWED_TO_ME && !summary.isSettled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            val secondary = when {
                summary.isSettled -> stringResource(R.string.debts_paid_off)
                debt.dueDate != null -> dueLabel(debt.dueDate, today, overdue)
                else -> dateLabel(debt.date, today)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (partlyPaid) {
                    Text(
                        text = stringResource(R.string.debts_of_total, MoneyFormatter.format(debt.amountMinor, currencyCode)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (partlyPaid) {
                val progress by animateFloatAsState(summary.paidMinor.toFloat() / debt.amountMinor, SahlMotion.medium<Float>(rememberReducedMotion()), label = "repaid")
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun PersonRow(balance: PersonBalance, currencyCode: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(balance.person, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val amount = MoneyFormatter.format(kotlin.math.abs(balance.netMinor), currencyCode)
            val summary = when {
                balance.netMinor > 0 -> stringResource(R.string.debts_person_owes_you, amount)
                balance.netMinor < 0 -> stringResource(R.string.debts_you_owe_person, amount)
                else -> stringResource(R.string.debts_even)
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyLarge,
                color = if (balance.netMinor > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = pluralStringResource(R.plurals.debts_open_count, balance.openCount, balance.openCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyList(uiState: DebtsUiState) {
    val (title, message) = when {
        uiState.view == DebtsView.PEOPLE -> R.string.debts_empty_people_title to R.string.debts_empty_people_message
        uiState.showSettled -> R.string.debts_empty_settled_title to R.string.debts_empty_settled_message
        uiState.view == DebtsView.I_OWE -> R.string.debts_empty_owe_title to R.string.debts_empty_owe_message
        else -> R.string.debts_empty_owed_title to R.string.debts_empty_owed_message
    }
    EmptyState(title = stringResource(title), message = stringResource(message))
}

@Preview
@Composable
private fun DebtsContentPreview() {
    val today = LocalDate.of(2026, 12, 9)
    fun debt(id: Long, person: String, direction: DebtDirection, amount: Long, paid: Long, due: LocalDate?) = DebtSummary(
        Debt(id = id, person = person, direction = direction, amountMinor = amount, date = today.minusDays(10), dueDate = due, createdAt = Instant.EPOCH),
        paid,
    )
    SahlTheme {
        DebtsContent(
            uiState = DebtsUiState(
                currencyCode = "DZD",
                today = today,
                owedToMeMinor = 1_200_000,
                iOweMinor = 300_000,
                debts = listOf(
                    debt(1, "Sara", DebtDirection.OWED_TO_ME, 1_000_000, 400_000, today.minusDays(2)),
                    debt(2, "Yacine", DebtDirection.OWED_TO_ME, 600_000, 0, today.plusDays(12)),
                ),
            ),
            onSelectView = {},
            onShowSettled = {},
            onAdd = {},
            onOpen = {},
        )
    }
}
