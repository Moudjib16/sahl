package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionsDao {
    @Query("SELECT * FROM subscriptions ORDER BY nextRenewalDate ASC, name COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<Subscription>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE name LIKE '%' || :escapedQuery || '%' ESCAPE '\'
           OR note LIKE '%' || :escapedQuery || '%' ESCAPE '\'
        ORDER BY
            CASE status WHEN 'ACTIVE' THEN 0 WHEN 'PAUSED' THEN 1 ELSE 2 END,
            nextRenewalDate ASC,
            name COLLATE NOCASE ASC
        """,
    )
    fun search(escapedQuery: String): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions ORDER BY id ASC")
    suspend fun getAll(): List<Subscription>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): Subscription?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subscription: Subscription): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subscriptions: List<Subscription>)

    @Update
    suspend fun update(subscription: Subscription)

    @Delete
    suspend fun delete(subscription: Subscription)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()
}
