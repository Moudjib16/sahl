package io.github.moudjib16.sahl.feature.notes.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class NotesBackupTest {
    private val databases = mutableListOf<NotesDatabase>()

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), NotesDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    @Test
    fun exportedDataReplacesWhatWasThere() = runTest {
        val created = Instant.parse("2026-12-01T08:00:00Z")
        val source = database()
        source.noteDao().insert(Note(title = "Recipe", body = "Couscous\nwith raisins", pinned = true, createdAt = created, updatedAt = created.plusSeconds(60)))
        source.noteDao().insert(Note(title = "", body = "Call the bank", createdAt = created, updatedAt = created))
        val exported = NotesBackup(source).export()

        val target = database()
        target.noteDao().insert(Note(title = "Old", body = "", createdAt = created, updatedAt = created))
        NotesBackup(target).prepareImport(exported)()

        assertEquals(source.noteDao().getAll(), target.noteDao().getAll())
    }
}
