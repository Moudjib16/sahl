package io.github.moudjib16.sahl.feature.debts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.ui.AmountDisplay
import io.github.moudjib16.sahl.core.ui.AmountInput
import io.github.moudjib16.sahl.core.ui.AmountKeypad
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.feature.debts.R
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import java.time.LocalDate
import java.util.Currency

@Composable
internal fun DebtEditScreen(onBack: () -> Unit, viewModel: DebtEditViewModel = hiltViewModel()) {
    LaunchedEffect(viewModel.isFinished) {
        if (viewModel.isFinished) onBack()
    }
    DebtEditContent(
        form = viewModel.form,
        currencyCode = viewModel.currencyCode,
        paidMinor = viewModel.paidMinor,
        isNew = viewModel.isNew,
        onFormChange = viewModel::update,
        onSave = viewModel::save,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DebtEditContent(
    form: DebtForm?,
    currencyCode: String?,
    paidMinor: Long,
    isNew: Boolean,
    onFormChange: (DebtForm) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.Close, contentDescription = stringResource(R.string.debts_close))
                    }
                },
                title = { Text(stringResource(if (isNew) R.string.debts_edit_new else R.string.debts_edit_existing)) },
                actions = {
                    TextButton(onClick = onSave, enabled = currencyCode != null && form?.canSave(currencyCode, paidMinor) == true) {
                        Text(stringResource(R.string.debts_save))
                    }
                },
            )
        },
    ) { padding ->
        if (form == null || currencyCode == null) return@Scaffold
        val fractionDigits = Currency.getInstance(currencyCode).defaultFractionDigits
        Column(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize()
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                DirectionToggle(form.direction) { onFormChange(form.copy(direction = it)) }
                AmountDisplay(
                    amountText = form.amountText,
                    currencyCode = currencyCode,
                    color = if (form.direction == DebtDirection.OWED_TO_ME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (paidMinor > 0) {
                    Text(
                        text = stringResource(R.string.debts_repaid_so_far, MoneyFormatter.format(paidMinor, currencyCode)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
                Fields(form, onFormChange)
            }
            // The text fields open the system keyboard; the keypad steps aside rather than stacking under it.
            if (!WindowInsets.isImeVisible) {
                AmountKeypad(
                    showSeparator = fractionDigits > 0,
                    onDigit = { onFormChange(form.copy(amountText = AmountInput.digit(form.amountText, it, fractionDigits))) },
                    onSeparator = { onFormChange(form.copy(amountText = AmountInput.separator(form.amountText, fractionDigits))) },
                    onBackspace = { onFormChange(form.copy(amountText = AmountInput.backspace(form.amountText))) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectionToggle(direction: DebtDirection, onChange: (DebtDirection) -> Unit) {
    SingleChoiceSegmentedButtonRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        listOf(DebtDirection.OWED_TO_ME to R.string.debts_owed_to_me, DebtDirection.I_OWE to R.string.debts_i_owe)
            .forEachIndexed { index, (option, label) ->
                SegmentedButton(
                    selected = direction == option,
                    onClick = { onChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                    label = { Text(stringResource(label)) },
                )
            }
    }
}

@Composable
private fun Fields(form: DebtForm, onFormChange: (DebtForm) -> Unit) {
    // Which date the picker is editing; null when closed. Saved so the dialog survives rotation.
    var pickingDue by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val today = LocalDate.now()
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = form.person,
            onValueChange = { onFormChange(form.copy(person = it)) },
            label = { Text(stringResource(R.string.debts_person)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = { pickingDue = false },
                label = { Text(dateLabel(form.date, today)) },
                leadingIcon = { Icon(SahlIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            AssistChip(
                onClick = { pickingDue = true },
                label = { Text(form.dueDate?.let { dueLabel(it, today, overdue = false) } ?: stringResource(R.string.debts_no_due_date)) },
                leadingIcon = { Icon(SahlIcons.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            if (form.dueDate != null) {
                IconButton(onClick = { onFormChange(form.copy(dueDate = null)) }) {
                    Icon(SahlIcons.Close, contentDescription = stringResource(R.string.debts_clear_due_date))
                }
            }
        }
        OutlinedTextField(
            value = form.note,
            onValueChange = { onFormChange(form.copy(note = it)) },
            label = { Text(stringResource(R.string.debts_note)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        )
    }
    pickingDue?.let { due ->
        DateDialog(
            initial = if (due) form.dueDate ?: form.date else form.date,
            onDismiss = { pickingDue = null },
            onConfirm = {
                onFormChange(if (due) form.copy(dueDate = it) else form.copy(date = it))
                pickingDue = null
            },
        )
    }
}

@Preview
@Composable
private fun DebtEditContentPreview() {
    SahlTheme {
        DebtEditContent(
            form = DebtForm(person = "Sara", amountText = "12000", date = LocalDate.of(2026, 12, 9), dueDate = LocalDate.of(2026, 12, 31)),
            currencyCode = "DZD",
            paidMinor = 0,
            isNew = true,
            onFormChange = {},
            onSave = {},
            onBack = {},
        )
    }
}
