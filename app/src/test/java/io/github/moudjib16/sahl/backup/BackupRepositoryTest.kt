package io.github.moudjib16.sahl.backup

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupRepositoryTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC)

    /** Exports [value]; importing records what it received, and fails to prepare when told to. */
    private class FakeContributor(override val featureId: String, private val value: String, private val rejects: Boolean = false) : BackupContributor {
        val imported = mutableListOf<String>()

        override suspend fun export(): JsonElement = JsonPrimitive(value)

        override fun prepareImport(data: JsonElement): suspend () -> Unit {
            require(!rejects) { "unreadable" }
            return { imported += data.jsonPrimitive.content }
        }
    }

    private fun repository(vararg contributors: BackupContributor) =
        BackupRepository(ApplicationProvider.getApplicationContext(), contributors.toSet(), clock)

    @Test
    fun aBackupRestoresEveryFeatureWithItsOwnData() = runTest {
        val todo = FakeContributor("todo", "tasks")
        val budget = FakeContributor("budget", "money")
        val repository = repository(todo, budget)

        val restore = repository.prepare(repository.export())
        restore.run()

        assertEquals(clock.instant(), restore.exportedAt)
        assertEquals(listOf("tasks"), todo.imported)
        assertEquals(listOf("money"), budget.imported)
    }

    @Test
    fun oneUnreadableFeatureStopsTheWholeRestoreBeforeAnythingRuns() = runTest {
        val text = repository(FakeContributor("todo", "tasks"), FakeContributor("budget", "money")).export()
        val todo = FakeContributor("todo", "")
        val budget = FakeContributor("budget", "", rejects = true)

        val error = assertThrows(BackupFileException::class.java) { repository(todo, budget).prepare(text) }

        assertEquals(BackupFileException.Reason.NOT_A_BACKUP, error.reason)
        assertTrue(todo.imported.isEmpty())
    }

    @Test
    fun filesFromANewerVersionAreRefused() {
        val error = assertThrows(BackupFileException::class.java) {
            repository(FakeContributor("todo", "")).prepare("""{"version": 2, "exportedAt": "2027-01-01T00:00:00Z", "features": {}}""")
        }
        assertEquals(BackupFileException.Reason.NEWER_VERSION, error.reason)
    }

    @Test
    fun otherFilesAreNotBackups() {
        listOf("", "not json", "[]", """{"version": "one"}""", """{"version": 1, "exportedAt": null, "features": {}}""", """{"version": 1, "exportedAt": "2026-12-08T10:00:00Z", "features": {}}""")
            .forEach { text ->
                val error = assertThrows(text, BackupFileException::class.java) { repository(FakeContributor("todo", "")).prepare(text) }
                assertEquals(text, BackupFileException.Reason.NOT_A_BACKUP, error.reason)
            }
    }
}
