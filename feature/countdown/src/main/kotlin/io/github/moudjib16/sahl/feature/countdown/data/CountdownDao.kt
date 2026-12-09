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
    // SQLite sorts NULL first, so a countdown for a whole day comes before the timed ones that day.
    @Query("SELECT * FROM countdowns ORDER BY date, time, id")
    fun observeAll(): Flow<List<Countdown>>

    /** Countdowns that are not archived, from [today] on, soonest first; some of today's may have passed already. */
    @Query("SELECT * FROM countdowns WHERE archived = 0 AND date >= :today ORDER BY date, time, id")
    fun observeFrom(today: LocalDate): Flow<List<Countdown>>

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
