package io.github.moudjib16.sahl.feature.debts.data

import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebtsRepository @Inject constructor(
    private val dao: DebtsDao,
    private val clock: Clock,
) {
    val summaries: Flow<List<DebtSummary>> = dao.observeSummaries()

    fun summary(id: Long): Flow<DebtSummary?> = dao.observeSummary(id)

    fun repayments(debtId: Long): Flow<List<Repayment>> = dao.observeRepayments(debtId)

    suspend fun debt(id: Long): Debt? = dao.getDebt(id)

    /** What has been paid back so far, so an edit cannot lower the amount below it. */
    suspend fun paidMinor(debtId: Long): Long = dao.paidMinor(debtId)

    suspend fun add(person: String, direction: DebtDirection, amountMinor: Long, date: LocalDate, dueDate: LocalDate?, note: String): Long =
        dao.insertDebt(
            Debt(
                person = person.trim(),
                direction = direction,
                amountMinor = amountMinor,
                date = date,
                dueDate = dueDate,
                note = note.trim().ifEmpty { null },
                createdAt = clock.instant(),
            ),
        )

    suspend fun update(debt: Debt) = dao.updateDebt(debt.copy(person = debt.person.trim(), note = debt.note?.trim()?.ifEmpty { null }))

    /** Deleting a debt deletes its repayments with it. */
    suspend fun delete(debt: Debt) = dao.deleteDebt(debt)

    /** Returns false, and adds nothing, when the amount is not positive or is more than what is still owed. */
    suspend fun addRepayment(debtId: Long, amountMinor: Long, date: LocalDate, note: String): Boolean =
        dao.addRepayment(Repayment(debtId = debtId, amountMinor = amountMinor, date = date, note = note.trim().ifEmpty { null }))

    suspend fun deleteRepayment(repayment: Repayment) = dao.deleteRepayment(repayment)

    /** Puts a deleted repayment back with its id, for undo; refused if the debt has been paid down in the meantime. */
    suspend fun restoreRepayment(repayment: Repayment): Boolean = dao.addRepayment(repayment)
}
