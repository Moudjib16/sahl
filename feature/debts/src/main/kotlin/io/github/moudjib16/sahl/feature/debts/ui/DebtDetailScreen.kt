package io.github.moudjib16.sahl.feature.debts.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.AmountDisplay
import io.github.moudjib16.sahl.core.ui.AmountInput
import io.github.moudjib16.sahl.core.ui.AmountKeypad
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.feature.debts.R
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import io.github.moudjib16.sahl.feature.debts.data.DebtSummary
import io.github.moudjib16.sahl.feature.debts.data.Repayment
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import kotlinx.coroutines.launch

@Composable
internal fun DebtDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNavigate: (Any) -> Unit,
    viewModel: DebtDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val recordedMessage = stringResource(R.string.debts_repayment_recorded)
    val logInBudgetLabel = stringResource(R.string.debts_log_in_budget)
    val deletedMessage = stringResource(R.string.debts_repayment_deleted)
    val undoLabel = stringResource(R.string.debts_undo)

    LaunchedEffect(uiState.isGone) {
        if (uiState.isGone) onBack()
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val (message, actionLabel) = when (event) {
                is DebtDetailEvent.RepaymentRecorded -> recordedMessage to logInBudgetLabel
                is DebtDetailEvent.RepaymentDeleted -> deletedMessage to undoLabel
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(message, actionLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    when (event) {
                        is DebtDetailEvent.RepaymentRecorded -> onNavigate(event.budgetRoute)
                        is DebtDetailEvent.RepaymentDeleted -> viewModel.undo(event)
                    }
                }
            }
        }
    }

    DebtDetailContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = viewModel::deleteDebt,
        onAddRepayment = viewModel::addRepayment,
        onDeleteRepayment = viewModel::deleteRepayment,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtDetailContent(
    uiState: DebtDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: () -> Unit,
    onAddRepayment: (amountMinor: Long, date: LocalDate, note: String) -> Unit,
    onDeleteRepayment: (Repayment) -> Unit,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    var addingRepayment by rememberSaveable { mutableStateOf(false) }
    val summary = uiState.summary

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.debts_back))
                    }
                },
                title = { Text(summary?.debt?.person.orEmpty(), maxLines = 1) },
                actions = {
                    if (summary != null) {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.debts_more))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.debts_edit)) },
                                onClick = { menuOpen = false; onEdit(summary.debt.id) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.debts_delete)) },
                                onClick = { menuOpen = false; confirmingDelete = true },
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val currencyCode = uiState.currencyCode
        if (summary == null || currencyCode == null) return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "summary") {
                SummaryBlock(summary, uiState.today, currencyCode, onAddRepayment = { addingRepayment = true })
            }
            item(key = "history-title") {
                Text(
                    text = stringResource(R.string.debts_repayments),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (uiState.repayments.isEmpty()) {
                item(key = "history-empty") {
                    Text(
                        text = stringResource(R.string.debts_repayments_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            items(uiState.repayments, key = { it.id }) { repayment ->
                RepaymentRow(repayment, uiState.today, currencyCode, onDelete = { onDeleteRepayment(repayment) }, modifier = Modifier.animateItem())
            }
        }

        if (addingRepayment) {
            RepaymentSheet(
                remainingMinor = summary.remainingMinor,
                currencyCode = currencyCode,
                today = uiState.today,
                onDismiss = { addingRepayment = false },
                onRecord = { amount, date, note ->
                    onAddRepayment(amount, date, note)
                    addingRepayment = false
                },
            )
        }
        if (confirmingDelete) {
            ConfirmDialog(
                title = stringResource(R.string.debts_delete_title),
                text = stringResource(R.string.debts_delete_message),
                confirmLabel = stringResource(R.string.debts_delete),
                onConfirm = { confirmingDelete = false; onDelete() },
                onDismiss = { confirmingDelete = false },
            )
        }
    }
}

@Composable
private fun SummaryBlock(summary: DebtSummary, today: LocalDate, currencyCode: String, onAddRepayment: () -> Unit) {
    val debt = summary.debt
    val overdue = summary.isOverdue(today)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(if (debt.direction == DebtDirection.OWED_TO_ME) R.string.debts_owed_to_me else R.string.debts_i_owe),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (summary.isSettled) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SahlIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.debts_paid_off), style = MaterialTheme.typography.headlineSmall)
            }
            MoneyText(debt.amountMinor, currencyCode, style = MaterialTheme.typography.titleLarge)
        } else {
            Text(stringResource(R.string.debts_remaining), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MoneyText(
                amountMinor = summary.remainingMinor,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.displayMedium,
                color = if (debt.direction == DebtDirection.OWED_TO_ME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
        if (summary.paidMinor > 0) {
            val progress by animateFloatAsState((summary.paidMinor.toFloat() / debt.amountMinor).coerceIn(0f, 1f), SahlMotion.medium<Float>(rememberReducedMotion()), label = "repaid")
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.debts_paid_so_far, MoneyFormatter.format(summary.paidMinor, currencyCode)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.debts_of_total, MoneyFormatter.format(debt.amountMinor, currencyCode)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(R.string.debts_started, debt.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized())),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (debt.dueDate != null && !summary.isSettled) {
            Text(
                text = dueLabel(debt.dueDate, today, overdue),
                style = MaterialTheme.typography.bodyMedium,
                color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (debt.note != null) {
            Text(debt.note, style = MaterialTheme.typography.bodyLarge)
        }
        if (!summary.isSettled) {
            Button(onClick = onAddRepayment, modifier = Modifier.padding(top = 8.dp)) {
                Icon(SahlIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.debts_add_repayment), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun RepaymentRow(repayment: Repayment, today: LocalDate, currencyCode: String, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(dateLabel(repayment.date, today), style = MaterialTheme.typography.bodyLarge)
            if (repayment.note != null) {
                Text(repayment.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        MoneyText(repayment.amountMinor, currencyCode, style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onDelete) {
            Icon(SahlIcons.Delete, contentDescription = stringResource(R.string.debts_delete_repayment))
        }
    }
}

/** Takes an amount with the keypad; Record is enabled only for an amount of at least one minor unit and at most what is left. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepaymentSheet(
    remainingMinor: Long,
    currencyCode: String,
    today: LocalDate,
    onDismiss: () -> Unit,
    onRecord: (amountMinor: Long, date: LocalDate, note: String) -> Unit,
) {
    var amountText by rememberSaveable { mutableStateOf("") }
    // Epoch day rather than LocalDate, which rememberSaveable cannot store on its own.
    var epochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var note by rememberSaveable { mutableStateOf("") }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)
    val fractionDigits = Currency.getInstance(currencyCode).defaultFractionDigits
    val amount = MoneyFormatter.parse(amountText, currencyCode)
    val valid = amount != null && amount in 1..remainingMinor

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.debts_repayment_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            AmountDisplay(amountText, currencyCode)
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { pickingDate = true },
                    label = { Text(dateLabel(date, today)) },
                    leadingIcon = { Icon(SahlIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                AssistChip(
                    onClick = { amountText = amountText(remainingMinor, currencyCode) },
                    label = { Text(stringResource(R.string.debts_pay_all, MoneyFormatter.format(remainingMinor, currencyCode))) },
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.debts_note)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            if (!WindowInsets.isImeVisible) {
                AmountKeypad(
                    showSeparator = fractionDigits > 0,
                    onDigit = { amountText = AmountInput.digit(amountText, it, fractionDigits) },
                    onSeparator = { amountText = AmountInput.separator(amountText, fractionDigits) },
                    onBackspace = { amountText = AmountInput.backspace(amountText) },
                )
            }
            Button(
                onClick = { if (amount != null) onRecord(amount, date, note) },
                enabled = valid,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.debts_record))
            }
        }
    }
    if (pickingDate) {
        DateDialog(
            initial = date,
            onDismiss = { pickingDate = false },
            onConfirm = { epochDay = it.toEpochDay(); pickingDate = false },
        )
    }
}
