package io.github.moudjib16.sahl.feature.budget.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.budget.BudgetIntentHandler
import io.github.moudjib16.sahl.feature.budget.TransactionEditRoute
import io.github.moudjib16.sahl.feature.budget.data.BudgetDatabase
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.FakeRecurringScheduler
import io.github.moudjib16.sahl.feature.budget.data.SeedBudgetDefaults
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TransactionEditViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scheduler = TestCoroutineScheduler()
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneId.of("Africa/Algiers"))
    private lateinit var database: BudgetDatabase
    private lateinit var repository: BudgetRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { "${it.type} ${it.icon}" })
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = BudgetRepository(database, clock, FakeRecurringScheduler())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.preferences() =
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") })

    @Test
    fun intentHandlerMapsRecordTransactionToRoute() {
        val handler = BudgetIntentHandler()
        val date = LocalDate.of(2026, 12, 10)
        val route = handler.routeFor(
            FeatureIntent.RecordTransaction(
                kind = TransactionKind.INCOME,
                amountMinor = 25_050,
                date = date,
                note = "  Sara  ",
                categoryHint = "other",
            ),
        )

        assertEquals(
            TransactionEditRoute(
                initialType = TransactionType.INCOME,
                initialAmountMinor = 25_050,
                initialDateEpochDay = date.toEpochDay(),
                initialNote = "Sara",
                initialCategoryHint = "other",
            ),
            route,
        )
    }

    @Test
    fun intentHandlerDropsNonPositiveAmountsAndBlankNotes() {
        val handler = BudgetIntentHandler()
        val route = handler.routeFor(
            FeatureIntent.RecordTransaction(
                kind = TransactionKind.EXPENSE,
                amountMinor = 0,
                note = "   ",
                categoryHint = "shopping",
            ),
        )

        assertEquals(
            TransactionEditRoute(
                initialType = TransactionType.EXPENSE,
                initialAmountMinor = null,
                initialDateEpochDay = null,
                initialNote = null,
                initialCategoryHint = "shopping",
            ),
            route,
        )
    }

    @Test
    fun prefillsNewFormFromRouteAndMatchesCategoryHint() = runTest(scheduler) {
        val date = LocalDate.of(2026, 12, 11)
        val savedState = SavedStateHandle(
            mapOf(
                "initialType" to TransactionType.INCOME,
                "initialAmountMinor" to 15_000L,
                "initialDateEpochDay" to date.toEpochDay(),
                "initialNote" to "Sara",
                "initialCategoryHint" to "other",
            ),
        )
        val viewModel = TransactionEditViewModel(repository, preferences(), clock, savedState)
        advanceUntilIdle()

        val incomeOther = repository.categories.first().first { it.type == TransactionType.INCOME && it.icon == "other" }
        val cash = repository.accounts.first().first().account
        val form = viewModel.form
        assertNotNull(form)
        assertEquals(TransactionType.INCOME, form!!.type)
        assertEquals("150", form.amountText)
        assertEquals(date, form.date)
        assertEquals("Sara", form.note)
        assertEquals(incomeOther.id, form.categoryId)
        assertEquals(cash.id, form.accountId)
    }

    @Test
    fun archivedHintedCategoryLeavesSelectionUnset() = runTest(scheduler) {
        val shopping = repository.categories.first().first { it.type == TransactionType.EXPENSE && it.icon == "shopping" }
        repository.saveCategory(shopping.copy(archived = true))
        val savedState = SavedStateHandle(mapOf("initialCategoryHint" to "shopping", "initialNote" to "Bread"))

        val viewModel = TransactionEditViewModel(repository, preferences(), clock, savedState)
        advanceUntilIdle()

        val form = viewModel.form!!
        assertEquals(0L, form.categoryId)
        assertEquals("Bread", form.note)
        assertEquals("", form.amountText)
    }
}
