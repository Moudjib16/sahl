package io.github.moudjib16.sahl.feature.debts.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class DebtsRepositoryTest {
    private lateinit var database: DebtsDatabase
    private lateinit var repository: DebtsRepository
    private val today = LocalDate.of(2026, 12, 9)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DebtsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DebtsRepository(database.debtsDao(), Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC))
    }

    @After
    fun tearDown() = database.close()

    private suspend fun lend(person: String, amountMinor: Long, dueDate: LocalDate? = null) =
        repository.add(person, DebtDirection.OWED_TO_ME, amountMinor, today, dueDate, "")

    private suspend fun borrow(person: String, amountMinor: Long) =
        repository.add(person, DebtDirection.I_OWE, amountMinor, today, null, "")

    private suspend fun summary(id: Long) = repository.summary(id).first()!!

    @Test
    fun partialRepaymentsAddUpExactlyAndSettleTheDebt() = runTest {
        val id = lend("Sara", 100_000)

        // Thirds that do not divide evenly: integer centimes lose nothing.
        assertTrue(repository.addRepayment(id, 33_333, today, ""))
        assertTrue(repository.addRepayment(id, 33_333, today, ""))
        assertEquals(33_334L, summary(id).remainingMinor)
        assertFalse(summary(id).isSettled)

        assertTrue(repository.addRepayment(id, 33_334, today, ""))
        assertEquals(100_000L, summary(id).paidMinor)
        assertEquals(0L, summary(id).remainingMinor)
        assertTrue(summary(id).isSettled)
    }

    @Test
    fun aRepaymentLargerThanWhatIsLeftIsRefused() = runTest {
        val id = lend("Sara", 10_000)
        repository.addRepayment(id, 6_000, today, "")

        assertFalse(repository.addRepayment(id, 4_001, today, ""))
        assertFalse(repository.addRepayment(id, 0, today, ""))
        assertFalse(repository.addRepayment(id, -5, today, ""))
        assertFalse(repository.addRepayment(id + 1, 100, today, ""))

        assertEquals(listOf(6_000L), repository.repayments(id).first().map { it.amountMinor })
        assertEquals(4_000L, summary(id).remainingMinor)
    }

    @Test
    fun deletingARepaymentReopensTheDebtAndUndoPutsItBack() = runTest {
        val id = lend("Sara", 10_000)
        repository.addRepayment(id, 10_000, today, "Cash")
        val repayment = repository.repayments(id).first().single()
        assertTrue(summary(id).isSettled)

        repository.deleteRepayment(repayment)
        assertEquals(10_000L, summary(id).remainingMinor)
        assertFalse(summary(id).isSettled)

        repository.restoreRepayment(repayment)
        assertEquals(repayment, repository.repayments(id).first().single())
        assertTrue(summary(id).isSettled)
    }

    @Test
    fun undoingADeletedRepaymentIsRefusedWhenItWouldOverpay() = runTest {
        val id = lend("Sara", 10_000)
        repository.addRepayment(id, 6_000, today, "")
        val repayment = repository.repayments(id).first().single()
        repository.deleteRepayment(repayment)
        repository.addRepayment(id, 7_000, today, "")

        assertFalse(repository.restoreRepayment(repayment))
        assertEquals(3_000L, summary(id).remainingMinor)
    }

    @Test
    fun deletingADebtDeletesItsRepayments() = runTest {
        val id = lend("Sara", 10_000)
        repository.addRepayment(id, 2_000, today, "")

        repository.delete(summary(id).debt)

        assertEquals(emptyList<DebtSummary>(), repository.summaries.first())
        assertEquals(emptyList<Repayment>(), database.debtsDao().getRepayments())
    }

    @Test
    fun textIsTrimmedAndABlankNoteIsDropped() = runTest {
        val id = repository.add("  Sara ", DebtDirection.OWED_TO_ME, 500, today, null, "   ")

        assertEquals("Sara", summary(id).debt.person)
        assertEquals(null, summary(id).debt.note)
    }

    @Test
    fun totalsCountOnlyWhatIsStillOpen() = runTest {
        val sara = lend("Sara", 100_000)
        lend("Yacine", 50_000)
        val omar = lend("Omar", 20_000)
        borrow("Nadia", 30_000)
        repository.addRepayment(sara, 40_000, today, "")
        repository.addRepayment(omar, 20_000, today, "")

        val all = repository.summaries.first()
        assertEquals(110_000L, all.openTotalMinor(DebtDirection.OWED_TO_ME))
        assertEquals(30_000L, all.openTotalMinor(DebtDirection.I_OWE))
        assertEquals(80_000L, all.netMinor())
    }

    @Test
    fun peopleAreGroupedWithANetBalanceEach() = runTest {
        lend("Sara", 100_000)
        repository.add("sara ", DebtDirection.I_OWE, 25_000, today, null, "")
        lend("Yacine", 50_000)
        borrow("Nadia", 90_000)
        val settled = lend("Omar", 20_000)
        repository.addRepayment(settled, 20_000, today, "")

        val people = repository.summaries.first().byPerson()

        // Largest balance first. Omar is settled and left out; "sara " joins Sara and is shown as on the newest debt.
        assertEquals(
            listOf(PersonBalance("Nadia", -90_000, 1), PersonBalance("sara", 75_000, 2), PersonBalance("Yacine", 50_000, 1)),
            people,
        )
    }

    @Test
    fun aDebtIsOverdueOnlyWhileOpenAndPastItsDueDate() = runTest {
        val late = lend("Sara", 10_000, dueDate = today.minusDays(1))
        val dueToday = lend("Yacine", 10_000, dueDate = today)
        val paidLate = lend("Omar", 10_000, dueDate = today.minusDays(5))
        val noDate = lend("Nadia", 10_000)
        repository.addRepayment(paidLate, 10_000, today, "")

        assertTrue(summary(late).isOverdue(today))
        assertFalse(summary(dueToday).isOverdue(today))
        assertFalse(summary(paidLate).isOverdue(today))
        assertFalse(summary(noDate).isOverdue(today))
    }
}
