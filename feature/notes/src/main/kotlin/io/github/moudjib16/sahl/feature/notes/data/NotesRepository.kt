package io.github.moudjib16.sahl.feature.notes.data

import io.github.moudjib16.sahl.core.common.escapeLikeQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotesRepository @Inject constructor(
    private val dao: NoteDao,
    private val clock: Clock,
) {
    fun observe(query: String): Flow<List<Note>> = dao.observe(query.trim())

    fun search(query: String): Flow<List<Note>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return dao.search(escapeLikeQuery(trimmed))
    }

    fun observeLatest(limit: Int): Flow<List<Note>> = dao.observeLatest(limit)

    suspend fun get(id: Long): Note? = dao.get(id)

    /**
     * Saves the editor's text and returns the note's id. A new note ([id] 0) is created only once
     * something has been typed; an unchanged note is left alone, so its "last edited" stays put.
     * A note deleted while its editor was open (for example from another screen) is created again.
     */
    suspend fun save(id: Long, title: String, body: String): Long {
        val stored = if (id == 0L) null else dao.get(id)
        if (stored == null) {
            if (title.isBlank() && body.isBlank()) return 0
            val now = clock.instant()
            return dao.insert(Note(title = title, body = body, createdAt = now, updatedAt = now))
        }
        if (stored.title != title || stored.body != body) dao.updateContent(id, title, body, clock.instant())
        return id
    }

    suspend fun setPinned(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun delete(note: Note) = dao.delete(note)

    suspend fun delete(id: Long) = dao.deleteById(id)

    /** Puts a deleted note back with its original id and times, for undo. */
    suspend fun restore(note: Note) {
        dao.insert(note)
    }
}
