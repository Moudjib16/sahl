package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskListDao {
    @Query("SELECT * FROM task_lists ORDER BY position")
    fun observeAll(): Flow<List<TaskList>>

    @Query("SELECT * FROM task_lists")
    suspend fun getAll(): List<TaskList>

    @Insert
    suspend fun insertAll(lists: List<TaskList>)

    @Query("DELETE FROM task_lists")
    suspend fun deleteAll()

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM task_lists")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insert(list: TaskList): Long

    @Update
    suspend fun update(list: TaskList)

    @Query("UPDATE task_lists SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Delete
    suspend fun delete(list: TaskList)
}
