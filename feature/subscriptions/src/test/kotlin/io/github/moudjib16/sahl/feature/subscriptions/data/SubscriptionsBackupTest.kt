package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class SubscriptionsBackupTest {
    private val databases = mutableListOf<SubscriptionsDatabase>()
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private var scheduledCalls = 0
    private val scheduler = SubscriptionReminderScheduler { scheduledCalls++ }

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SubscriptionsDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    private suspend fun SubscriptionsDatabase.withSampleData(): SubscriptionsDatabase {
        subscriptionsDao().insert(
            Subscription(
                name = "Fibre",
                amountMinor = 250_000,
                cycle = BillingCycle.MONTHLY,
                nextRenewalDate = LocalDate.of(2026, 12, 20),
                reminderDaysBefore = 1,
                color = 0xFF12807A.toInt(),
                note = "Home line",
                createdAt = now,
            ),
        )
        subscriptionsDao().insert(
            Subscription(
                name = "Cloud",
                amountMinor = 1_500_000,
                cycle = BillingCycle.YEARLY,
                nextRenewalDate = LocalDate.of(2027, 3, 1),
                status = SubscriptionStatus.PAUSED,
                color = 0xFFE0A526.toInt(),
                createdAt = now,
            ),
        )
        return this
    }

    @Test
    fun exportedDataReplacesWhatWasThereAndReschedulesReminders() = runTest {
        val source = database().withSampleData()
        val exported = SubscriptionsBackup(source, scheduler).export()

        val target = database()
        target.subscriptionsDao().insert(
            Subscription(
                name = "Old",
                amountMinor = 100,
                cycle = BillingCycle.MONTHLY,
                nextRenewalDate = LocalDate.of(2026, 12, 1),
                color = 0,
                createdAt = now,
            ),
        )
        scheduledCalls = 0
        SubscriptionsBackup(target, scheduler).prepareImport(exported)()

        assertEquals(source.subscriptionsDao().getAll(), target.subscriptionsDao().getAll())
        assertEquals(1, scheduledCalls)
    }

    private fun JsonObject.replacingSubscriptions(transform: (JsonObject) -> JsonObject): JsonObject =
        JsonObject(this + ("subscriptions" to JsonArray(getValue("subscriptions").jsonArray.map { transform(it.jsonObject) })))

    @Test
    fun nonPositiveAmountOrNegativeReminderIsRejectedBeforeAnythingChanges() = runTest {
        val exported = SubscriptionsBackup(database().withSampleData(), scheduler).export().jsonObject
        val target = database().withSampleData()
        val before = target.subscriptionsDao().getAll()

        val badAmount = exported.replacingSubscriptions { JsonObject(it + ("amountMinor" to JsonPrimitive(0))) }
        assertThrows(IllegalArgumentException::class.java) { SubscriptionsBackup(target, scheduler).prepareImport(badAmount) }
        assertEquals(before, target.subscriptionsDao().getAll())

        val badReminder = exported.replacingSubscriptions { JsonObject(it + ("reminderDaysBefore" to JsonPrimitive(-1))) }
        assertThrows(IllegalArgumentException::class.java) { SubscriptionsBackup(target, scheduler).prepareImport(badReminder) }
    }
}
