package io.github.moudjib16.sahl.feature.notes.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface NoteDao {
    /** Pinned notes first, then the most recently edited; [query] matches the title or the body. */
    @Query(
        """
        SELECT * FROM notes
        WHERE :query = '' OR title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%'
        ORDER BY pinned DESC, updatedAt DESC, id DESC
        """,
    )
    fun observe(query: String): Flow<List<Note>>

    @Query(
        """
        SELECT * FROM notes
        WHERE title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
           OR body LIKE '%' || :escapedQuery || '%' ESCAPE '\'
        ORDER BY pinned DESC, updatedAt DESC, id DESC
        """,
    )
    fun search(escapedQuery: String): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC, id DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): Note?

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<Note>

    @Insert
    suspend fun insert(note: Note): Long

    @Insert
    suspend fun insertAll(notes: List<Note>)

    @Query("UPDATE notes SET title = :title, body = :body, updatedAt = :now WHERE id = :id")
    suspend fun updateContent(id: Long, title: String, body: String, now: Instant)

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Delete
    suspend fun delete(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notes")
    suspend fun deleteAll()
}
