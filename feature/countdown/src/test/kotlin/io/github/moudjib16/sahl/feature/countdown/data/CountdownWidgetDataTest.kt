package io.github.moudjib16.sahl.feature.countdown.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class CountdownWidgetDataTest {
    private lateinit var database: CountdownDatabase
    private lateinit var repository: CountdownRepository
    private lateinit var source: CountdownWidgetData
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CountdownDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CountdownRepository(database.countdownDao(), clock)
        source = CountdownWidgetData(repository, context)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun insert(title: String, date: String) =
        database.countdownDao().insert(
            Countdown(title = title, date = LocalDate.parse(date), color = 0, createdAt = clock.instant()),
        )

    @Test
    fun nextIsNullWhenThereAreNoneOrOnlyPastOnes() = runTest {
        assertNull(source.next.first())

        insert("Past exam", "2026-12-01")

        assertNull(source.next.first())
    }

    @Test
    fun showsTheSoonestUpcomingCountdownLabeledInDays() = runTest {
        insert("Trip", "2026-12-12")
        insert("Exam", "2026-12-10")

        val countdown = source.next.first()!!

        assertEquals("Exam", countdown.title)
        assertEquals("Tomorrow", countdown.timeLeft)
        assertEquals("Dec 10, 2026", countdown.date)
    }

    @Test
    fun aCountdownDaysAwayUsesTheDaysPlural() = runTest {
        insert("Trip", "2026-12-11")

        assertEquals("2 days", source.next.first()!!.timeLeft)
    }

    @Test
    fun anHourlyCountdownShowsTheDayAndItsTimeInsteadOfHoursThatWouldGoStale() = runTest {
        database.countdownDao().insert(
            Countdown(
                title = "Train",
                date = LocalDate.parse("2026-12-09"),
                time = LocalTime.of(18, 0),
                inHours = true,
                color = 0,
                createdAt = clock.instant(),
            ),
        )

        val countdown = source.next.first()!!

        assertEquals("Today", countdown.timeLeft)
        assertTrue(countdown.date, countdown.date.startsWith("Dec 9, 2026") && "6:00" in countdown.date)
        assertEquals(Instant.parse("2026-12-09T18:00:00Z"), countdown.endsAt)
    }
}
