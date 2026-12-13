package io.github.moudjib16.sahl.feature.subscriptions.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.notifications.canPostNotifications
import io.github.moudjib16.sahl.core.ui.AmountDisplay
import io.github.moudjib16.sahl.core.ui.AmountInput
import io.github.moudjib16.sahl.core.ui.AmountKeypad
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchPicker
import io.github.moudjib16.sahl.feature.subscriptions.R
import io.github.moudjib16.sahl.feature.subscriptions.data.BillingCycle
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionStatus
import io.github.moudjib16.sahl.feature.subscriptions.data.labelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency

private val ReminderChoices = listOf<Int?>(null, 0, 1, 3)

@Composable
internal fun SubscriptionEditScreen(onBack: () -> Unit, viewModel: SubscriptionEditViewModel = hiltViewModel()) {
    LaunchedEffect(viewModel.isFinished) {
        if (viewModel.isFinished) onBack()
    }
    SubscriptionEditContent(
        form = viewModel.form,
        currencyCode = viewModel.currencyCode,
        isNew = viewModel.isNew,
        onFormChange = viewModel::update,
        onSave = viewModel::save,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SubscriptionEditContent(
    form: SubscriptionForm?,
    currencyCode: String?,
    isNew: Boolean,
    onFormChange: (SubscriptionForm) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.Close, contentDescription = stringResource(R.string.subscriptions_close))
                    }
                },
                title = { Text(stringResource(if (isNew) R.string.subscriptions_new else R.string.subscriptions_edit)) },
                actions = {
                    TextButton(onClick = onSave, enabled = currencyCode != null && form?.canSave(currencyCode) == true) {
                        Text(stringResource(R.string.subscriptions_save))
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
                AmountDisplay(amountText = form.amountText, currencyCode = currencyCode)
                FormFields(form = form, isNew = isNew, onFormChange = onFormChange)
            }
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

@Composable
private fun FormFields(
    form: SubscriptionForm,
    isNew: Boolean,
    onFormChange: (SubscriptionForm) -> Unit,
) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(context.canPostNotifications()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsAllowed = context.canPostNotifications() }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
    }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = form.name,
            onValueChange = { onFormChange(form.copy(name = it)) },
            label = { Text(stringResource(R.string.subscriptions_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        Section(stringResource(R.string.subscriptions_cycle)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BillingCycle.entries.forEach { cycle ->
                    FilterChip(
                        selected = form.cycle == cycle,
                        onClick = { onFormChange(form.copy(cycle = cycle)) },
                        label = { Text(stringResource(cycle.labelRes)) },
                    )
                }
            }
        }
        Section(stringResource(R.string.subscriptions_next_renewal)) {
            AssistChip(
                onClick = { pickingDate = true },
                label = { Text(form.nextRenewalDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized())) },
                leadingIcon = { Icon(SahlIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
        if (!isNew) {
            Section(stringResource(R.string.subscriptions_status)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionStatus.entries.forEach { status ->
                        FilterChip(
                            selected = form.status == status,
                            onClick = { onFormChange(form.copy(status = status)) },
                            label = { Text(stringResource(status.labelRes)) },
                        )
                    }
                }
            }
        }
        Section(stringResource(R.string.subscriptions_reminder)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReminderChoices.forEach { days ->
                    FilterChip(
                        selected = form.reminderDaysBefore == days,
                        onClick = {
                            onFormChange(form.copy(reminderDaysBefore = days))
                            if (days != null && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        label = { Text(stringResource(reminderChoiceLabel(days))) },
                    )
                }
            }
            if (form.reminderDaysBefore != null && !notificationsAllowed) {
                Text(
                    text = stringResource(R.string.subscriptions_notifications_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Section(stringResource(R.string.subscriptions_color)) {
            SwatchPicker(selected = form.color, onSelect = { onFormChange(form.copy(color = it)) })
        }
        OutlinedTextField(
            value = form.note,
            onValueChange = { onFormChange(form.copy(note = it)) },
            label = { Text(stringResource(R.string.subscriptions_note)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        )
    }
    if (pickingDate) {
        DateDialog(
            initial = form.nextRenewalDate,
            onDismiss = { pickingDate = false },
            onConfirm = { onFormChange(form.copy(nextRenewalDate = it)); pickingDate = false },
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

@get:StringRes
private val BillingCycle.labelRes: Int
    get() = when (this) {
        BillingCycle.WEEKLY -> R.string.subscriptions_cycle_weekly
        BillingCycle.MONTHLY -> R.string.subscriptions_cycle_monthly
        BillingCycle.QUARTERLY -> R.string.subscriptions_cycle_quarterly
        BillingCycle.YEARLY -> R.string.subscriptions_cycle_yearly
    }

@StringRes
private fun reminderChoiceLabel(days: Int?): Int = when (days) {
    null -> R.string.subscriptions_reminder_off
    0 -> R.string.subscriptions_reminder_same_day
    1 -> R.string.subscriptions_reminder_1_day
    else -> R.string.subscriptions_reminder_3_days
}

@Preview
@Composable
private fun SubscriptionEditPreview() {
    SahlTheme {
        SubscriptionEditContent(
            form = SubscriptionForm(name = "Fibre Internet", amountText = "2500", nextRenewalDate = LocalDate.of(2026, 12, 20)),
            currencyCode = "DZD",
            isNew = true,
            onFormChange = {},
            onSave = {},
            onBack = {},
        )
    }
}
