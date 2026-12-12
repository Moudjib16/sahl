package io.github.moudjib16.sahl.feature.notes.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.notes.NoteEditRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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

@RunWith(RobolectricTestRunner::class)
class NotesSearchSourceTest {
    private lateinit var database: NotesDatabase
    private lateinit var repository: NotesRepository
    private lateinit var source: NotesSearchSource

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NotesRepository(database.noteDao(), Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC))
        source = NotesSearchSource(repository, untitledLabel = { "Untitled" })
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun matchesTitleAndBodyAndFallsBackToFirstBodyLineWhenUntitled() = runTest {
        val titledId = repository.save(0, "Books", "First line\nRead Dune next")
        val untitledId = repository.save(0, "", "Dune ideas\nMore details")
        repository.save(0, "Groceries", "Bread")

        val results = source.search("dune").first()
        assertEquals(2, results.size)
        assertEquals(
            setOf(
                Triple("Books", "Read Dune next", NoteEditRoute(titledId)),
                Triple("Dune ideas", "More details", NoteEditRoute(untitledId)),
            ),
            results.map { Triple(it.title, it.detail, it.route) }.toSet(),
        )
        assertTrue(source.search("missing").first().isEmpty())
    }
}
