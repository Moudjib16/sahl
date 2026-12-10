package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountBalance
import io.github.moudjib16.sahl.feature.budget.data.AccountType

@Composable
internal fun AccountsScreen(onBack: () -> Unit, viewModel: AccountsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountsContent(state = state, onBack = onBack, onSave = viewModel::save)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountsContent(state: AccountsUiState?, onBack: () -> Unit, onSave: (Account) -> Unit) {
    // An id rather than the account, so the open dialog survives rotation; 0 means a new account.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.budget_back))
                    }
                },
                title = { Text(stringResource(R.string.budget_accounts)) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingId = 0L }) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.budget_new_account))
            }
        },
    ) { padding ->
        if (state == null) return@Scaffold
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(stringResource(R.string.budget_total_balance), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MoneyText(
                        state.totalMinor,
                        state.currencyCode,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (state.totalMinor < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            items(state.active, key = { it.account.id }) { item ->
                AccountRow(item, state.currencyCode, onClick = { editingId = item.account.id }, Modifier.animateItem())
            }
            if (state.archived.isNotEmpty()) {
                item(key = "archived") {
                    Text(
                        text = stringResource(R.string.budget_archived),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .animateItem()
                            .padding(start = 16.dp, top = 24.dp, bottom = 4.dp),
                    )
                }
                items(state.archived, key = { it.account.id }) { item ->
                    AccountRow(item, state.currencyCode, onClick = { editingId = item.account.id }, Modifier.animateItem().alpha(0.6f))
                }
            }
        }

        val editing = state.accounts.firstOrNull { it.account.id == editingId }?.account
        if (editingId == 0L || editing != null) {
            AccountDialog(
                initial = editing,
                currencyCode = state.currencyCode,
                canArchive = editing != null && (editing.archived || state.active.size > 1),
                onDismiss = { editingId = null },
                onSave = { onSave(it); editingId = null },
            )
        }
    }
}

@Composable
private fun AccountRow(item: AccountBalance, currencyCode: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        headlineContent = { Text(item.account.name) },
        supportingContent = { Text(stringResource(item.account.type.label)) },
        trailingContent = {
            MoneyText(
                amountMinor = item.balanceMinor,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.titleMedium,
                color = if (item.balanceMinor < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        },
    )
}

internal val AccountType.label: Int
    get() = when (this) {
        AccountType.CASH -> R.string.budget_account_cash
        AccountType.BANK -> R.string.budget_account_bank
        AccountType.CCP -> R.string.budget_account_ccp
        AccountType.OTHER -> R.string.budget_account_other
    }

@Composable
private fun AccountDialog(
    initial: Account?,
    currencyCode: String,
    canArchive: Boolean,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(initial?.type ?: AccountType.BANK) }
    var initialText by rememberSaveable {
        mutableStateOf(initial?.let { amountText(it.initialBalanceMinor, currencyCode) }.orEmpty())
    }
    // A blank starting balance means zero; anything else must parse. Negative is an overdrawn account or a card's debt.
    val initialMinor = if (initialText.isBlank()) 0L else MoneyFormatter.parseSigned(initialText, currencyCode)
    val save = { archived: Boolean ->
        val base = initial ?: Account(name = "", type = type)
        onSave(base.copy(name = name, type = type, initialBalanceMinor = initialMinor ?: 0, archived = archived))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.budget_new_account else R.string.budget_edit_account)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.budget_account_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountType.entries.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = { type = option },
                            label = { Text(stringResource(option.label)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = initialText,
                    onValueChange = { initialText = it },
                    label = { Text(stringResource(R.string.budget_starting_balance)) },
                    // Not every keyboard's number pad has a minus key.
                    leadingIcon = {
                        val description = stringResource(R.string.budget_toggle_sign)
                        TextButton(
                            onClick = { initialText = initialText.trim().let { if (it.startsWith('-') || it.startsWith('\u2212')) it.drop(1) else "-$it" } },
                            modifier = Modifier.semantics { contentDescription = description },
                        ) { Text("±", style = MaterialTheme.typography.titleMedium) }
                    },
                    suffix = { Text(currencyCode) },
                    isError = initialMinor == null,
                    supportingText = if (initialMinor == null) {
                        { Text(stringResource(R.string.budget_invalid_amount)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (canArchive && initial != null) {
                    TextButton(onClick = { save(!initial.archived) }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(if (initial.archived) R.string.budget_unarchive else R.string.budget_archive))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { save(initial?.archived ?: false) }, enabled = name.isNotBlank() && initialMinor != null) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}

@Preview
@Composable
private fun AccountsContentPreview() {
    SahlTheme {
        AccountsContent(
            state = AccountsUiState(
                accounts = listOf(
                    AccountBalance(Account(id = 1, name = "Cash", type = AccountType.CASH), 1_250_000),
                    AccountBalance(Account(id = 2, name = "CCP", type = AccountType.CCP, initialBalanceMinor = 9_000_000), 7_430_050),
                    AccountBalance(Account(id = 3, name = "Old bank", type = AccountType.BANK, archived = true), -2_000),
                ),
                currencyCode = "DZD",
            ),
            onBack = {},
            onSave = {},
        )
    }
}
