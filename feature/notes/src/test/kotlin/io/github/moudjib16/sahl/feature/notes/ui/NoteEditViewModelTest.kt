package io.github.moudjib16.sahl.feature.notes.ui

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.notes.data.Note
import io.github.moudjib16.sahl.feature.notes.data.NotesDatabase
import io.github.moudjib16.sahl.feature.notes.data.NotesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class NoteEditViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private lateinit var database: NotesDatabase
    private lateinit var repository: NotesRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        // Queries on the test scheduler too, so virtual time only moves when a test says so.
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), NotesDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = NotesRepository(database.noteDao(), Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC))
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.editor(vararg saved: Pair<String, Any?>) =
        NoteEditViewModel(repository, SavedStateHandle(mapOf<String, Any?>("noteId" to 0L) + saved)).also { runCurrent() }

    /** Typing happens outside a snapshot in tests, so the change is announced by hand, as a frame would. */
    private fun TestScope.type(edit: () -> Unit) {
        edit()
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    private suspend fun stored(): List<Note> = database.noteDao().getAll()

    @Test
    fun savesWhenTypingPausesCreatingTheNoteOnceThenUpdatingIt() = runTest {
        val editor = editor()

        type { editor.updateBody("Buy") }
        advanceTimeBy(SaveDelayMillis - 100)
        type { editor.updateBody("Buy bread") }
        advanceTimeBy(SaveDelayMillis - 100)
        runCurrent()
        assertEquals(emptyList<Note>(), stored())

        advanceTimeBy(200)
        runCurrent()
        assertEquals(listOf("Buy bread"), stored().map { it.body })

        type { editor.updateTitle("Shopping") }
        advanceTimeBy(SaveDelayMillis + 1)
        runCurrent()
        assertEquals(listOf("Shopping" to "Buy bread"), stored().map { it.title to it.body })
    }

    @Test
    fun stoppingSavesWithoutWaitingForThePause() = runTest {
        val editor = editor()

        type { editor.updateBody("Half a sen") }
        editor.saveNow()
        runCurrent()

        assertEquals(listOf("Half a sen"), stored().map { it.body })
    }

    @Test
    fun aBlankNoteIsNeverCreated() = runTest {
        val editor = editor()

        type { editor.updateTitle("   ") }
        advanceTimeBy(SaveDelayMillis + 1)
        editor.close()
        runCurrent()

        assertEquals(emptyList<Note>(), stored())
        assertTrue(editor.isFinished)
    }

    @Test
    fun aNoteLeftEmptyIsDeletedOnClose() = runTest {
        val id = repository.save(0, "Plan", "Steps")
        val editor = editor("noteId" to id)

        type { editor.updateTitle(""); editor.updateBody("") }
        editor.close()
        runCurrent()

        assertEquals(emptyList<Note>(), stored())
    }

    @Test
    fun anEditorRecreatedAfterProcessDeathReopensTheSameNote() = runTest {
        val first = editor()
        type { first.updateBody("Half a sen") }
        first.saveNow()
        runCurrent()
        val id = first.noteId

        // The route still says "new note"; the id saved by the first editor wins.
        val restored = editor("savedNoteId" to id)
        type { restored.updateBody("Half a sentence") }
        advanceTimeBy(SaveDelayMillis + 1)
        runCurrent()

        assertEquals(id, restored.noteId)
        assertEquals(listOf("Half a sentence"), stored().map { it.body })
    }
}
