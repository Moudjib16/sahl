package io.github.moudjib16.sahl.feature.budget.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.data.BudgetDatabase
import io.github.moudjib16.sahl.feature.budget.data.BudgetLine
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.FakeRecurringScheduler
import io.github.moudjib16.sahl.feature.budget.data.SeedBudgetDefaults
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import io.github.moudjib16.sahl.feature.budget.data.Transfer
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
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BudgetViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var database: BudgetDatabase
    private lateinit var repository: BudgetRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneId.of("Africa/Algiers"))
    private val december = YearMonth.of(2026, 12)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { "${it.type} ${it.icon}" })
            .allowMainThreadQueries()
            .build()
        repository = BudgetRepository(database, clock, FakeRecurringScheduler())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel() = BudgetViewModel(
        repository,
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") }),
        SavedStateHandle(),
        ApplicationProvider.getApplicationContext(),
    )

    private suspend fun foodId() = repository.categories.first().first { it.name == "EXPENSE food" }.id

    private suspend fun spend(amountMinor: Long, date: LocalDate = LocalDate.of(2026, 12, 5)): Transaction {
        val transaction = Transaction(
            accountId = repository.accounts.first().first().account.id,
            categoryId = foodId(),
            amountMinor = amountMinor,
            type = TransactionType.EXPENSE,
            date = date,
            createdAt = clock.instant(),
        )
        return transaction.copy(id = repository.saveTransaction(transaction))
    }

    private suspend fun ReceiveTurbine<TransactionsUiState>.awaitRows(): List<DayRow> {
        while (true) {
            val days = awaitItem().days
            if (days.isNotEmpty()) return days.flatMap { it.rows }
        }
    }

    @Test
    fun transfersShowUntilACategoryIsChosen() = runTest {
        val cash = repository.accounts.first().first().account.id
        val bank = repository.saveAccount(Account(name = "Bank", type = AccountType.BANK))
        repository.saveTransfer(Transfer(fromAccountId = bank, toAccountId = cash, amountMinor = 4_000, date = LocalDate.of(2026, 12, 6), createdAt = clock.instant()))
        spend(1_500)
        val viewModel = viewModel()
        viewModel.transactions.test {
            while (awaitItem().days.flatMap { it.rows }.size < 2) Unit

            viewModel.filterByCategory(foodId())
            while (awaitItem().days.flatMap { it.rows }.any { it is TransferRow }) Unit
        }
    }

    // Room answers from its own threads, so states are awaited until the expected one arrives.
    private suspend fun ReceiveTurbine<BudgetsUiState>.awaitFood(matches: (BudgetLine) -> Boolean): BudgetLine {
        while (true) {
            val food = awaitItem().lines.firstOrNull { it.category.name == "EXPENSE food" }
            if (food != null && matches(food)) return food
        }
    }

    @Test
    fun progressMovesFromOnTrackToNearToOverAsSpendingGrows() = runTest {
        val viewModel = viewModel()
        viewModel.budgets.test {
            viewModel.setLimit(foodId(), 10_000)
            assertEquals(BudgetStatus.ON_TRACK, awaitFood { it.limitMinor == 10_000L }.status)

            spend(8_001)
            assertEquals(BudgetStatus.NEAR_LIMIT, awaitFood { it.spentMinor == 8_001L }.status)

            spend(2_000)
            assertEquals(BudgetStatus.OVER_LIMIT, awaitFood { it.spentMinor == 10_001L }.status)
        }
    }

    @Test
    fun limitsAndSpendingBelongToTheMonthShown() = runTest {
        spend(5_000, LocalDate.of(2026, 11, 20))
        val viewModel = viewModel()
        viewModel.budgets.test {
            viewModel.setLimit(foodId(), 10_000)
            awaitFood { it.limitMinor == 10_000L }

            viewModel.showMonth(december.minusMonths(1))
            val november = awaitFood { it.spentMinor == 5_000L }
            assertEquals(null, november.limitMinor)

            viewModel.showMonth(december)
            assertEquals(0L, awaitFood { it.limitMinor == 10_000L }.spentMinor)
        }
    }

    @Test
    fun removingALimitLeavesTheCategoryWithoutOne() = runTest {
        val viewModel = viewModel()
        viewModel.budgets.test {
            viewModel.setLimit(foodId(), 10_000)
            awaitFood { it.limitMinor == 10_000L }

            viewModel.setLimit(foodId(), null)
            assertEquals(BudgetStatus.NO_LIMIT, awaitFood { it.limitMinor == null }.status)
        }
    }

    @Test
    fun aDeletedTransactionCanBeRestored() = runTest {
        val transaction = spend(1_500)
        val viewModel = viewModel()
        viewModel.transactions.test {
            val row = awaitRows().single()

            viewModel.delete(row)
            assertEquals(row, viewModel.deleted.first())
            while (awaitItem().days.isNotEmpty()) Unit

            viewModel.restore(row)
            while (awaitItem().days.isEmpty()) Unit
            assertEquals(transaction, repository.getTransaction(transaction.id))
        }
    }
}
