package io.github.moudjib16.sahl.feature.debts.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import io.github.moudjib16.sahl.feature.debts.data.DebtsDatabase
import io.github.moudjib16.sahl.feature.debts.data.DebtsRepository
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
class DebtDetailViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scheduler = TestCoroutineScheduler()
    private val clock = Clock.fixed(Instant.parse("2026-12-13T08:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 13)
    private lateinit var database: DebtsDatabase
    private lateinit var repository: DebtsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DebtsDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = DebtsRepository(database.debtsDao(), clock)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.preferences() =
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") })

    private fun TestScope.detail(
        debtId: Long,
        links: FeatureLinks,
        preferences: UserPreferencesRepository = preferences(),
    ) = DebtDetailViewModel(repository, links, preferences, clock, SavedStateHandle(mapOf("debtId" to debtId))).also { viewModel ->
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun owedToMeRepaymentOffersLoggingIncomeInBudget() = runTest(scheduler) {
        val debtId = repository.add("Sara", DebtDirection.OWED_TO_ME, 10_000, today, null, "")
        var captured: FeatureIntent? = null
        val viewModel = detail(
            debtId,
            FeatureLinks { intent ->
                captured = intent
                "budget-income"
            },
        )

        viewModel.events.test {
            viewModel.addRepayment(4_000, today, "")
            runCurrent()
            assertEquals(DebtDetailEvent.RepaymentRecorded("budget-income"), awaitItem())
            assertEquals(
                FeatureIntent.RecordTransaction(
                    kind = TransactionKind.INCOME,
                    amountMinor = 4_000,
                    date = today,
                    note = "Sara",
                    categoryHint = "other",
                ),
                captured,
            )
        }
    }

    @Test
    fun iOweRepaymentOffersLoggingExpenseWithNote() = runTest(scheduler) {
        val debtId = repository.add("Yacine", DebtDirection.I_OWE, 8_000, today, null, "")
        var captured: FeatureIntent? = null
        val viewModel = detail(
            debtId,
            FeatureLinks { intent ->
                captured = intent
                "budget-expense"
            },
        )

        viewModel.events.test {
            viewModel.addRepayment(8_000, today.minusDays(1), "Cash")
            runCurrent()
            assertEquals(DebtDetailEvent.RepaymentRecorded("budget-expense"), awaitItem())
            assertEquals(
                FeatureIntent.RecordTransaction(
                    kind = TransactionKind.EXPENSE,
                    amountMinor = 8_000,
                    date = today.minusDays(1),
                    note = "Yacine — Cash",
                    categoryHint = "other",
                ),
                captured,
            )
        }
    }

    @Test
    fun refusedRepaymentOrHiddenBudgetEmitsNoLinkEvent() = runTest(scheduler) {
        val debtId = repository.add("Nadia", DebtDirection.I_OWE, 5_000, today, null, "")
        val prefs = preferences()
        val viewModel = detail(debtId, FeatureLinks { "budget-route" }, prefs)

        viewModel.events.test {
            // Exceeds remaining debt; repository rejects it.
            viewModel.addRepayment(6_000, today, "")
            runCurrent()
            expectNoEvents()
        }

        val hiddenViewModel = detail(debtId, FeatureLinks { null }, prefs)
        hiddenViewModel.events.test {
            hiddenViewModel.addRepayment(2_000, today, "")
            runCurrent()
            expectNoEvents()
        }
    }
}
