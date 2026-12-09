package io.github.moudjib16.sahl.feature.notes.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class NotesRepositoryTest {
    private lateinit var database: NotesDatabase
    private var now = Instant.parse("2026-12-09T08:00:00Z")
    private val clock = object : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: ZoneId) = throw UnsupportedOperationException()
        override fun instant(): Instant = now
    }
    private lateinit var repository: NotesRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NotesRepository(database.noteDao(), clock)
    }

    @After
    fun tearDown() = database.close()

    private fun later(minutes: Long) {
        now = now.plusSeconds(minutes * 60)
    }

    private suspend fun titles(query: String = "") = repository.observe(query).first().map { it.title }

    @Test
    fun pinnedNotesComeFirstThenTheLatestEdit() = runTest {
        val shopping = repository.save(0, "Shopping", "Bread")
        later(1)
        repository.save(0, "Ideas", "")
        later(1)
        val recipe = repository.save(0, "Recipe", "Couscous")
        repository.setPinned(recipe, true)
        later(1)
        repository.save(shopping, "Shopping", "Bread, milk")

        assertEquals(listOf("Recipe", "Shopping", "Ideas"), titles())
    }

    @Test
    fun searchMatchesTitleOrBody() = runTest {
        repository.save(0, "Shopping", "Bread and milk")
        repository.save(0, "Milk tea", "")
        repository.save(0, "Ideas", "A garden")

        assertEquals(setOf("Shopping", "Milk tea"), titles("milk").toSet())
    }

    @Test
    fun blankTextCreatesNothingAndUnchangedTextKeepsTheEditTime() = runTest {
        assertEquals(0L, repository.save(0, " ", "\n"))
        val id = repository.save(0, "Plan", "")
        later(5)

        repository.save(id, "Plan", "")
        repository.setPinned(id, true)

        assertEquals(Instant.parse("2026-12-09T08:00:00Z"), repository.get(id)?.updatedAt)
    }

    @Test
    fun aNoteDeletedWhileOpenIsCreatedAgainOnTheNextSave() = runTest {
        val id = repository.save(0, "Plan", "")
        repository.delete(id)

        val again = repository.save(id, "Plan", "more")

        assertEquals("more", repository.get(again)?.body)
    }

    @Test
    fun shareTextSkipsAnEmptyTitle() {
        assertEquals("Title\n\nBody", shareText(" Title ", "Body\n"))
        assertEquals("Body", shareText("", "Body"))
    }
}
