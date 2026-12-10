package io.github.moudjib16.sahl.feature.budget.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.BudgetDatabase
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.FakeRecurringScheduler
import io.github.moudjib16.sahl.feature.budget.data.SeedBudgetDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AccountsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var database: BudgetDatabase
    private lateinit var repository: BudgetRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { it.icon })
            .allowMainThreadQueries()
            .build()
        repository = BudgetRepository(database, Clock.systemUTC(), FakeRecurringScheduler())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel() = AccountsViewModel(
        repository,
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") }),
    )

    private suspend fun activeNames() = repository.accounts.first().filter { !it.account.archived }.map { it.account.name }

    @Test
    fun theLastActiveAccountCannotBeArchived() = runTest {
        val viewModel = viewModel()
        viewModel.state.test {
            val cash = awaitState { it.accounts.isNotEmpty() }.accounts.single().account
            viewModel.save(cash.copy(archived = true))
            assertEquals(listOf("Cash"), activeNames())

            viewModel.save(Account(name = "CCP", type = AccountType.CCP))
            awaitState { it.active.size == 2 }
            viewModel.save(cash.copy(archived = true))
            awaitState { it.archived.size == 1 }
            assertEquals(listOf("CCP"), activeNames())
        }
    }

    // Skips the null placeholder and the intermediate states Room emits from its own threads.
    private suspend fun ReceiveTurbine<AccountsUiState?>.awaitState(matches: (AccountsUiState) -> Boolean): AccountsUiState {
        while (true) {
            val state = awaitItem()
            if (state != null && matches(state)) return state
        }
    }
}
