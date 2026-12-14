package io.github.moudjib16.sahl.feature.subscriptions.ui

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarMarker
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.SwipeDismissThresholdHaptics
import io.github.moudjib16.sahl.core.ui.confirm
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.core.ui.rememberSahlHaptics
import io.github.moudjib16.sahl.feature.subscriptions.R
import io.github.moudjib16.sahl.feature.subscriptions.data.BillingCycle
import io.github.moudjib16.sahl.feature.subscriptions.data.Subscription
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionStatus
import io.github.moudjib16.sahl.feature.subscriptions.data.daysUntilRenewal
import io.github.moudjib16.sahl.feature.subscriptions.data.labelRes
import io.github.moudjib16.sahl.feature.subscriptions.data.shortLabelRes
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch

@Composable
internal fun SubscriptionsScreen(
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onNavigate: (Any) -> Unit,
    viewModel: SubscriptionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val paidMessage = stringResource(R.string.subscriptions_marked_paid)
    val logExpenseLabel = stringResource(R.string.subscriptions_log_expense)
    val deletedMessage = stringResource(R.string.subscriptions_deleted)
    val undoLabel = stringResource(R.string.subscriptions_undo)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val (message, actionLabel) = when (event) {
                is SubscriptionsEvent.MarkedPaid -> paidMessage to if (event.budgetRoute != null) logExpenseLabel else undoLabel
                is SubscriptionsEvent.Deleted -> deletedMessage to undoLabel
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(message, actionLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    if (event is SubscriptionsEvent.MarkedPaid && event.budgetRoute != null) {
                        onNavigate(event.budgetRoute)
                    } else {
                        viewModel.undo(event)
                    }
                }
            }
        }
    }

    SubscriptionsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onFilterSelect = viewModel::selectFilter,
        onAdd = onAdd,
        onOpen = { onOpen(it.id) },
        onMarkPaid = viewModel::markPaid,
        onSetStatus = viewModel::setStatus,
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubscriptionsContent(
    uiState: SubscriptionsUiState,
    snackbarHostState: SnackbarHostState,
    onFilterSelect: (SubscriptionFilter) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Subscription) -> Unit,
    onMarkPaid: (Subscription) -> Unit,
    onSetStatus: (Subscription, SubscriptionStatus) -> Unit,
    onDelete: (Subscription) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(navigationIcon = { BackToHomeButton() }, title = { Text(stringResource(R.string.subscriptions_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.subscriptions_add))
            }
        },
    ) { padding ->
        val currencyCode = uiState.currencyCode ?: return@Scaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (uiState.activeCount > 0) {
                TotalsBanner(
                    monthlyMinor = uiState.monthlyTotalMinor,
                    yearlyMinor = uiState.yearlyTotalMinor,
                    activeCount = uiState.activeCount,
                    currencyCode = currencyCode,
                )
            }
            FilterRow(uiState.filter, onFilterSelect)
            if (uiState.visible.isEmpty()) {
                SubscriptionsEmptyState(uiState.all.isEmpty(), uiState.filter)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.visible, key = { it.id }) { subscription ->
                        SwipeableSubscriptionRow(
                            subscription = subscription,
                            today = uiState.today,
                            currencyCode = currencyCode,
                            onClick = { onOpen(subscription) },
                            onMarkPaid = { onMarkPaid(subscription) },
                            onSetStatus = { status -> onSetStatus(subscription, status) },
                            onDelete = { onDelete(subscription) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalsBanner(monthlyMinor: Long, yearlyMinor: Long, activeCount: Int, currencyCode: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(SahlMotion.medium<androidx.compose.ui.unit.IntSize>(rememberReducedMotion()))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.subscriptions_monthly_equivalent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(
                    amountMinor = monthlyMinor,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = pluralStringResource(R.plurals.subscriptions_active_count, activeCount, activeCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.subscriptions_yearly_total),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(
                    amountMinor = yearlyMinor,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun FilterRow(selected: SubscriptionFilter, onFilterSelect: (SubscriptionFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SubscriptionFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onFilterSelect(filter) },
                label = { Text(stringResource(filter.label)) },
            )
        }
    }
}

@Composable
private fun SubscriptionsEmptyState(noneAtAll: Boolean, filter: SubscriptionFilter) {
    val (title, message) = when {
        noneAtAll -> R.string.subscriptions_empty_title to R.string.subscriptions_empty_message
        filter == SubscriptionFilter.ACTIVE -> R.string.subscriptions_empty_active_title to R.string.subscriptions_empty_active_message
        filter == SubscriptionFilter.PAUSED -> R.string.subscriptions_empty_paused_title to R.string.subscriptions_empty_paused_message
        filter == SubscriptionFilter.CANCELLED -> R.string.subscriptions_empty_cancelled_title to R.string.subscriptions_empty_cancelled_message
        else -> R.string.subscriptions_empty_title to R.string.subscriptions_empty_message
    }
    EmptyState(title = stringResource(title), message = stringResource(message))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableSubscriptionRow(
    subscription: Subscription,
    today: LocalDate,
    currencyCode: String,
    onClick: () -> Unit,
    onMarkPaid: () -> Unit,
    onSetStatus: (SubscriptionStatus) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSwipeToDismissBoxState()
    SwipeDismissThresholdHaptics(state)
    val scope = rememberCoroutineScope()
    val deleteLabel = stringResource(R.string.subscriptions_delete)
    val markPaidLabel = stringResource(R.string.subscriptions_mark_paid)

    SwipeToDismissBox(
        state = state,
        modifier = modifier.semantics {
            customActions = listOfNotNull(
                CustomAccessibilityAction(markPaidLabel) { onMarkPaid(); true }.takeIf { subscription.status == SubscriptionStatus.ACTIVE },
                CustomAccessibilityAction(deleteLabel) { onDelete(); true },
            )
        },
        enableDismissFromStartToEnd = false,
        backgroundContent = { DeleteBackground(state.dismissDirection) },
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                scope.launch { state.snapTo(SwipeToDismissBoxValue.Settled) }
            }
        },
    ) {
        SubscriptionCard(subscription, today, currencyCode, onClick, onMarkPaid, onSetStatus, onDelete)
    }
}

@Composable
private fun DeleteBackground(direction: SwipeToDismissBoxValue) {
    if (direction != SwipeToDismissBoxValue.EndToStart) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(SahlIcons.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionCard(
    subscription: Subscription,
    today: LocalDate,
    currencyCode: String,
    onClick: () -> Unit,
    onMarkPaid: () -> Unit,
    onSetStatus: (SubscriptionStatus) -> Unit,
    onDelete: () -> Unit,
) {
    val days = subscription.daysUntilRenewal(today)
    val isActive = subscription.status == SubscriptionStatus.ACTIVE
    val isDueOrOverdue = isActive && days <= 0L
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberSahlHaptics()

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StarMarker(color = Color(subscription.color))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${MoneyFormatter.format(subscription.amountMinor, currencyCode)} / ${stringResource(subscription.cycle.shortLabelRes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.subscriptions_more))
                    }
                    SubscriptionMenu(
                        expanded = menuOpen,
                        status = subscription.status,
                        onDismiss = { menuOpen = false },
                        onMarkPaid = onMarkPaid,
                        onSetStatus = onSetStatus,
                        onDelete = onDelete,
                    )
                }
            }
            // Keeping the action in the footer lets the name and price use the full width at large font scales.
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val (statusText, statusColor) = renewalLabel(subscription, days)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusColor,
                    )
                    if (subscription.reminderDaysBefore != null && isActive) {
                        Icon(
                            SahlIcons.Notifications,
                            contentDescription = stringResource(R.string.subscriptions_has_reminder),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (isDueOrOverdue) {
                    TextButton(onClick = { haptics.confirm(); onMarkPaid() }) {
                        Text(stringResource(R.string.subscriptions_mark_paid))
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionMenu(
    expanded: Boolean,
    status: SubscriptionStatus,
    onDismiss: () -> Unit,
    onMarkPaid: () -> Unit,
    onSetStatus: (SubscriptionStatus) -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (status == SubscriptionStatus.ACTIVE) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.subscriptions_mark_paid)) },
                leadingIcon = { Icon(SahlIcons.Check, contentDescription = null) },
                onClick = { onDismiss(); onMarkPaid() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.subscriptions_pause)) },
                onClick = { onDismiss(); onSetStatus(SubscriptionStatus.PAUSED) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.subscriptions_cancel_subscription)) },
                onClick = { onDismiss(); onSetStatus(SubscriptionStatus.CANCELLED) },
            )
        } else {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.subscriptions_resume)) },
                onClick = { onDismiss(); onSetStatus(SubscriptionStatus.ACTIVE) },
            )
            if (status == SubscriptionStatus.PAUSED) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.subscriptions_cancel_subscription)) },
                    onClick = { onDismiss(); onSetStatus(SubscriptionStatus.CANCELLED) },
                )
            }
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.subscriptions_delete)) },
            leadingIcon = { Icon(SahlIcons.Delete, contentDescription = null) },
            onClick = { onDismiss(); onDelete() },
        )
    }
}

