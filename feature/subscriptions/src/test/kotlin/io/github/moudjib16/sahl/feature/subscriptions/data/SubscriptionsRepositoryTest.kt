package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class SubscriptionsRepositoryTest {
    private lateinit var database: SubscriptionsDatabase
    private var scheduledCalls = 0
    private val clock = Clock.fixed(Instant.parse("2026-12-13T09:00:00Z"), ZoneOffset.UTC)
    private lateinit var repository: SubscriptionsRepository

    @Before
    fun setUp() {
        scheduledCalls = 0
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SubscriptionsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SubscriptionsRepository(
            dao = database.subscriptionsDao(),
            clock = clock,
            scheduler = SubscriptionReminderScheduler { scheduledCalls++ },
        )
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun savingActiveSubscriptionWithReminderSchedulesWorkerAndMarkPaidAdvancesDate() = runTest {
        val id = repository.save(
            Subscription(
                name = "  Fibre  ",
                amountMinor = 250_000,
                cycle = BillingCycle.MONTHLY,
                nextRenewalDate = LocalDate.of(2026, 12, 13),
                reminderDaysBefore = 1,
                color = 0xFF12807A.toInt(),
                note = "  ",
                createdAt = clock.instant(),
            ),
        )
        assertEquals(1, scheduledCalls)

        val saved = repository.get(id)!!
        assertEquals("Fibre", saved.name)
        assertNull(saved.note)

        val due = repository.claimDueReminders()
        assertEquals(listOf(id), due.map { it.id })
        // Second claim on the same day finds nothing left for this renewal date.
        assertEquals(emptyList<Subscription>(), repository.claimDueReminders())

        val renewed = repository.markPaid(repository.get(id)!!)
        assertEquals(LocalDate.of(2027, 1, 13), renewed.nextRenewalDate)
        assertNull(renewed.lastRemindedForDate)
        assertEquals(listOf(renewed), repository.subscriptions.first())
    }
}
