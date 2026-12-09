package io.github.moudjib16.sahl.feature.timer.data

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

@RunWith(RobolectricTestRunner::class)
class TimerBackupTest {
    private val databases = mutableListOf<TimerDatabase>()
    private val now = Instant.parse("2026-12-09T08:00:00Z")

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TimerDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    private suspend fun TimerDatabase.withSampleData(): TimerDatabase {
        timerDao().putSettings(TimerSettings(focusMinutes = 50, shortBreakMinutes = 10, longBreakMinutes = 20, longBreakEvery = 3))
        timerDao().insertSession(StudySession(label = "Maths", startedAt = now, plannedSeconds = 3000, actualSeconds = 3000, completed = true))
        timerDao().insertSession(StudySession(label = null, startedAt = now.plusSeconds(4000), plannedSeconds = 3000, actualSeconds = 900, completed = false))
        return this
    }

    @Test
    fun exportedDataReplacesWhatWasThereAndLeavesARunningTimerAlone() = runTest {
        val source = database().withSampleData()
        val exported = TimerBackup(source).export()

        val target = database()
        target.timerDao().insertSession(StudySession(label = "Old", startedAt = now, plannedSeconds = 60, actualSeconds = 60, completed = true))
        target.timerDao().putTimer(ActiveTimer(kind = PhaseKind.FOCUS, status = TimerStatus.PAUSED, startedAt = now, plannedSeconds = 60, pausedRemainingSeconds = 30))
        TimerBackup(target).prepareImport(exported)()

        assertEquals(source.timerDao().getSessions(), target.timerDao().getSessions())
        assertEquals(source.timerDao().getSettings(), target.timerDao().getSettings())
        assertEquals(TimerStatus.PAUSED, target.timerDao().getTimer()!!.status)
    }

    private fun JsonObject.replacing(key: String, transform: (JsonObject) -> JsonObject) =
        JsonObject(this + (key to JsonArray(getValue(key).jsonArray.map { transform(it.jsonObject) })))

    @Test
    fun aSessionLongerThanItsPlanIsRejectedBeforeAnythingChanges() = runTest {
        val exported = TimerBackup(database().withSampleData()).export().jsonObject
        val broken = exported.replacing("sessions") { JsonObject(it + ("actualSeconds" to JsonPrimitive(99_999))) }

        val target = database().withSampleData()
        val before = target.timerDao().getSessions()
        assertThrows(IllegalArgumentException::class.java) { TimerBackup(target).prepareImport(broken) }
        assertEquals(before, target.timerDao().getSessions())
    }

    @Test
    fun lengthsOutOfRangeAreRejected() = runTest {
        val exported = TimerBackup(database().withSampleData()).export().jsonObject
        val broken = JsonObject(exported + ("settings" to JsonObject(exported.getValue("settings").jsonObject + ("focusMinutes" to JsonPrimitive(0)))))

        assertThrows(IllegalArgumentException::class.java) { TimerBackup(database()).prepareImport(broken) }
    }
}
