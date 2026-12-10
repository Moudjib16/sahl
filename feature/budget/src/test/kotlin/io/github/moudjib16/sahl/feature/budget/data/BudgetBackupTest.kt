package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class BudgetBackupTest {
    private val databases = mutableListOf<BudgetDatabase>()

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java)
        .addCallback(SeedBudgetDefaults("Cash") { "${it.type} ${it.icon}" })
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    @Test
    fun everyTableComesBackUnchanged() = runTest {
        val source = database()
        val ccp = source.accountDao().insert(Account(name = "CCP", type = AccountType.CCP, initialBalanceMinor = 1_000_000))
        source.accountDao().insert(Account(name = "Card", type = AccountType.BANK, initialBalanceMinor = -25_000))
        val food = source.categoryDao().getAll().first { it.name == "EXPENSE food" }
        source.transactionDao().insert(
            Transaction(accountId = ccp, categoryId = food.id, amountMinor = 150_050, type = TransactionType.EXPENSE, date = LocalDate.of(2026, 12, 3), note = "Market", createdAt = Instant.parse("2026-12-03T18:00:00Z")),
        )
        source.budgetDao().upsert(Budget(categoryId = food.id, month = YearMonth.of(2026, 12), limitMinor = 2_000_000))
        source.categoryDao().update(food.copy(archived = true))
        val exported = BudgetBackup(source).export()

        val target = database()
        BudgetBackup(target).prepareImport(exported)()

        assertEquals(source.accountDao().getAll(), target.accountDao().getAll())
        assertEquals(source.categoryDao().getAll(), target.categoryDao().getAll())
        assertEquals(source.transactionDao().getAll(), target.transactionDao().getAll())
        assertEquals(source.budgetDao().getAll(), target.budgetDao().getAll())
    }

    // Written by version 1 of the app; old backup files must keep restoring as the format grows.
    @Test
    fun aVersionOneBackupStillRestores() = runTest {
        val fixture = Json.parseToJsonElement(javaClass.getResource("/backup-v1-budget.json")!!.readText())
        val target = database()

        BudgetBackup(target).prepareImport(fixture)()

        assertEquals(listOf(Account(id = 1, name = "Cash", type = AccountType.CASH, initialBalanceMinor = 0)), target.accountDao().getAll())
        assertEquals(12, target.categoryDao().getAll().size)
        assertEquals(
            listOf(Transaction(id = 1, accountId = 1, categoryId = 1, amountMinor = 150_000, type = TransactionType.EXPENSE, date = LocalDate.of(2026, 12, 8), note = "Groceries", createdAt = Instant.parse("2026-12-08T19:20:00Z"))),
            target.transactionDao().getAll(),
        )
        assertEquals(listOf(Budget(id = 1, categoryId = 1, month = YearMonth.of(2026, 12), limitMinor = 2_000_000)), target.budgetDao().getAll())
    }

    @Test
    fun unreadableDataIsRejectedBeforeAnythingChanges() = runTest {
        val exported = BudgetBackup(database()).export().jsonObject
        val target = database()
        val before = target.accountDao().getAll()

        assertThrows(SerializationException::class.java) {
            BudgetBackup(target).prepareImport(JsonObject(exported + ("accounts" to JsonPrimitive("not a list"))))
        }
        assertEquals(before, target.accountDao().getAll())
    }
}
