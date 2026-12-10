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
    private val scheduler = FakeRecurringScheduler()
    private val clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneId.of("Africa/Algiers"))
    private val december = YearMonth.of(2026, 12)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { it.icon })
            .allowMainThreadQueries()
            .build()
        repository = BudgetRepository(database, clock, scheduler)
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

    private suspend fun cashId() = repository.accounts.first().first().account.id

    private suspend fun startMonthlyRent(start: LocalDate) = repository.saveTransaction(
        Transaction(accountId = cashId(), categoryId = categoryId("home"), amountMinor = 30_000, type = TransactionType.EXPENSE, date = start, createdAt = clock.instant()),
        Repeat.MONTHLY,
    )

    private suspend fun rentDates() =
        repository.observeTransactionsBetween(YearMonth.of(2026, 1), december).first().map { it.date }.sorted()

    @Test
    fun aRepeatingTransactionCatchesUpFromItsStartDate() = runTest {
        startMonthlyRent(LocalDate.of(2026, 8, 31))

        val expected = listOf(LocalDate.of(2026, 8, 31), LocalDate.of(2026, 9, 30), LocalDate.of(2026, 10, 31), LocalDate.of(2026, 11, 30))
        assertEquals(expected, rentDates())
        assertEquals(LocalDate.of(2026, 12, 31), repository.recurring.first().single().nextDate)
        assertEquals(true, scheduler.scheduled)
    }

    @Test
    fun addingDueRecurringTwiceAddsEachDateOnce() = runTest {
        startMonthlyRent(LocalDate.of(2026, 11, 7))
        repository.addDueRecurring()
        repository.addDueRecurring()

        assertEquals(listOf(LocalDate.of(2026, 11, 7), LocalDate.of(2026, 12, 7)), rentDates())
    }

    @Test
    fun stoppingARuleKeepsWhatItAdded() = runTest {
        startMonthlyRent(LocalDate.of(2026, 11, 7))
        repository.stopRecurring(repository.recurring.first().single())

        assertEquals(emptyList<Recurring>(), repository.recurring.first())
        assertEquals(2, rentDates().size)
    }

    @Test
    fun transfersMoveBalancesButNotSpending() = runTest {
        val bank = repository.saveAccount(Account(name = "Bank", type = AccountType.BANK, initialBalanceMinor = 50_000))
        val transfer = Transfer(fromAccountId = bank, toAccountId = cashId(), amountMinor = 20_000, date = LocalDate.of(2026, 12, 3), createdAt = clock.instant())
        val id = repository.saveTransfer(transfer)

        assertEquals(listOf(20_000L, 30_000L), repository.accounts.first().map { it.balanceMinor })
        assertEquals(0L, repository.observeBudgetLines(december).first().sumOf { it.spentMinor })
        assertEquals(listOf(transfer.copy(id = id)), repository.observeTransfers(december, bank).first())

        repository.deleteTransfer(transfer.copy(id = id))
        assertEquals(emptyList<Transfer>(), repository.observeTransfers(december).first())
        repository.restoreTransfer(transfer.copy(id = id))
        assertEquals(id, repository.getTransfer(id)?.id)
    }
}
