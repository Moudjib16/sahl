package io.github.moudjib16.sahl.feature.habits.data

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
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class HabitsBackupTest {
    private val databases = mutableListOf<HabitsDatabase>()
    private val now = Instant.parse("2026-12-09T08:00:00Z")

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HabitsDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    private suspend fun filled(): HabitsDatabase = database().also { db ->
        val dao = db.habitDao()
        val read = dao.insertHabit(Habit(name = "Read", color = 1, weekdays = 21, position = 0, archived = true, createdAt = now))
        dao.insertHabit(Habit(name = "Run", color = 2, position = 1, createdAt = now))
        dao.insertChecks(listOf(HabitCheck(read, LocalDate.of(2026, 12, 7)), HabitCheck(read, LocalDate.of(2026, 12, 9))))
    }

    @Test
    fun exportedDataReplacesWhatWasThere() = runTest {
        val source = filled()
        val exported = HabitsBackup(source).export()

        val target = database()
        target.habitDao().insertHabit(Habit(name = "Old", color = 3, position = 0, createdAt = now))
        HabitsBackup(target).prepareImport(exported)()

        assertEquals(source.habitDao().getHabits(), target.habitDao().getHabits())
        assertEquals(source.habitDao().getChecks().toSet(), target.habitDao().getChecks().toSet())
    }

    @Test
    fun aHabitScheduledOnNoDayIsRejectedBeforeAnythingChanges() = runTest {
        val exported = HabitsBackup(filled()).export().jsonObject
        val habits = exported.getValue("habits").jsonArray.map { JsonObject(it.jsonObject + ("weekdays" to JsonPrimitive(0))) }
        val broken = JsonObject(exported + ("habits" to JsonArray(habits)))

        val target = database()
        assertThrows(IllegalArgumentException::class.java) { HabitsBackup(target).prepareImport(broken) }
        assertEquals(emptyList<Habit>(), target.habitDao().getHabits())
    }
}
