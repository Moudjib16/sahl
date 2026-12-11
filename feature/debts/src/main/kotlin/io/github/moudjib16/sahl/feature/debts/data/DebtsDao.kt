package io.github.moudjib16.sahl.feature.debts.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// An abstract class rather than an interface so a repayment can be checked and inserted in one @Transaction.
@Dao
abstract class DebtsDao {
    @Query(
        """
        SELECT d.*, COALESCE((SELECT SUM(r.amountMinor) FROM debt_repayments r WHERE r.debtId = d.id), 0) AS paidMinor
        FROM debts d
        ORDER BY d.date DESC, d.id DESC
        """,
    )
    abstract fun observeSummaries(): Flow<List<DebtSummary>>

    @Query(
        """
        SELECT d.*, COALESCE((SELECT SUM(r.amountMinor) FROM debt_repayments r WHERE r.debtId = d.id), 0) AS paidMinor
        FROM debts d WHERE d.id = :id
        """,
    )
    abstract fun observeSummary(id: Long): Flow<DebtSummary?>

    @Query(
        """
        SELECT d.*, COALESCE((SELECT SUM(r.amountMinor) FROM debt_repayments r WHERE r.debtId = d.id), 0) AS paidMinor
        FROM debts d
        WHERE d.person LIKE '%' || :escapedQuery || '%' ESCAPE '\'
           OR d.note LIKE '%' || :escapedQuery || '%' ESCAPE '\'
        ORDER BY (d.amountMinor - COALESCE((SELECT SUM(r.amountMinor) FROM debt_repayments r WHERE r.debtId = d.id), 0)) <= 0,
                 d.date DESC, d.id DESC
        """,
    )
    abstract fun search(escapedQuery: String): Flow<List<DebtSummary>>

    @Query("SELECT * FROM debt_repayments WHERE debtId = :debtId ORDER BY date DESC, id DESC")
    abstract fun observeRepayments(debtId: Long): Flow<List<Repayment>>

    @Query("SELECT * FROM debts WHERE id = :id")
    abstract suspend fun getDebt(id: Long): Debt?

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM debt_repayments WHERE debtId = :debtId")
    abstract suspend fun paidMinor(debtId: Long): Long

    @Insert
    abstract suspend fun insertDebt(debt: Debt): Long

    @Update
    abstract suspend fun updateDebt(debt: Debt)

    @Delete
    abstract suspend fun deleteDebt(debt: Debt)

    @Insert
    abstract suspend fun insertRepayment(repayment: Repayment): Long

    @Delete
    abstract suspend fun deleteRepayment(repayment: Repayment)

    /** Adds the repayment unless it is not positive or is more than what is still owed; returns whether it was added. */
    @Transaction
    open suspend fun addRepayment(repayment: Repayment): Boolean {
        val debt = getDebt(repayment.debtId) ?: return false
        val remaining = debt.amountMinor - paidMinor(repayment.debtId)
        if (repayment.amountMinor <= 0 || repayment.amountMinor > remaining) return false
        insertRepayment(repayment)
        return true
    }

    @Query("SELECT * FROM debts")
    abstract suspend fun getDebts(): List<Debt>

    @Query("SELECT * FROM debt_repayments")
    abstract suspend fun getRepayments(): List<Repayment>

    @Insert
    abstract suspend fun insertDebts(debts: List<Debt>)

    @Insert
    abstract suspend fun insertRepayments(repayments: List<Repayment>)

    @Query("DELETE FROM debt_repayments")
    abstract suspend fun deleteAllRepayments()

    @Query("DELETE FROM debts")
    abstract suspend fun deleteAllDebts()
}
