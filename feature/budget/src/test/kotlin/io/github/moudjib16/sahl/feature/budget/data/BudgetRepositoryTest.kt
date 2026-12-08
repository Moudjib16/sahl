package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class BudgetRepositoryTest {
    private lateinit var database: BudgetDatabase
    private lateinit var repository: BudgetRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneId.of("Africa/Algiers"))
    private val december = YearMonth.of(2026, 12)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { it.icon })
            .allowMainThreadQueries()
            .build()
        repository = BudgetRepository(database.accountDao(), database.categoryDao(), database.transactionDao(), database.budgetDao(), clock)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun categoryId(icon: String, type: TransactionType = TransactionType.EXPENSE) =
        repository.categories.first().first { it.name == icon && it.type == type }.id

    private suspend fun spend(icon: String, amountMinor: Long, date: LocalDate, type: TransactionType = TransactionType.EXPENSE) {
        repository.saveTransaction(
            Transaction(
                accountId = repository.accounts.first().first().account.id,
                categoryId = categoryId(icon, type),
                amountMinor = amountMinor,
                type = type,
                date = date,
                createdAt = clock.instant(),
            ),
        )
    }

    private suspend fun line(icon: String) = repository.observeBudgetLines(december).first().single { it.category.name == icon }

    @Test
    fun budgetLinesSumOnlyThisMonthsExpenses() = runTest {
        repository.setBudget(categoryId("food"), december, 20_000)
        spend("food", 5_000, LocalDate.of(2026, 12, 1))
        spend("food", 2_500, LocalDate.of(2026, 12, 31))
        spend("food", 9_999, LocalDate.of(2026, 11, 30))
        spend("salary", 100_000, LocalDate.of(2026, 12, 5), TransactionType.INCOME)

        assertEquals(BudgetLine(line("food").category, 20_000, 7_500), line("food"))
        assertEquals(9, repository.observeBudgetLines(december).first().size)
    }

    @Test
    fun clearingALimitRemovesIt() = runTest {
        repository.setBudget(categoryId("food"), december, 20_000)
        repository.setBudget(categoryId("food"), december, null)

        assertEquals(null, line("food").limitMinor)
    }

    @Test
    fun anEmptyMonthStartsWithTheLatestEarlierLimitsOfActiveCategories() = runTest {
        repository.setBudget(categoryId("food"), YearMonth.of(2026, 9), 99_000)
        repository.setBudget(categoryId("food"), YearMonth.of(2026, 10), 20_000)
        repository.setBudget(categoryId("home"), YearMonth.of(2026, 10), 50_000)
        val home = repository.categories.first().first { it.name == "home" }
        repository.saveCategory(home.copy(archived = true))

        assertEquals(20_000L, line("food").limitMinor)
        assertEquals(false, repository.observeBudgetLines(december).first().any { it.category.name == "home" })
    }

    @Test
    fun copyingLimitsLeavesSetMonthsAndPastMonthsAlone() = runTest {
        val november = YearMonth.of(2026, 11)
        repository.setBudget(categoryId("food"), YearMonth.of(2026, 10), 20_000)
        repository.setBudget(categoryId("bills"), december, 7_000)

        assertEquals(null, line("food").limitMinor)
        assertEquals(null, repository.observeBudgetLines(november).first().single { it.category.name == "food" }.limitMinor)
    }

    @Test
    fun archivedCategoriesOnlyShowWhenTheyAffectTheMonth() = runTest {
        val all = repository.categories.first()
        val home = all.first { it.name == "home" }
        val bills = all.first { it.name == "bills" }
        repository.saveCategory(home.copy(archived = true))
        repository.saveCategory(bills.copy(archived = true))
        spend("bills", 3_000, LocalDate.of(2026, 12, 2))

        val names = repository.observeBudgetLines(december).first().map { it.category.name }
        assertEquals(false, "home" in names)
        assertEquals(true, "bills" in names)
    }
}
