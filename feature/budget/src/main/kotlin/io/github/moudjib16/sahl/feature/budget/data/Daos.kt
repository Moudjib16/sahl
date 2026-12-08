package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

data class AccountBalance(
    @Embedded val account: Account,
    val balanceMinor: Long,
)

@Dao
interface AccountDao {
    @Query(
        """
        SELECT accounts.*,
               accounts.initialBalanceMinor + COALESCE(SUM(
                   CASE transactions.type WHEN 'INCOME' THEN transactions.amountMinor ELSE -transactions.amountMinor END
               ), 0) AS balanceMinor
        FROM accounts
        LEFT JOIN transactions ON transactions.accountId = accounts.id
        GROUP BY accounts.id
        ORDER BY accounts.archived, accounts.id
        """,
    )
    fun observeWithBalances(): Flow<List<AccountBalance>>

    @Insert
    suspend fun insert(account: Account): Long

    @Update
    suspend fun update(account: Account)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY archived, type, id")
    fun observeAll(): Flow<List<Category>>

    @Insert
    suspend fun insert(category: Category): Long

    @Update
    suspend fun update(category: Category)
}

@Dao
interface TransactionDao {
    /** Transactions dated from [from] up to, not including, [until]; null filters match everything. */
    @Query(
        """
        SELECT * FROM transactions
        WHERE date >= :from AND date < :until
          AND (:accountId IS NULL OR accountId = :accountId)
          AND (:categoryId IS NULL OR categoryId = :categoryId)
        ORDER BY date DESC, createdAt DESC
        """,
    )
    fun observe(from: LocalDate, until: LocalDate, accountId: Long?, categoryId: Long?): Flow<List<Transaction>>

    /** Income minus expenses across every account, for days before [before]. */
    @Query(
        """
        SELECT COALESCE(SUM(CASE type WHEN 'INCOME' THEN amountMinor ELSE -amountMinor END), 0)
        FROM transactions WHERE date < :before
        """,
    )
    fun observeNetBefore(before: LocalDate): Flow<Long>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): Transaction?

    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE month = :month")
    fun observeForMonth(month: YearMonth): Flow<List<Budget>>

    /** Replaces any limit already set for the same category and month. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: Budget)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId AND month = :month")
    suspend fun delete(categoryId: Long, month: YearMonth)
}
