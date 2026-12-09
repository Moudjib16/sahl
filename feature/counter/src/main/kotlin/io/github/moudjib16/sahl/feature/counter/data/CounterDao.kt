package io.github.moudjib16.sahl.feature.counter.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.Collections

// An abstract class rather than an interface so the multi-step changes below can be @Transaction methods.
@Dao
abstract class CounterDao {
    @Query("SELECT * FROM counters ORDER BY position")
    abstract fun observeAll(): Flow<List<Counter>>

    @Query("SELECT * FROM counters WHERE id = :id")
    abstract fun observe(id: Long): Flow<Counter?>

    /** The counter used last, as a list of zero or one, so "no counters" differs from "not loaded yet". */
    @Query("SELECT * FROM counters ORDER BY updatedAt DESC LIMIT 1")
    abstract fun observeLatest(): Flow<List<Counter>>

    @Query("SELECT * FROM counters WHERE id = :id")
    abstract suspend fun get(id: Long): Counter?

    @Query("SELECT * FROM counters")
    abstract suspend fun getAll(): List<Counter>

    @Insert
    abstract suspend fun insert(counter: Counter): Long

    @Insert
    abstract suspend fun insertAll(counters: List<Counter>)

    @Update
    abstract suspend fun update(counter: Counter)

    @Delete
    abstract suspend fun delete(counter: Counter)

    @Query("DELETE FROM counters")
    abstract suspend fun deleteAll()

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM counters")
    abstract suspend fun nextPosition(): Int

    @Query("UPDATE counters SET count = count + step, updatedAt = :now WHERE id = :id")
    abstract suspend fun addStep(id: Long, now: Instant)

    /** Adds one step and returns the counter as saved, so each tap sees the count it produced. */
    @Transaction
    open suspend fun increment(id: Long, now: Instant): Counter? {
        addStep(id, now)
        return get(id)
    }

    @Query("UPDATE counters SET count = MAX(count - step, 0), updatedAt = :now WHERE id = :id")
    abstract suspend fun decrement(id: Long, now: Instant)

    @Query("UPDATE counters SET count = 0, updatedAt = :now WHERE id = :id")
    abstract suspend fun reset(id: Long, now: Instant)

    @Query("SELECT id FROM counters ORDER BY position")
    abstract suspend fun orderedIds(): List<Long>

    @Query("UPDATE counters SET position = :position WHERE id = :id")
    abstract suspend fun setPosition(id: Long, position: Int)

    /** Swaps the counter with its neighbour [offset] places away (-1 up, +1 down); nothing happens at either end. */
    @Transaction
    open suspend fun move(id: Long, offset: Int) {
        val ids = orderedIds().toMutableList()
        val from = ids.indexOf(id)
        val to = from + offset
        if (from < 0 || to !in ids.indices) return
        Collections.swap(ids, from, to)
        // Renumbering every row also closes the gaps that deleted counters leave.
        ids.forEachIndexed { position, counterId -> setPosition(counterId, position) }
    }
}
