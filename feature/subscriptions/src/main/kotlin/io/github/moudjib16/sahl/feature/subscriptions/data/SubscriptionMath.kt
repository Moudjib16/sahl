package io.github.moudjib16.sahl.feature.subscriptions.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Returns the next renewal date one [BillingCycle] after [date], clamping month-ends (e.g. Jan 31 → Feb 28). */
fun BillingCycle.nextAfter(date: LocalDate): LocalDate = when (this) {
    BillingCycle.WEEKLY -> date.plusWeeks(1)
    BillingCycle.MONTHLY -> date.plusMonths(1)
    BillingCycle.QUARTERLY -> date.plusMonths(3)
    BillingCycle.YEARLY -> date.plusYears(1)
}

/** Monthly cost in minor units (centimes), rounded to the nearest minor unit without floating point. */
fun Subscription.monthlyEquivalentMinor(): Long = when (cycle) {
    BillingCycle.WEEKLY -> (amountMinor * 52L + 6L) / 12L
    BillingCycle.MONTHLY -> amountMinor
    BillingCycle.QUARTERLY -> (amountMinor + 1L) / 3L
    BillingCycle.YEARLY -> (amountMinor + 6L) / 12L
}

/** Annualized cost in minor units (centimes). */
fun Subscription.yearlyEquivalentMinor(): Long = when (cycle) {
    BillingCycle.WEEKLY -> amountMinor * 52L
    BillingCycle.MONTHLY -> amountMinor * 12L
    BillingCycle.QUARTERLY -> amountMinor * 4L
    BillingCycle.YEARLY -> amountMinor
}

fun List<Subscription>.activeMonthlyMinor(): Long =
    filter { it.status == SubscriptionStatus.ACTIVE }.sumOf { it.monthlyEquivalentMinor() }

fun List<Subscription>.activeYearlyMinor(): Long =
    filter { it.status == SubscriptionStatus.ACTIVE }.sumOf { it.yearlyEquivalentMinor() }

fun Subscription.daysUntilRenewal(today: LocalDate): Long =
    ChronoUnit.DAYS.between(today, nextRenewalDate)

/** True once the reminder window for [Subscription.nextRenewalDate] is reached and has not been sent yet. */
fun Subscription.isReminderDueOn(today: LocalDate): Boolean {
    if (status != SubscriptionStatus.ACTIVE) return false
    val leadDays = reminderDaysBefore?.takeIf { it >= 0 } ?: return false
    if (lastRemindedForDate == nextRenewalDate) return false
    return !today.isBefore(nextRenewalDate.minusDays(leadDays.toLong()))
}
