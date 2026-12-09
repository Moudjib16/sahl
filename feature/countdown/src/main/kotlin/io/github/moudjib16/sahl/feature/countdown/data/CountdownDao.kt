package io.github.moudjib16.sahl.feature.countdown.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CountdownDao {
    @Query("SELECT * FROM countdowns ORDER BY date, id")
    fun observeAll(): Flow<List<Countdown>>

    /** The soonest countdown on or after [today], as a list of zero or one, so "none" differs from "not loaded yet". */
    @Query("SELECT * FROM countdowns WHERE archived = 0 AND date >= :today ORDER BY date, id LIMIT 1")
    fun observeNext(today: LocalDate): Flow<List<Countdown>>

    @Query("SELECT * FROM countdowns")
    suspend fun getAll(): List<Countdown>

    @Insert
    suspend fun insert(countdown: Countdown): Long

    @Insert
    suspend fun insertAll(countdowns: List<Countdown>)

    @Update
    suspend fun update(countdown: Countdown)

    @Delete
    suspend fun delete(countdown: Countdown)

    @Query("DELETE FROM countdowns")
    suspend fun deleteAll()
}
