package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY position")
    suspend fun forTask(taskId: Long): List<Subtask>

    @Query("SELECT taskId, SUM(isDone) AS done, COUNT(*) AS total FROM subtasks GROUP BY taskId")
    fun observeProgress(): Flow<List<SubtaskProgress>>

    @Query("SELECT * FROM subtasks")
    suspend fun getAll(): List<Subtask>

    @Insert
    suspend fun insertAll(subtasks: List<Subtask>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: Long)
}
