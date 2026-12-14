package io.github.moudjib16.sahl.feature.debts.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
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
class DebtsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scheduler = TestCoroutineScheduler()
    private val clock = Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 9)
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

    /** A view model whose state is being watched, as the screen would. */
    private fun TestScope.debts() = DebtsViewModel(repository, preferences(), clock, SavedStateHandle()).also { viewModel ->
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    private suspend fun add(person: String, direction: DebtDirection, amountMinor: Long) =
        repository.add(person, direction, amountMinor, today, null, "")

    @Test
    fun theListFollowsTheChosenDirectionAndTheSettledFilter() = runTest {
        val sara = add("Sara", DebtDirection.OWED_TO_ME, 10_000)
        add("Yacine", DebtDirection.OWED_TO_ME, 5_000)
        add("Nadia", DebtDirection.I_OWE, 3_000)
        repository.addRepayment(sara, 10_000, today, "")
        val viewModel = debts()
        runCurrent()

        assertEquals(listOf("Yacine"), viewModel.uiState.value.debts.map { it.debt.person })
        assertEquals(5_000L to 3_000L, viewModel.uiState.value.owedToMeMinor to viewModel.uiState.value.iOweMinor)
        assertEquals(2_000L, viewModel.uiState.value.netMinor)

        viewModel.setShowSettled(true)
        runCurrent()
        assertEquals(listOf("Sara"), viewModel.uiState.value.debts.map { it.debt.person })

        // Tapping a direction tile leaves the Settled view so the open debts return immediately.
        viewModel.selectView(DebtsView.I_OWE)
        runCurrent()
        assertEquals(false, viewModel.uiState.value.showSettled)
        assertEquals(listOf("Nadia"), viewModel.uiState.value.debts.map { it.debt.person })
    }

    @Test
    fun thePeopleViewListsNetBalancesAndNoDebts() = runTest {
        add("Sara", DebtDirection.OWED_TO_ME, 10_000)
        add("Sara", DebtDirection.I_OWE, 4_000)
        val viewModel = debts()

        viewModel.selectView(DebtsView.PEOPLE)
        runCurrent()

        assertEquals(emptyList<String>(), viewModel.uiState.value.debts.map { it.debt.person })
        assertEquals(listOf("Sara" to 6_000L), viewModel.uiState.value.people.map { it.person to it.netMinor })
    }

    @Test
    fun theFormCannotBeSavedBelowWhatHasBeenPaid() {
        val form = DebtForm(person = "Sara", amountText = "500", date = today)

        assertEquals(true, form.canSave("DZD", paidMinor = 50_000))
        assertEquals(false, form.canSave("DZD", paidMinor = 50_001))
        assertEquals(false, form.copy(person = "  ").canSave("DZD", paidMinor = 0))
        assertEquals(false, form.copy(amountText = "").canSave("DZD", paidMinor = 0))
        assertEquals(false, form.copy(amountText = "0").canSave("DZD", paidMinor = 0))
    }
}
