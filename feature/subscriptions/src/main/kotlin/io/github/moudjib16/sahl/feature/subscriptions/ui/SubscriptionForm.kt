package io.github.moudjib16.sahl.feature.subscriptions.ui

import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.subscriptions.data.BillingCycle
import io.github.moudjib16.sahl.feature.subscriptions.data.Subscription
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionStatus
import java.io.Serializable
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Currency

/** What the subscription editor holds while the user types; Serializable so SavedStateHandle keeps it. */
data class SubscriptionForm(
    val name: String = "",
    val amountText: String = "",
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    val nextRenewalDate: LocalDate,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val reminderDaysBefore: Int? = null,
    val color: Int = SwatchColors.first(),
    val note: String = "",
) : Serializable {
    fun amountMinor(currencyCode: String): Long? = MoneyFormatter.parse(amountText, currencyCode)

    fun canSave(currencyCode: String): Boolean =
        name.isNotBlank() && (amountMinor(currencyCode) ?: 0) > 0
}

/** Minor units as the user would type them: "1500", not "1500.00". */
internal fun amountText(amountMinor: Long, currencyCode: String): String =
    BigDecimal.valueOf(amountMinor, Currency.getInstance(currencyCode).defaultFractionDigits)
        .stripTrailingZeros()
        .toPlainString()

internal fun Subscription.toForm(currencyCode: String): SubscriptionForm = SubscriptionForm(
    name = name,
    amountText = amountText(amountMinor, currencyCode),
    cycle = cycle,
    nextRenewalDate = nextRenewalDate,
    status = status,
    reminderDaysBefore = reminderDaysBefore,
    color = color,
    note = note.orEmpty(),
)

/** Applies the form to [original], or builds a new subscription; call only when [SubscriptionForm.canSave]. */
internal fun SubscriptionForm.toSubscription(original: Subscription?, currencyCode: String, now: Instant): Subscription {
    val dateOrReminderChanged = original == null ||
        original.nextRenewalDate != nextRenewalDate ||
        original.reminderDaysBefore != reminderDaysBefore
    val base = original ?: Subscription(
        name = "",
        amountMinor = 0,
        cycle = cycle,
        nextRenewalDate = nextRenewalDate,
        color = color,
        createdAt = now,
    )
    return base.copy(
        name = name.trim(),
        amountMinor = requireNotNull(amountMinor(currencyCode)),
        cycle = cycle,
        nextRenewalDate = nextRenewalDate,
        status = status,
        reminderDaysBefore = reminderDaysBefore,
        color = color,
        note = note.trim().ifEmpty { null },
        lastRemindedForDate = if (dateOrReminderChanged) null else original.lastRemindedForDate,
    )
}
