package io.github.moudjib16.sahl.feature.counter.data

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
class CounterBackupTest {
    private val databases = mutableListOf<CounterDatabase>()

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CounterDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    private val now = Instant.parse("2026-12-09T08:00:00Z")

    @Test
    fun exportedDataReplacesWhatWasThere() = runTest {
        val source = database()
        source.counterDao().insert(Counter(name = "Dhikr", count = 12, target = 33, color = 1, position = 0, updatedAt = now))
        source.counterDao().insert(Counter(name = "Laps", count = 4, step = 2, color = 2, position = 1, updatedAt = now))
        val exported = CounterBackup(source).export()

        val target = database()
        target.counterDao().insert(Counter(name = "Old", color = 3, position = 0, updatedAt = now))
        CounterBackup(target).prepareImport(exported)()

        assertEquals(source.counterDao().getAll(), target.counterDao().getAll())
    }

    @Test
    fun aNegativeCountIsRejectedBeforeAnythingChanges() = runTest {
        val source = database()
        source.counterDao().insert(Counter(name = "Dhikr", color = 1, position = 0, updatedAt = now))
        val exported = CounterBackup(source).export().jsonObject
        val counters = exported.getValue("counters").jsonArray.map { JsonObject(it.jsonObject + ("count" to JsonPrimitive(-1))) }
        val broken = JsonObject(exported + ("counters" to JsonArray(counters)))

        val target = database()
        target.counterDao().insert(Counter(name = "Kept", color = 3, position = 0, updatedAt = now))
        assertThrows(IllegalArgumentException::class.java) { CounterBackup(target).prepareImport(broken) }
        assertEquals(listOf("Kept"), target.counterDao().getAll().map { it.name })
    }
}
