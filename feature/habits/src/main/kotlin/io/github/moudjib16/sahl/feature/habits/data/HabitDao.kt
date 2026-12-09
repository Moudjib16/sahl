package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.Collections

// An abstract class rather than an interface so toggling and moving can be @Transaction methods.
@Dao
abstract class HabitDao {
    @Query("SELECT * FROM habits ORDER BY position, id")
    abstract fun observeHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE id = :id")
    abstract fun observeHabit(id: Long): Flow<Habit?>

    @Query("SELECT * FROM habit_checks")
    abstract fun observeChecks(): Flow<List<HabitCheck>>

    @Query("SELECT * FROM habit_checks WHERE habitId = :habitId")
    abstract fun observeChecks(habitId: Long): Flow<List<HabitCheck>>

    @Query("SELECT * FROM habits")
    abstract suspend fun getHabits(): List<Habit>

    @Query("SELECT * FROM habit_checks")
    abstract suspend fun getChecks(): List<HabitCheck>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM habits")
    abstract suspend fun nextPosition(): Int

    @Insert
    abstract suspend fun insertHabit(habit: Habit): Long

    @Insert
    abstract suspend fun insertHabits(habits: List<Habit>)

    @Update
    abstract suspend fun updateHabit(habit: Habit)

    @Delete
    abstract suspend fun deleteHabit(habit: Habit)

    @Insert
    abstract suspend fun insertChecks(checks: List<HabitCheck>)

    @Query("SELECT COUNT(*) FROM habit_checks WHERE habitId = :habitId AND date = :date")
    abstract suspend fun countCheck(habitId: Long, date: LocalDate): Int

    @Query("DELETE FROM habit_checks WHERE habitId = :habitId AND date = :date")
    abstract suspend fun deleteCheck(habitId: Long, date: LocalDate)

    /** Marks the habit done on [date], or not done if it already was. */
    @Transaction
    open suspend fun toggle(habitId: Long, date: LocalDate) {
        if (countCheck(habitId, date) > 0) deleteCheck(habitId, date) else insertChecks(listOf(HabitCheck(habitId, date)))
    }

    @Query("SELECT id FROM habits ORDER BY position, id")
    abstract suspend fun orderedIds(): List<Long>

    @Query("UPDATE habits SET position = :position WHERE id = :id")
    abstract suspend fun setPosition(id: Long, position: Int)

    /** Swaps the habit with its neighbour [offset] places away (-1 up, +1 down); nothing happens at either end. */
    @Transaction
    open suspend fun move(id: Long, offset: Int) {
        val ids = orderedIds().toMutableList()
        val from = ids.indexOf(id)
        val to = from + offset
        if (from < 0 || to !in ids.indices) return
        Collections.swap(ids, from, to)
        ids.forEachIndexed { position, habitId -> setPosition(habitId, position) }
    }

    @Query("DELETE FROM habit_checks")
    abstract suspend fun deleteAllChecks()

    @Query("DELETE FROM habits")
    abstract suspend fun deleteAllHabits()
}
