package io.github.moudjib16.sahl.feature.countdown.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class CountdownBackupTest {
    private val databases = mutableListOf<CountdownDatabase>()

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CountdownDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    private val now = Instant.parse("2026-12-09T08:00:00Z")

    @Test
    fun exportedDataReplacesWhatWasThere() = runTest {
        val source = database()
        source.countdownDao().insert(
            Countdown(title = "Exam", date = LocalDate.of(2027, 1, 18), time = LocalTime.of(9, 30), inHours = true, color = 1, createdAt = now),
        )
        source.countdownDao().insert(Countdown(title = "Trip", date = LocalDate.of(2026, 11, 2), color = 2, archived = true, createdAt = now))
        val exported = CountdownBackup(source).export()

        val target = database()
        target.countdownDao().insert(Countdown(title = "Old", date = LocalDate.of(2026, 1, 1), color = 3, createdAt = now))
        CountdownBackup(target).prepareImport(exported)()

        assertEquals(source.countdownDao().getAll(), target.countdownDao().getAll())
    }
}
