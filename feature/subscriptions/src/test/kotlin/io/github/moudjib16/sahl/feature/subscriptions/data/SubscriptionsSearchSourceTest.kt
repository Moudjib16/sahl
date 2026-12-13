package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionEditRoute
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class SubscriptionsSearchSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var database: SubscriptionsDatabase
    private lateinit var repository: SubscriptionsRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-13T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SubscriptionsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SubscriptionsRepository(database.subscriptionsDao(), clock, SubscriptionReminderScheduler {})
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun searchesNameAndNoteWithActiveSubscriptionsFirst() = runTest {
        val preferences = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") },
        )
        val source = SubscriptionsSearchSource(
            repository = repository,
            preferences = preferences,
            cycleLabel = { if (it == BillingCycle.MONTHLY) "month" else "year" },
            statusLabel = { it.name.lowercase() },
        )

        val pausedId = repository.save(
            Subscription(
                name = "Cloud Backup",
                amountMinor = 100_000,
                cycle = BillingCycle.YEARLY,
                nextRenewalDate = LocalDate.of(2026, 12, 20),
                status = SubscriptionStatus.PAUSED,
                note = "Shared plan",
                color = 0,
                createdAt = clock.instant(),
            ),
        )
        val activeId = repository.save(
            Subscription(
                name = "Fibre",
                amountMinor = 250_000,
                cycle = BillingCycle.MONTHLY,
                nextRenewalDate = LocalDate.of(2026, 12, 25),
                note = "Shared router",
                color = 0,
                createdAt = clock.instant(),
            ),
        )

        val results = source.search("SHARED").first()
        assertEquals(2, results.size)
        assertEquals("Fibre", results[0].title)
        assertTrue(results[0].detail!!.contains("Shared router"))
        assertEquals(SubscriptionEditRoute(activeId), results[0].route)

        assertEquals("Cloud Backup", results[1].title)
        assertTrue(results[1].detail!!.startsWith("paused"))
        assertEquals(SubscriptionEditRoute(pausedId), results[1].route)

        assertTrue(source.search("missing").first().isEmpty())
    }
}
