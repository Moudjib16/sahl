package io.github.moudjib16.sahl.feature.debts.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class DebtsBackupTest {
    private val databases = mutableListOf<DebtsDatabase>()
    private val now = Instant.parse("2026-12-09T08:00:00Z")
    private val today = LocalDate.of(2026, 12, 9)

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DebtsDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    private suspend fun DebtsDatabase.withSampleData(): DebtsDatabase {
        val dao = debtsDao()
        val sara = dao.insertDebt(Debt(person = "Sara", direction = DebtDirection.OWED_TO_ME, amountMinor = 100_000, date = today, dueDate = today.plusDays(30), note = "Rent", createdAt = now))
        dao.insertDebt(Debt(person = "Nadia", direction = DebtDirection.I_OWE, amountMinor = 25_000, date = today, createdAt = now))
        dao.insertRepayment(Repayment(debtId = sara, amountMinor = 40_000, date = today, note = "Cash"))
        return this
    }

    @Test
    fun exportedDataReplacesWhatWasThere() = runTest {
        val source = database().withSampleData()
        val exported = DebtsBackup(source).export()

        val target = database()
        target.debtsDao().insertDebt(Debt(person = "Old", direction = DebtDirection.I_OWE, amountMinor = 1, date = today, createdAt = now))
        DebtsBackup(target).prepareImport(exported)()

        assertEquals(source.debtsDao().getDebts(), target.debtsDao().getDebts())
        assertEquals(source.debtsDao().getRepayments(), target.debtsDao().getRepayments())
    }

    private fun JsonObject.replacing(key: String, transform: (JsonObject) -> JsonObject) =
        JsonObject(this + (key to JsonArray(getValue(key).jsonArray.map { transform(it.jsonObject) })))

    @Test
    fun aRepaymentWhoseDebtIsMissingIsRejectedBeforeAnythingChanges() = runTest {
        val exported = DebtsBackup(database().withSampleData()).export().jsonObject
        val broken = exported.replacing("repayments") { JsonObject(it + ("debtId" to JsonPrimitive(99))) }

        val target = database().withSampleData()
        val before = target.debtsDao().getRepayments()
        assertThrows(IllegalArgumentException::class.java) { DebtsBackup(target).prepareImport(broken) }
        assertEquals(before, target.debtsDao().getRepayments())
    }

    @Test
    fun aDebtRepaidMoreThanItWasIsRejected() = runTest {
        val exported = DebtsBackup(database().withSampleData()).export().jsonObject
        val broken = exported.replacing("repayments") { JsonObject(it + ("amountMinor" to JsonPrimitive(100_001))) }

        assertThrows(IllegalArgumentException::class.java) { DebtsBackup(database()).prepareImport(broken) }
    }

    @Test
    fun aDebtWithoutAPositiveAmountIsRejected() = runTest {
        val exported = DebtsBackup(database().withSampleData()).export().jsonObject
        val broken = exported.replacing("debts") { JsonObject(it + ("amountMinor" to JsonPrimitive(0))) }

        assertThrows(IllegalArgumentException::class.java) { DebtsBackup(database()).prepareImport(broken) }
    }
}
