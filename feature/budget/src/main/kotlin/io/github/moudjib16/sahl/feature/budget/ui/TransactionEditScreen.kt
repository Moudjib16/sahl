package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.materialSymbol
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import java.text.DecimalFormatSymbols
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
                title = { Text(stringResource(if (isNew) R.string.budget_new_transaction else R.string.budget_edit_transaction)) },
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
                TypeToggle(form.type) { type ->
                    val categoryStillFits = categories.any { it.id == form.categoryId && it.type == type }
                    onFormChange(form.copy(type = type, categoryId = if (categoryStillFits) form.categoryId else 0))
                }
                AmountDisplay(form, currencyCode)
                Fields(form, accounts, categories, onFormChange)
            }
            // The note opens the system keyboard; the keypad steps aside rather than stacking under it.
            if (!WindowInsets.isImeVisible) {
                Keypad(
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
private fun TypeToggle(type: TransactionType, onChange: (TransactionType) -> Unit) {
    SingleChoiceSegmentedButtonRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        listOf(TransactionType.EXPENSE to R.string.budget_expense, TransactionType.INCOME to R.string.budget_income)
            .forEachIndexed { index, (option, label) ->
                SegmentedButton(
                    selected = type == option,
                    onClick = { onChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                    label = { Text(stringResource(label)) },
                )
            }
    }
}

@Composable
private fun AmountDisplay(form: TransactionForm, currencyCode: String) {
    val shown = AmountInput.display(form.amountText)
    val description = stringResource(R.string.budget_amount_description, shown, currencyCode)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = shown,
            style = MaterialTheme.typography.displayMedium,
            color = if (form.type == TransactionType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = currencyCode,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun Fields(form: TransactionForm, accounts: List<Account>, categories: List<Category>, onFormChange: (TransactionForm) -> Unit) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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
        Section(stringResource(R.string.budget_account)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                accounts
                    .filter { !it.archived || it.id == form.accountId }
                    .forEach { account ->
                        FilterChip(
                            selected = form.accountId == account.id,
                            onClick = { onFormChange(form.copy(accountId = account.id)) },
                            label = { Text(account.name) },
                        )
                    }
            }
        }
        Section(stringResource(R.string.budget_date)) {
            AssistChip(
                onClick = { pickingDate = true },
                label = { Text(dateLabel(form.date)) },
                leadingIcon = { Icon(SahlIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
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
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

private val Backspace = materialSymbol(
    "Backspace",
    "M318,760L120,480L318,200L840,200L840,760L318,760ZM360,680L760,680L760,280L360,280L218,480L360,680ZM456,640L560,536L664,640L720,584L616,480L720,376L664,320L560,424L456,320L400,376L504,480L400,584L456,640ZM760,680L760,480L760,280L760,280L760,680L760,680Z",
    autoMirror = true,
)

/** The amount keypad: digits, the locale's decimal separator when the currency has decimals, and backspace. */
@Composable
private fun Keypad(showSeparator: Boolean, onDigit: (Char) -> Unit, onSeparator: () -> Unit, onBackspace: () -> Unit) {
    val separator = DecimalFormatSymbols.getInstance().decimalSeparator.toString()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit -> Key(onClick = { onDigit(digit) }) { KeyText(digit.toString()) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showSeparator) {
                val description = stringResource(R.string.budget_keypad_separator)
                Key(onClick = onSeparator, modifier = Modifier.semantics { contentDescription = description }) { KeyText(separator) }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Key(onClick = { onDigit('0') }) { KeyText("0") }
            Key(onClick = onBackspace) {
                Icon(Backspace, contentDescription = stringResource(R.string.budget_keypad_backspace))
            }
        }
    }
}

@Composable
private fun RowScope.Key(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            onClick()
        },
        shape = CutCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .weight(1f)
            .height(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun KeyText(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall)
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
