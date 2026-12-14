package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.AmountDisplay
import io.github.moudjib16.sahl.core.ui.AmountInput
import io.github.moudjib16.sahl.core.ui.AmountKeypad
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Repeat
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency

@Composable
internal fun TransactionEditScreen(onBack: () -> Unit, viewModel: TransactionEditViewModel = hiltViewModel()) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel.isFinished) {
        if (viewModel.isFinished) onBack()
    }
    TransactionEditContent(
        form = viewModel.form,
        currencyCode = viewModel.currencyCode,
        accounts = accounts.map { it.account },
        categories = categories,
        isNew = viewModel.isNew,
        onFormChange = viewModel::update,
        onSave = viewModel::save,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TransactionEditContent(
    form: TransactionForm?,
    currencyCode: String?,
    accounts: List<Account>,
    categories: List<Category>,
    isNew: Boolean,
    onFormChange: (TransactionForm) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.Close, contentDescription = stringResource(R.string.budget_close))
                    }
                },
                title = {
                    val title = when {
                        isNew -> R.string.budget_new_transaction
                        form?.isTransfer == true -> R.string.budget_edit_transfer
                        else -> R.string.budget_edit_transaction
                    }
                    Text(stringResource(title))
                },
                actions = {
                    TextButton(onClick = onSave, enabled = currencyCode != null && form?.canSave(currencyCode) == true) {
                        Text(stringResource(R.string.budget_save))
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
                TypeToggle(form, isNew) { type ->
                    if (type == null) {
                        val validTo = form.toAccountId.takeIf { id ->
                            id != 0L && id != form.accountId && accounts.any { !it.archived && it.id == id }
                        } ?: accounts.firstOrNull { !it.archived && it.id != form.accountId }?.id ?: 0L
                        onFormChange(form.copy(isTransfer = true, toAccountId = validTo, repeat = null))
                    } else {
                        val categoryStillFits = categories.any { it.id == form.categoryId && it.type == type }
                        val nextCategory = if (categoryStillFits) {
                            form.categoryId
                        } else {
                            categories.firstOrNull { !it.archived && it.type == type }?.id ?: 0L
                        }
                        onFormChange(form.copy(isTransfer = false, type = type, categoryId = nextCategory))
                    }
                }
                AmountDisplay(
                    amountText = form.amountText,
                    currencyCode = currencyCode,
                    color = if (!form.isTransfer && form.type == TransactionType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Fields(form, accounts, categories, isNew, onFormChange)
            }
            // The note opens the system keyboard; the keypad steps aside rather than stacking under it.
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

/** Expense, income or transfer (null). A saved entry can switch between expense and income, but not become a transfer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeToggle(form: TransactionForm, isNew: Boolean, onChange: (TransactionType?) -> Unit) {
    val selected = if (form.isTransfer) null else form.type
    val options = listOf(TransactionType.EXPENSE to R.string.budget_expense, TransactionType.INCOME to R.string.budget_income, null to R.string.budget_transfer)
    SingleChoiceSegmentedButtonRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        options.forEachIndexed { index, (option, label) ->
            SegmentedButton(
                selected = selected == option,
                onClick = { onChange(option) },
                enabled = isNew || (option == null) == form.isTransfer,
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                label = { Text(stringResource(label)) },
            )
        }
    }
}

@Composable
private fun Fields(
    form: TransactionForm,
    accounts: List<Account>,
    categories: List<Category>,
    isNew: Boolean,
    onFormChange: (TransactionForm) -> Unit,
) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (form.isTransfer) {
            AccountChips(stringResource(R.string.budget_from_account), accounts, form.accountId) { fromId ->
                val nextTo = if (form.toAccountId == 0L || form.toAccountId == fromId) {
                    accounts.firstOrNull { !it.archived && it.id != fromId }?.id ?: 0L
                } else {
                    form.toAccountId
                }
                onFormChange(form.copy(accountId = fromId, toAccountId = nextTo))
            }
            AccountChips(stringResource(R.string.budget_to_account), accounts.filter { it.id != form.accountId }, form.toAccountId) {
                onFormChange(form.copy(toAccountId = it))
            }
        } else {
            Section(stringResource(R.string.budget_category)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories
                        .filter { it.type == form.type && (!it.archived || it.id == form.categoryId) }
                        .forEach { category ->
                            FilterChip(
                                selected = form.categoryId == category.id,
                                onClick = { onFormChange(form.copy(categoryId = category.id)) },
                                label = { Text(category.name) },
                                leadingIcon = {
                                    Icon(categoryIcon(category.icon), contentDescription = null, tint = Color(category.color), modifier = Modifier.size(18.dp))
                                },
                            )
                        }
                }
            }
            AccountChips(stringResource(R.string.budget_account), accounts, form.accountId) { onFormChange(form.copy(accountId = it)) }
        }
        Section(stringResource(R.string.budget_date)) {
            AssistChip(
                onClick = { pickingDate = true },
                label = { Text(dateLabel(form.date)) },
                leadingIcon = { Icon(SahlIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
        // A rule starts from a new entry; changing one later would leave its past copies out of step.
        if (isNew && !form.isTransfer) {
            Section(stringResource(R.string.budget_repeat)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null, Repeat.WEEKLY, Repeat.MONTHLY, Repeat.YEARLY).forEach { repeat ->
                        FilterChip(
                            selected = form.repeat == repeat,
                            onClick = { onFormChange(form.copy(repeat = repeat)) },
                            label = { Text(stringResource(repeatLabel(repeat))) },
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = form.note,
            onValueChange = { onFormChange(form.copy(note = it)) },
            label = { Text(stringResource(R.string.budget_note)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        )
    }
    if (pickingDate) {
        DateDialog(
            initial = form.date,
            onDismiss = { pickingDate = false },
            onConfirm = { onFormChange(form.copy(date = it)); pickingDate = false },
        )
    }
}

@Composable
private fun AccountChips(label: String, accounts: List<Account>, selectedId: Long, onSelect: (Long) -> Unit) {
    Section(label) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            accounts
                .filter { !it.archived || it.id == selectedId }
                .forEach { account ->
                    FilterChip(
                        selected = selectedId == account.id,
                        onClick = { onSelect(account.id) },
                        label = { Text(account.name) },
                    )
                }
        }
    }
}

internal fun repeatLabel(repeat: Repeat?): Int = when (repeat) {
    null -> R.string.budget_repeat_never
    Repeat.WEEKLY -> R.string.budget_repeat_weekly
    Repeat.MONTHLY -> R.string.budget_repeat_monthly
    Repeat.YEARLY -> R.string.budget_repeat_yearly
}

@Composable
private fun Section(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun dateLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.budget_today)
        today.minusDays(1) -> stringResource(R.string.budget_yesterday)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized())
    }
}

@Preview
@Composable
private fun TransactionEditContentPreview() {
    SahlTheme {
        TransactionEditContent(
            form = TransactionForm(amountText = "1500.5", categoryId = 1, accountId = 1, date = LocalDate.now()),
            currencyCode = "DZD",
            accounts = listOf(Account(id = 1, name = "Cash", type = AccountType.CASH), Account(id = 2, name = "CCP", type = AccountType.CCP)),
            categories = listOf(
                Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = SwatchColors[1]),
                Category(id = 2, name = "Transport", type = TransactionType.EXPENSE, icon = "transport", color = SwatchColors[6]),
                Category(id = 3, name = "Bills", type = TransactionType.EXPENSE, icon = "bills", color = SwatchColors[3]),
            ),
            isNew = true,
            onFormChange = {},
            onSave = {},
            onBack = {},
        )
    }
}
