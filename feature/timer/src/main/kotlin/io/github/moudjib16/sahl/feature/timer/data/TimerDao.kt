package io.github.moudjib16.sahl.feature.timer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.Instant

// An abstract class rather than an interface so a change of state and its session can be one @Transaction.
@Dao
abstract class TimerDao {
    @Query("SELECT * FROM active_timer WHERE id = 1")
    abstract fun observeTimer(): Flow<ActiveTimer?>

    @Query("SELECT * FROM active_timer WHERE id = 1")
    abstract suspend fun getTimer(): ActiveTimer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putTimer(timer: ActiveTimer)

    @Query("DELETE FROM active_timer")
    abstract suspend fun clearTimer()

    @Query("SELECT * FROM timer_settings WHERE id = 1")
    abstract fun observeSettings(): Flow<TimerSettings?>

    @Query("SELECT * FROM timer_settings WHERE id = 1")
    abstract suspend fun getSettings(): TimerSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putSettings(settings: TimerSettings)

    @Query("SELECT * FROM study_sessions WHERE startedAt >= :from ORDER BY startedAt DESC")
    abstract fun observeSessionsSince(from: Instant): Flow<List<StudySession>>

    @Query("SELECT * FROM study_sessions")
    abstract suspend fun getSessions(): List<StudySession>

    @Insert
    abstract suspend fun insertSession(session: StudySession): Long

    @Insert
    abstract suspend fun insertSessions(sessions: List<StudySession>)

    @Query("DELETE FROM study_sessions WHERE id = :id")
    abstract suspend fun deleteSession(id: Long)

    @Query("DELETE FROM study_sessions")
    abstract suspend fun deleteAllSessions()

    @Query("DELETE FROM timer_settings")
    abstract suspend fun deleteSettings()

    /**
     * Reads the timer, lets [transition] decide what happens, and stores the result and any session
     * in one go. Returns null, changing nothing, when [transition] does not apply; two callers that
     * race (the alarm and the open app) can therefore not both end the same phase.
     */
    @Transaction
    open suspend fun change(transition: (ActiveTimer?) -> Transition?): Transition? {
        val result = transition(getTimer()) ?: return null
        if (result.timer == null) clearTimer() else putTimer(result.timer)
        result.session?.let { insertSession(it) }
        return result
    }
}
