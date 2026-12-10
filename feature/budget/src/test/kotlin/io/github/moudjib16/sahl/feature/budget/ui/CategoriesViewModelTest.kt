package io.github.moudjib16.sahl.feature.budget.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.github.moudjib16.sahl.feature.budget.data.BudgetDatabase
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.FakeRecurringScheduler
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.SeedBudgetDefaults
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CategoriesViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var viewModel: CategoriesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { "${it.type} ${it.icon}" })
            .allowMainThreadQueries()
            .build()
        viewModel = CategoriesViewModel(
            BudgetRepository(database, Clock.systemUTC(), FakeRecurringScheduler()),
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private suspend fun ReceiveTurbine<List<Category>?>.awaitCategories(matches: (List<Category>) -> Boolean): List<Category> {
        while (true) {
            val categories = awaitItem()
            if (categories != null && matches(categories)) return categories
        }
    }

    private fun List<Category>.activeIncome() = filter { it.type == TransactionType.INCOME && !it.archived }.map { it.name }

    @Test
    fun eachTypeKeepsOneActiveCategory() = runTest {
        viewModel.categories.test {
            val income = awaitCategories { it.isNotEmpty() }.filter { it.type == TransactionType.INCOME }
            viewModel.save(income[0].copy(archived = true))
            viewModel.save(income[1].copy(archived = true))
            val remaining = awaitCategories { it.activeIncome().size == 1 }.activeIncome().single()

            viewModel.save(income.first { it.name == remaining }.copy(archived = true))
            assertEquals(listOf(remaining), database.categoryDao().observeAll().first().activeIncome())
        }
    }
}
