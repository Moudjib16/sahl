package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class TodoBackupTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneId.of("Africa/Algiers"))
    private val databases = mutableListOf<TodoDatabase>()

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TodoDatabase::class.java)
        .addCallback(SeedDefaultList("Personal"))
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    @Test
    fun exportedDataComesBackUnchangedWithItsRemindersScheduled() = runTest {
        val source = database()
        val work = source.taskListDao().insert(TaskList(name = "Work", color = 1, icon = "list", position = 1))
        source.taskDao().insert(Task(listId = work, title = "Report", priority = Priority.HIGH, reminderAt = Instant.parse("2026-12-09T08:00:00Z"), createdAt = clock.instant()))
        source.taskDao().insert(Task(listId = work, title = "Old", isDone = true, completedAt = clock.instant(), createdAt = clock.instant()))
        val exported = TodoBackup(source, FakeReminderScheduler(), clock).export()

        val target = database()
        val reminders = FakeReminderScheduler()
        TodoBackup(target, reminders, clock).prepareImport(exported)()

        assertEquals(source.taskListDao().getAll(), target.taskListDao().getAll())
        assertEquals(source.taskDao().getAll(), target.taskDao().getAll())
        val report = target.taskDao().getAll().single { it.title == "Report" }
        assertEquals(mapOf(report.id to report.reminderAt), reminders.scheduled)
    }

    @Test
    fun aTaskWhoseListIsMissingIsRejectedBeforeAnythingChanges() = runTest {
        val source = database()
        val list = source.taskListDao().getAll().single()
        source.taskDao().insert(Task(listId = list.id, title = "Orphan", createdAt = clock.instant()))
        val exported = TodoBackup(source, FakeReminderScheduler(), clock).export().jsonObject
        val broken = JsonObject(exported + ("lists" to JsonArray(exported.getValue("lists").jsonArray.map { JsonObject(it.jsonObject + ("id" to JsonPrimitive(99))) })))

        val target = database()
        val before = target.taskListDao().getAll()
        assertThrows(IllegalArgumentException::class.java) { TodoBackup(target, FakeReminderScheduler(), clock).prepareImport(broken) }
        assertEquals(before, target.taskListDao().getAll())
    }
}
