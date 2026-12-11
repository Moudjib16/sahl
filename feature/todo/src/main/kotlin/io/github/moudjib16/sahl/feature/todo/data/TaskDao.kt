package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    /**
     * Every filter is a combination of these bounds; a null argument means "no constraint".
     * Rows without a due date never match a due-date bound.
     */
    @Query(
        """
        SELECT * FROM tasks
        WHERE (:listId IS NULL OR listId = :listId)
          AND (:isDone IS NULL OR isDone = :isDone)
          AND (:dueFrom IS NULL OR dueAt >= :dueFrom)
          AND (:dueBefore IS NULL OR dueAt < :dueBefore)
          AND (:query = '' OR title LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%')
        ORDER BY isDone,
                 CASE WHEN isDone THEN completedAt END DESC,
                 dueAt IS NULL, dueAt, priority DESC, createdAt DESC
        """,
    )
    fun observe(
        listId: Long?,
        isDone: Boolean?,
        dueFrom: Long?,
        dueBefore: Long?,
        query: String,
    ): Flow<List<Task>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
           OR notes LIKE '%' || :escapedQuery || '%' ESCAPE '\'
        ORDER BY isDone,
                 CASE WHEN isDone THEN completedAt END DESC,
                 dueAt IS NULL, dueAt, priority DESC, createdAt DESC
        """,
    )
    fun search(escapedQuery: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): Task?

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<Task>

    @Query("SELECT id FROM tasks")
    suspend fun allIds(): List<Long>

    @Insert
    suspend fun insertAll(tasks: List<Task>)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    @Query("SELECT * FROM tasks WHERE isDone = 0 AND reminderAt > :after")
    suspend fun pendingReminders(after: Long): List<Task>

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Update
    suspend fun updateAll(tasks: List<Task>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Delete
    suspend fun delete(task: Task)
}
