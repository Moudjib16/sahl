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
               accounts.initialBalanceMinor
               + COALESCE((SELECT SUM(CASE type WHEN 'INCOME' THEN amountMinor ELSE -amountMinor END)
                           FROM transactions WHERE accountId = accounts.id), 0)
               + COALESCE((SELECT SUM(amountMinor) FROM transfers WHERE toAccountId = accounts.id), 0)
               - COALESCE((SELECT SUM(amountMinor) FROM transfers WHERE fromAccountId = accounts.id), 0) AS balanceMinor
        FROM accounts
        ORDER BY accounts.archived, accounts.id
        """,
    )
    fun observeWithBalances(): Flow<List<AccountBalance>>

    @Query("SELECT * FROM accounts")
    suspend fun getAll(): List<Account>

    @Insert
    suspend fun insertAll(accounts: List<Account>)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Insert
    suspend fun insert(account: Account): Long

    @Update
    suspend fun update(account: Account)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY archived, type, id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<Category>

    @Insert
    suspend fun insertAll(categories: List<Category>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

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

    @Query("SELECT * FROM transactions")
    suspend fun getAll(): List<Transaction>

    @Insert
    suspend fun insertAll(transactions: List<Transaction>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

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
interface TransferDao {
    /** Transfers dated from [from] up to, not including, [until], touching [accountId] if one is given. */
    @Query(
        """
        SELECT * FROM transfers
        WHERE date >= :from AND date < :until
          AND (:accountId IS NULL OR fromAccountId = :accountId OR toAccountId = :accountId)
        ORDER BY date DESC, createdAt DESC
        """,
    )
    fun observe(from: LocalDate, until: LocalDate, accountId: Long?): Flow<List<Transfer>>

    @Query("SELECT * FROM transfers")
    suspend fun getAll(): List<Transfer>

    @Insert
    suspend fun insertAll(transfers: List<Transfer>)

    @Query("DELETE FROM transfers")
    suspend fun deleteAll()

    @Query("SELECT * FROM transfers WHERE id = :id")
    suspend fun getById(id: Long): Transfer?

    @Insert
    suspend fun insert(transfer: Transfer): Long

    @Update
    suspend fun update(transfer: Transfer)

    @Delete
    suspend fun delete(transfer: Transfer)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring ORDER BY id")
    fun observeAll(): Flow<List<Recurring>>

    @Query("SELECT * FROM recurring")
    suspend fun getAll(): List<Recurring>

    @Insert
    suspend fun insertAll(recurring: List<Recurring>)

    @Query("DELETE FROM recurring")
    suspend fun deleteAll()

    @Insert
    suspend fun insert(recurring: Recurring): Long

    @Update
    suspend fun update(recurring: Recurring)

    @Delete
    suspend fun delete(recurring: Recurring)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE month = :month")
    fun observeForMonth(month: YearMonth): Flow<List<Budget>>

    /** Replaces any limit already set for the same category and month. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: Budget)

    @Query("SELECT * FROM budgets")
    suspend fun getAll(): List<Budget>

    @Insert
    suspend fun insertAll(budgets: List<Budget>)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId AND month = :month")
    suspend fun delete(categoryId: Long, month: YearMonth)

    /** Copies the latest earlier month's limits for active categories into [month], unless it already has limits. */
    @Query(
        """
        INSERT INTO budgets (categoryId, month, limitMinor)
        SELECT b.categoryId, :month, b.limitMinor FROM budgets b
        JOIN categories c ON c.id = b.categoryId AND c.archived = 0
        WHERE b.month = (SELECT MAX(month) FROM budgets WHERE month < :month)
        AND NOT EXISTS (SELECT 1 FROM budgets WHERE month = :month)
        """,
    )
    suspend fun copyLatestInto(month: YearMonth)
}
