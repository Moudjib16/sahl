package io.github.moudjib16.sahl.feature.subscriptions.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class SubscriptionMathTest {
    private val now = Instant.parse("2026-12-13T08:00:00Z")

    private fun sub(
        amountMinor: Long,
        cycle: BillingCycle,
        nextRenewalDate: LocalDate = LocalDate.of(2026, 12, 20),
        status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
        reminderDaysBefore: Int? = null,
        lastRemindedForDate: LocalDate? = null,
    ) = Subscription(
        id = 1,
        name = "Test",
        amountMinor = amountMinor,
        cycle = cycle,
        nextRenewalDate = nextRenewalDate,
        status = status,
        reminderDaysBefore = reminderDaysBefore,
        color = 0,
        lastRemindedForDate = lastRemindedForDate,
        createdAt = now,
    )

    @Test
    fun nextAfterClampsMonthEndsAndLeapYears() {
        assertEquals(LocalDate.of(2026, 2, 28), BillingCycle.MONTHLY.nextAfter(LocalDate.of(2026, 1, 31)))
        assertEquals(LocalDate.of(2024, 2, 29), BillingCycle.MONTHLY.nextAfter(LocalDate.of(2024, 1, 31)))
        assertEquals(LocalDate.of(2026, 4, 30), BillingCycle.QUARTERLY.nextAfter(LocalDate.of(2026, 1, 31)))
        assertEquals(LocalDate.of(2025, 2, 28), BillingCycle.YEARLY.nextAfter(LocalDate.of(2024, 2, 29)))
        assertEquals(LocalDate.of(2026, 12, 20), BillingCycle.WEEKLY.nextAfter(LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun monthlyAndYearlyTotalsUseIntegerMathAndIgnorePausedOrCancelled() {
        val items = listOf(
            sub(100_000, BillingCycle.MONTHLY, status = SubscriptionStatus.ACTIVE),
            sub(1_200_000, BillingCycle.YEARLY, status = SubscriptionStatus.ACTIVE),
            sub(10_000, BillingCycle.WEEKLY, status = SubscriptionStatus.ACTIVE),
            sub(30_000, BillingCycle.QUARTERLY, status = SubscriptionStatus.ACTIVE),
            sub(999_999, BillingCycle.MONTHLY, status = SubscriptionStatus.PAUSED),
            sub(999_999, BillingCycle.YEARLY, status = SubscriptionStatus.CANCELLED),
        )

        // Monthly: 100_000 + 100_000 + round(520_000 / 12 = 43_333.33 -> 43_333) + 10_000 = 253_333
        assertEquals(253_333L, items.activeMonthlyMinor())
        // Yearly: 1_200_000 + 1_200_000 + 520_000 + 120_000 = 3_040_000
        assertEquals(3_040_000L, items.activeYearlyMinor())
    }

    @Test
    fun reminderWindowFiresOncePerRenewalDateAndSkipsInactive() {
        val renewal = LocalDate.of(2026, 12, 20)
        val active = sub(1_000, BillingCycle.MONTHLY, nextRenewalDate = renewal, reminderDaysBefore = 3)

        assertFalse(active.isReminderDueOn(LocalDate.of(2026, 12, 16)))
        assertTrue(active.isReminderDueOn(LocalDate.of(2026, 12, 17)))
        assertTrue(active.isReminderDueOn(LocalDate.of(2026, 12, 20)))
        assertTrue(active.isReminderDueOn(LocalDate.of(2026, 12, 22)))

        assertFalse(active.copy(lastRemindedForDate = renewal).isReminderDueOn(LocalDate.of(2026, 12, 18)))
        assertFalse(active.copy(status = SubscriptionStatus.PAUSED).isReminderDueOn(LocalDate.of(2026, 12, 18)))
        assertFalse(active.copy(reminderDaysBefore = null).isReminderDueOn(LocalDate.of(2026, 12, 18)))
    }
}
