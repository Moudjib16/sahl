package io.github.moudjib16.sahl.feature.subscriptions.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.subscriptions.data.BillingCycle
import io.github.moudjib16.sahl.feature.subscriptions.data.Subscription
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionStatus
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsDatabase
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsRepository
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SubscriptionsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scheduler = TestCoroutineScheduler()
    private val clock = Clock.fixed(Instant.parse("2026-12-13T09:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 13)
    private lateinit var database: SubscriptionsDatabase
    private lateinit var repository: SubscriptionsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SubscriptionsDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = SubscriptionsRepository(database.subscriptionsDao(), clock, SubscriptionReminderScheduler {})
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.preferences() =
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") })

    private fun TestScope.viewModel(links: FeatureLinks = FeatureLinks { null }) =
        SubscriptionsViewModel(repository, links, preferences(), clock, SavedStateHandle()).also { vm ->
            backgroundScope.launch { vm.uiState.collect {} }
            runCurrent()
        }

    @Test
    fun filtersByStatusAndComputesActiveTotals() = runTest(scheduler) {
        repository.save(Subscription(name = "Fibre", amountMinor = 250_000, cycle = BillingCycle.MONTHLY, nextRenewalDate = today, color = 0, createdAt = clock.instant()))
        repository.save(Subscription(name = "Music", amountMinor = 100_000, cycle = BillingCycle.MONTHLY, nextRenewalDate = today, status = SubscriptionStatus.PAUSED, color = 0, createdAt = clock.instant()))
        val vm = viewModel()

        assertEquals(listOf("Fibre"), vm.uiState.value.visible.map { it.name })
        assertEquals(250_000L, vm.uiState.value.monthlyTotalMinor)
        assertEquals(3_000_000L, vm.uiState.value.yearlyTotalMinor)

        vm.selectFilter(SubscriptionFilter.PAUSED)
        runCurrent()
        assertEquals(listOf("Music"), vm.uiState.value.visible.map { it.name })

        vm.selectFilter(SubscriptionFilter.ALL)
        runCurrent()
        assertEquals(listOf("Fibre", "Music"), vm.uiState.value.visible.map { it.name })
    }

    @Test
    fun markPaidAdvancesDateOffersBudgetLinkAndSupportsUndo() = runTest(scheduler) {
        val id = repository.save(Subscription(name = "Fibre", amountMinor = 250_000, cycle = BillingCycle.MONTHLY, nextRenewalDate = today, color = 0, createdAt = clock.instant()))
        var captured: FeatureIntent? = null
        val vm = viewModel(
            FeatureLinks { intent ->
                captured = intent
                "budget-route"
            },
        )
        val original = repository.get(id)!!

        vm.events.test {
            vm.markPaid(original)
            runCurrent()
            val event = awaitItem() as SubscriptionsEvent.MarkedPaid
            assertEquals("budget-route", event.budgetRoute)
            assertEquals(
                FeatureIntent.RecordTransaction(TransactionKind.EXPENSE, 250_000, today, "Fibre", "bills"),
                captured,
            )
            assertEquals(LocalDate.of(2027, 1, 13), repository.get(id)!!.nextRenewalDate)

            vm.undo(event)
            runCurrent()
            assertEquals(today, repository.get(id)!!.nextRenewalDate)
        }
    }

    @Test
    fun formValidationRequiresNameAndPositiveAmount() {
        val form = SubscriptionForm(name = "Fibre", amountText = "2500", nextRenewalDate = today)
        assertTrue(form.canSave("DZD"))
        assertFalse(form.copy(name = "   ").canSave("DZD"))
        assertFalse(form.copy(amountText = "0").canSave("DZD"))
        assertFalse(form.copy(amountText = "").canSave("DZD"))

        val existing = Subscription(
            id = 5,
            name = "Fibre",
            amountMinor = 250_000,
            cycle = BillingCycle.MONTHLY,
            nextRenewalDate = today,
            reminderDaysBefore = 1,
            lastRemindedForDate = today,
            color = 0,
            createdAt = clock.instant(),
        )
        // Changing renewal date clears lastRemindedForDate so the new date can notify again.
        assertNull(form.copy(nextRenewalDate = today.plusMonths(1)).toSubscription(existing, "DZD", clock.instant()).lastRemindedForDate)
        assertEquals(today, form.copy(reminderDaysBefore = 1).toSubscription(existing, "DZD", clock.instant()).lastRemindedForDate)
    }
}
