package io.github.moudjib16.sahl.feature.todo.data

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class TodoMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = ApplicationProvider.getApplicationContext<Context>().getDatabasePath(NAME),
        driver = AndroidSQLiteDriver(),
        databaseClass = TodoDatabase::class,
    )

    @Test
    fun version1TasksSurviveTheUpgrade() = runTest {
        helper.createDatabase(1).use { db ->
            db.execSQL("INSERT INTO task_lists (id, name, color, icon, position) VALUES (1, 'Personal', 0, 'list', 0)")
            db.execSQL(
                "INSERT INTO tasks (id, listId, title, notes, dueAt, priority, isDone, completedAt, reminderAt, createdAt) " +
                    "VALUES (7, 1, 'Pay rent', 'by card', 2000, 3, 0, NULL, 1000, 500)",
            )
        }
        helper.runMigrationsAndValidate(2).close()

        val database = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java, NAME).build()
        try {
            val expected = Task(
                id = 7,
                listId = 1,
                title = "Pay rent",
                notes = "by card",
                dueAt = Instant.ofEpochMilli(2000),
                priority = Priority.HIGH,
                reminderAt = Instant.ofEpochMilli(1000),
                createdAt = Instant.ofEpochMilli(500),
            )
            assertEquals(expected, database.taskDao().getById(7))
            assertEquals(emptyList<Subtask>(), database.subtaskDao().forTask(7))
        } finally {
            database.close()
        }
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