@Composable
internal fun renewalLabel(subscription: Subscription, days: Long): Pair<String, Color> {
    val colors = MaterialTheme.colorScheme
    if (subscription.status != SubscriptionStatus.ACTIVE) {
        return stringResource(subscription.status.labelRes) to colors.onSurfaceVariant
    }
    val dateText = subscription.nextRenewalDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized())
    return when {
        days < 0L -> pluralStringResource(R.plurals.subscriptions_overdue_days, (-days).toInt(), (-days).toInt()) to colors.error
        days == 0L -> stringResource(R.string.subscriptions_due_today) to colors.tertiary
        days == 1L -> stringResource(R.string.subscriptions_renews_tomorrow) to colors.primary
        days <= 7L -> pluralStringResource(R.plurals.subscriptions_renews_in_days, days.toInt(), days.toInt()) to colors.onSurfaceVariant
        else -> stringResource(R.string.subscriptions_renews_on, dateText) to colors.onSurfaceVariant
    }
}

@get:StringRes
private val SubscriptionFilter.label: Int
    get() = when (this) {
        SubscriptionFilter.ACTIVE -> R.string.subscriptions_filter_active
        SubscriptionFilter.PAUSED -> R.string.subscriptions_filter_paused
        SubscriptionFilter.CANCELLED -> R.string.subscriptions_filter_cancelled
        SubscriptionFilter.ALL -> R.string.subscriptions_filter_all
    }

@Preview
@Composable
private fun SubscriptionsContentPreview() {
    val today = LocalDate.of(2026, 12, 13)
    val now = Instant.parse("2026-12-01T10:00:00Z")
    val items = listOf(
        Subscription(1, "Fibre Internet", 250_000, BillingCycle.MONTHLY, today, color = SwatchColors[0], reminderDaysBefore = 1, createdAt = now),
        Subscription(2, "Cloud Storage", 2_000_000, BillingCycle.YEARLY, today.plusDays(1), color = SwatchColors[3], createdAt = now),
    )
    SahlTheme {
        SubscriptionsContent(
            uiState = SubscriptionsUiState(
                currencyCode = "DZD",
                today = today,
                all = items,
                visible = items,
                monthlyTotalMinor = 416_667,
                yearlyTotalMinor = 5_000_000,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onFilterSelect = {},
            onAdd = {},
            onOpen = {},
            onMarkPaid = {},
            onSetStatus = { _, _ -> },
            onDelete = {},
        )
    }
}
