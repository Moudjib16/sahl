package io.github.moudjib16.sahl.feature.timer.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class TimerRepositoryTest {
    private lateinit var database: TimerDatabase
    private lateinit var repository: TimerRepository
    private val t0 = Instant.parse("2026-12-09T08:00:00Z")
    private val clock = TestClock(t0)
    private val scheduler = FakeScheduler()
    private val notifier = FakeNotifier()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TimerRepository(database.timerDao(), clock, scheduler, notifier)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun timer() = repository.timer.first()

    private suspend fun sessions() = database.timerDao().getSessions()

    private fun advance(seconds: Long) {
        clock.now = clock.now.plusSeconds(seconds)
    }

    @Test
    fun startingSetsTheAlarmForTheEndAndShowsTheCountdown() = runTest {
        repository.start("Chemistry")

        assertEquals(TimerStatus.RUNNING, timer()!!.status)
        assertEquals(t0.plusSeconds(1500), scheduler.scheduledAt)
        assertEquals("running", notifier.shown)
        assertEquals("Chemistry", timer()!!.label)
    }

    @Test
    fun startingWhileSomethingIsRunningChangesNothing() = runTest {
        repository.start("A")
        advance(60)
        repository.start("B")

        assertEquals("A", timer()!!.label)
        assertEquals(t0.plusSeconds(1500), scheduler.scheduledAt)
    }

    @Test
    fun pausingCancelsTheAlarmAndResumingSetsItFromWhatWasLeft() = runTest {
        repository.start(null)
        advance(600)
        repository.pause()

        assertNull(scheduler.scheduledAt)
        assertEquals("paused", notifier.shown)
        assertEquals(900, timer()!!.pausedRemainingSeconds)

        advance(7200)
        repository.resume()

        assertEquals(clock.now.plusSeconds(900), scheduler.scheduledAt)
        assertEquals("running", notifier.shown)
    }

    @Test
    fun theEndOfAPhaseRingsOnceAndRecordsOneSessionWhoeverNoticesFirst() = runTest {
        repository.start("Maths")
        advance(1499)
        assertFalse(repository.finishIfElapsed())
        assertEquals(0, notifier.rings)

        advance(1)
        // The alarm and the open app both notice the end.
        assertTrue(repository.finishIfElapsed())
        assertFalse(repository.finishIfElapsed())

        assertEquals(1, notifier.rings)
        assertEquals("rang focus->short_break 5", notifier.shown)
        assertNull(scheduler.scheduledAt)
        assertEquals(TimerStatus.DONE, timer()!!.status)
        assertEquals(listOf(1500), sessions().map { it.actualSeconds })
        assertEquals(listOf("Maths"), sessions().map { it.label })
    }

    @Test
    fun anAlarmThatFiresLateStillRecordsThePlannedTime() = runTest {
        repository.start(null)
        advance(5000)

        assertTrue(repository.finishIfElapsed())

        assertEquals(listOf(1500), sessions().map { it.actualSeconds })
    }

    @Test
    fun theCycleGoesFocusBreakFocusAndTheFourthBreakIsLong() = runTest {
        val kinds = mutableListOf<PhaseKind>()
        repeat(4) {
            repository.start("Maths")
            kinds += timer()!!.kind
            advance(1500)
            repository.finishIfElapsed()
            repository.start(null)
            kinds += timer()!!.kind
            advance(if (timer()!!.kind == PhaseKind.LONG_BREAK) 900 else 300)
            repository.finishIfElapsed()
        }

        assertEquals(
            listOf(
                PhaseKind.FOCUS, PhaseKind.SHORT_BREAK, PhaseKind.FOCUS, PhaseKind.SHORT_BREAK,
                PhaseKind.FOCUS, PhaseKind.SHORT_BREAK, PhaseKind.FOCUS, PhaseKind.LONG_BREAK,
            ),
            kinds,
        )
        // Only the four focus phases are recorded, and the label carries over the breaks.
        assertEquals(4, sessions().size)
        assertEquals(setOf("Maths"), sessions().map { it.label }.toSet())
    }

    @Test
    fun skippingEndsQuietlyAndKeepsTheTimeSpent() = runTest {
        repository.start(null)
        advance(600)
        repository.skip()

        assertEquals(TimerStatus.DONE, timer()!!.status)
        assertEquals(0, notifier.rings)
        assertNull(notifier.shown)
        assertNull(scheduler.scheduledAt)
        assertEquals(listOf(600), sessions().map { it.actualSeconds })
        assertEquals(listOf(false), sessions().map { it.completed })
    }

    @Test
    fun stoppingClearsEverythingAndKeepsTheTimeSpent() = runTest {
        repository.start(null)
        advance(420)
        repository.stop()

        assertNull(timer())
        assertNull(notifier.shown)
        assertNull(scheduler.scheduledAt)
        assertEquals(listOf(420), sessions().map { it.actualSeconds })
    }

    @Test
    fun afterARebootARunningTimerGetsItsAlarmBack() = runTest {
        repository.start(null)
        advance(600)
        // The reboot dropped the alarm and the notification.
        scheduler.cancel()
        notifier.clear()

        repository.restore()

        assertEquals(t0.plusSeconds(1500), scheduler.scheduledAt)
        assertEquals("running", notifier.shown)
        assertEquals(0, notifier.rings)
    }

    @Test
    fun aPhaseThatEndedWhileThePhoneWasOffRingsWhenItComesBack() = runTest {
        repository.start(null)
        scheduler.cancel()
        advance(4000)

        repository.restore()

        assertEquals(1, notifier.rings)
        assertEquals(TimerStatus.DONE, timer()!!.status)
        assertEquals(1, sessions().size)
    }

    @Test
    fun aPausedTimerIsShownAgainAfterAReboot() = runTest {
        repository.start(null)
        advance(100)
        repository.pause()
        notifier.clear()

        repository.restore()

        assertEquals("paused", notifier.shown)
        assertNull(scheduler.scheduledAt)
    }

    @Test
    fun settingsAreSavedAndUsedForTheNextPhase() = runTest {
        repository.saveSettings(TimerSettings(focusMinutes = 50, shortBreakMinutes = 10))
        repository.saveSettings(TimerSettings(focusMinutes = 0))

        assertEquals(50, repository.settings.first().focusMinutes)
        repository.start(null)
        assertEquals(t0.plusSeconds(3000), scheduler.scheduledAt)
    }

    @Test
    fun actionsWithNoTimerDoNothing() = runTest {
        repository.pause()
        repository.resume()
        repository.skip()
        repository.stop()

        assertNull(timer())
        assertEquals(0, scheduler.scheduleCalls)
        assertEquals(emptyList<StudySession>(), sessions())
    }

    @Test
    fun deletingAndRestoringASessionRoundTrips() = runTest {
        repository.start("Algorithms")
        advance(600)
        repository.stop()
        val saved = sessions().single()

        repository.deleteSession(saved.id)
        assertEquals(emptyList<StudySession>(), sessions())

        repository.restoreSession(saved)
        assertEquals(listOf(saved), sessions())
    }
}
