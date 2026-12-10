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
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class BudgetDaoTest {
    private lateinit var database: BudgetDatabase
    private val now = Instant.parse("2026-12-07T10:00:00Z")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
            .addCallback(SeedBudgetDefaults("Cash") { "category ${it.icon}" })
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun category(type: TransactionType) = database.categoryDao().observeAll().first().first { it.type == type }

    private suspend fun record(accountId: Long, type: TransactionType, amountMinor: Long, date: LocalDate = LocalDate.of(2026, 12, 7)) {
        database.transactionDao().insert(
            Transaction(accountId = accountId, categoryId = category(type).id, amountMinor = amountMinor, type = type, date = date, createdAt = now),
        )
    }

    private suspend fun balances() = database.accountDao().observeWithBalances().first().associate { it.account.name to it.balanceMinor }

    @Test
    fun newDatabaseHasCashAccountAndDefaultCategories() = runTest {
        val accounts = database.accountDao().observeWithBalances().first()
        val categories = database.categoryDao().observeAll().first()

        assertEquals(listOf("Cash"), accounts.map { it.account.name })
        assertEquals(9, categories.count { it.type == TransactionType.EXPENSE })
        assertEquals(3, categories.count { it.type == TransactionType.INCOME })
    }

    @Test
    fun balanceIsInitialPlusIncomeMinusExpenses() = runTest {
        val bank = database.accountDao().insert(Account(name = "Bank", type = AccountType.BANK, initialBalanceMinor = 100_000))
        record(bank, TransactionType.INCOME, 50_000)
        record(bank, TransactionType.EXPENSE, 20_000)
        record(bank, TransactionType.EXPENSE, 150_000)

        assertEquals(-20_000L, balances()["Bank"])
    }

    @Test
    fun accountsOnlyCountTheirOwnTransactions() = runTest {
        val cash = database.accountDao().observeWithBalances().first().single().account.id
        val bank = database.accountDao().insert(Account(name = "Bank", type = AccountType.BANK, initialBalanceMinor = 5_000))
        record(cash, TransactionType.EXPENSE, 1_250)

        assertEquals(mapOf("Cash" to -1_250L, "Bank" to 5_000L), balances())
    }

    @Test
    fun transfersMoveMoneyBetweenBalances() = runTest {
        val cash = database.accountDao().observeWithBalances().first().single().account.id
        val bank = database.accountDao().insert(Account(name = "Bank", type = AccountType.BANK, initialBalanceMinor = 10_000))
        record(cash, TransactionType.INCOME, 3_000)
        database.transferDao().insert(Transfer(fromAccountId = bank, toAccountId = cash, amountMinor = 4_000, date = LocalDate.of(2026, 12, 7), createdAt = now))
        database.transferDao().insert(Transfer(fromAccountId = cash, toAccountId = bank, amountMinor = 500, date = LocalDate.of(2026, 12, 8), createdAt = now))

        assertEquals(mapOf("Cash" to 6_500L, "Bank" to 6_500L), balances())
    }

    @Test
    fun transactionsAreFilteredByDateRangeAndAccount() = runTest {
        val cash = database.accountDao().observeWithBalances().first().single().account.id
        val bank = database.accountDao().insert(Account(name = "Bank", type = AccountType.BANK))
        record(cash, TransactionType.EXPENSE, 1, LocalDate.of(2026, 11, 30))
        record(cash, TransactionType.EXPENSE, 2, LocalDate.of(2026, 12, 1))
        record(bank, TransactionType.EXPENSE, 3, LocalDate.of(2026, 12, 31))
        record(cash, TransactionType.EXPENSE, 4, LocalDate.of(2027, 1, 1))

        val december = database.transactionDao().observe(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null, null).first()
        val decemberCash = database.transactionDao().observe(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), cash, null).first()

        assertEquals(listOf(3L, 2L), december.map { it.amountMinor })
        assertEquals(listOf(2L), decemberCash.map { it.amountMinor })
    }

    @Test
    fun settingABudgetTwiceKeepsTheLatestLimit() = runTest {
        val food = category(TransactionType.EXPENSE).id
        val month = YearMonth.of(2026, 12)
        database.budgetDao().upsert(Budget(categoryId = food, month = month, limitMinor = 1_000))
        database.budgetDao().upsert(Budget(categoryId = food, month = month, limitMinor = 2_000))

        assertEquals(listOf(2_000L), database.budgetDao().observeForMonth(month).first().map { it.limitMinor })
    }
}
