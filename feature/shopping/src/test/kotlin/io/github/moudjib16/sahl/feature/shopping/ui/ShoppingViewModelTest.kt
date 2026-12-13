package io.github.moudjib16.sahl.feature.shopping.ui

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.shopping.data.SeedDefaultList
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingDatabase
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ShoppingViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private lateinit var database: ShoppingDatabase
    private lateinit var repository: ShoppingRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShoppingDatabase::class.java)
            .addCallback(SeedDefaultList("Groceries"))
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = ShoppingRepository(database.shoppingDao(), Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC))
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    /** A view model whose state is being watched, as the screen would. */
    private fun TestScope.shopping(links: FeatureLinks = FeatureLinks { null }) =
        ShoppingViewModel(repository, links, SavedStateHandle()).also { viewModel ->
            backgroundScope.launch { viewModel.uiState.collect {} }
            runCurrent()
        }

    private fun TestScope.add(viewModel: ShoppingViewModel, name: String, quantity: String = "") {
        viewModel.updateNewName(name)
        viewModel.updateNewQuantity(quantity)
        viewModel.addItem()
        runCurrent()
    }

    @Test
    fun quickAddPutsTheItemFirstAndEmptiesTheFields() = runTest {
        val viewModel = shopping()

        add(viewModel, "Bread")
        add(viewModel, " Milk ", "2 L")
        assertEquals("" to "", viewModel.newName to viewModel.newQuantity)

        add(viewModel, "   ")
        assertEquals(listOf("Milk" to "2 L", "Bread" to null), viewModel.uiState.value.toBuy.map { it.name to it.quantity })
    }

    @Test
    fun clearingTheCartCanBeUndone() = runTest {
        val viewModel = shopping()
        add(viewModel, "Bread")
        add(viewModel, "Milk")
        add(viewModel, "Eggs")
        viewModel.uiState.value.toBuy.filter { it.name != "Eggs" }.forEach(viewModel::toggle)
        runCurrent()
        assertEquals(setOf("Bread", "Milk"), viewModel.uiState.value.inCart.map { it.name }.toSet())

        viewModel.events.test {
            viewModel.clearChecked()
            runCurrent()
            val cleared = awaitItem()
            assertEquals(emptyList<String>(), viewModel.uiState.value.inCart.map { it.name })

            viewModel.undo(cleared)
            runCurrent()
        }
        assertEquals(setOf("Bread", "Milk"), viewModel.uiState.value.inCart.map { it.name }.toSet())
        assertEquals(listOf("Eggs"), viewModel.uiState.value.toBuy.map { it.name })
    }

    @Test
    fun theLastListCannotBeDeleted() = runTest {
        val viewModel = shopping()

        viewModel.deleteList(viewModel.uiState.value.list!!)
        runCurrent()

        assertEquals(listOf("Groceries"), repository.lists.first().map { it.name })
    }

    @Test
    fun checkingAnItemOffersLoggingAnExpenseWithItsNameAndQuantity() = runTest {
        var captured: FeatureIntent? = null
        val viewModel = shopping(
            FeatureLinks { intent ->
                captured = intent
                "budget-route"
            },
        )
        add(viewModel, "Milk", "2 L")
        val item = viewModel.uiState.value.toBuy.single()

        viewModel.events.test {
            viewModel.toggle(item)
            runCurrent()
            assertEquals(ShoppingEvent.Checked(item, "budget-route"), awaitItem())
            assertEquals(
                FeatureIntent.RecordTransaction(TransactionKind.EXPENSE, note = "Milk (2 L)", categoryHint = "shopping"),
                captured,
            )

            // Unchecking an item already in the cart never prompts to log an expense.
            viewModel.toggle(viewModel.uiState.value.inCart.single())
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun checkingAnItemStaysSilentWhenBudgetLinkIsUnavailable() = runTest {
        val viewModel = shopping(FeatureLinks { null })
        add(viewModel, "Bread")
        val item = viewModel.uiState.value.toBuy.single()

        viewModel.events.test {
            viewModel.toggle(item)
            runCurrent()
            expectNoEvents()
        }
    }
}
