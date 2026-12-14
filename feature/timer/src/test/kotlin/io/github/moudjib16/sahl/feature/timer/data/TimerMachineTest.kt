package io.github.moudjib16.sahl.feature.timer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class TimerMachineTest {
    private val settings = TimerSettings()
    private val t0 = Instant.parse("2026-12-09T08:00:00Z")

    private fun focus(label: String? = null, focusCount: Int = 0) = TimerMachine.start(PhaseKind.FOCUS, label, settings, focusCount, t0)

    @Test
    fun aNewPhaseEndsAtItsPlannedLengthAndReadsFullAtTheStart() {
        val timer = focus(label = "  Chemistry ")

        assertEquals(t0.plusSeconds(1500), timer.endAt)
        assertEquals("Chemistry", timer.label)
        assertEquals(1500, TimerMachine.remainingSeconds(timer, t0))
        // Half a second in, the display still shows 25:00 rather than 24:59.
        assertEquals(1500, TimerMachine.remainingSeconds(timer, t0.plusMillis(500)))
        assertEquals(1499, TimerMachine.remainingSeconds(timer, t0.plusMillis(1500)))
        assertEquals(0, TimerMachine.remainingSeconds(timer, t0.plusSeconds(1500)))
        assertEquals(0, TimerMachine.remainingSeconds(timer, t0.plusSeconds(9999)))
    }

    @Test
    fun pausedTimeIsNotCountedWhateverTheClockDoes() {
        val running = focus()
        val paused = TimerMachine.pause(running, t0.plusSeconds(600))!!

        assertEquals(900, paused.pausedRemainingSeconds)
        assertEquals(900, TimerMachine.remainingSeconds(paused, t0.plusSeconds(600)))
        assertEquals(900, TimerMachine.remainingSeconds(paused, t0.plusSeconds(3 * 3600)))

        val resumeAt = t0.plusSeconds(3 * 3600)
        val resumed = TimerMachine.resume(paused, resumeAt)!!
        assertEquals(resumeAt.plusSeconds(900), resumed.endAt)
        assertEquals(600, TimerMachine.remainingSeconds(resumed, resumeAt.plusSeconds(300)))
    }

    @Test
    fun pauseAndResumeOnlyApplyInTheRightStatus() {
        val running = focus()
        val paused = TimerMachine.pause(running, t0)!!

        assertNull(TimerMachine.resume(running, t0))
        assertNull(TimerMachine.pause(paused, t0))
        val done = TimerMachine.skip(running, t0)!!.timer!!
        assertNull(TimerMachine.pause(done, t0))
        assertNull(TimerMachine.resume(done, t0))
    }

    @Test
    fun aFocusPhaseThatRunsOutIsRecordedInFullAndCountsTowardTheCycle() {
        val running = focus(label = "Maths")

        assertNull(TimerMachine.finishIfElapsed(running, t0.plusSeconds(1499)))

        // Even an alarm that fires minutes late records the planned time, not the wall time.
        val transition = TimerMachine.finishIfElapsed(running, t0.plusSeconds(1800))!!
        assertEquals(TimerStatus.DONE, transition.timer!!.status)
        assertEquals(1, transition.timer!!.focusCount)
        assertEquals(StudySession(label = "Maths", startedAt = t0, plannedSeconds = 1500, actualSeconds = 1500, completed = true), transition.session)
    }

    @Test
    fun aBreakIsNotRecordedAndDoesNotCount() {
        val shortBreak = TimerMachine.start(PhaseKind.SHORT_BREAK, null, settings, focusCount = 2, now = t0)

        val transition = TimerMachine.finishIfElapsed(shortBreak, t0.plusSeconds(300))!!

        assertNull(transition.session)
        assertEquals(2, transition.timer!!.focusCount)
        assertNull(TimerMachine.finishIfElapsed(transition.timer!!, t0.plusSeconds(400)))
    }

    @Test
    fun skippingEndsThePhaseEarlyAndRecordsWhatWasSpent() {
        val skipped = TimerMachine.skip(focus(), t0.plusSeconds(600))!!

        assertEquals(TimerStatus.DONE, skipped.timer!!.status)
        assertEquals(600, skipped.session!!.actualSeconds)
        assertEquals(false, skipped.session!!.completed)
        assertEquals(1, skipped.timer!!.focusCount)
        assertNull(TimerMachine.skip(skipped.timer!!, t0.plusSeconds(700)))
    }

    @Test
    fun skippingWhilePausedCountsUpToThePause() {
        val paused = TimerMachine.pause(focus(), t0.plusSeconds(600))!!

        assertEquals(600, TimerMachine.skip(paused, t0.plusSeconds(5000))!!.session!!.actualSeconds)
    }

    @Test
    fun stoppingEndsTheCycleButKeepsWhatWasSpent() {
        val transition = TimerMachine.stop(focus(focusCount = 3), t0.plusSeconds(420))

        assertNull(transition.timer)
        assertEquals(420, transition.session!!.actualSeconds)
        assertEquals(false, transition.session!!.completed)
    }

    @Test
    fun nothingIsRecordedForABreakAnImmediateStopOrAFinishedPhase() {
        val shortBreak = TimerMachine.start(PhaseKind.SHORT_BREAK, null, settings, 1, t0)
        assertNull(TimerMachine.stop(shortBreak, t0.plusSeconds(100)).session)
        assertNull(TimerMachine.stop(focus(), t0.plusMillis(300)).session)
        assertNull(TimerMachine.skip(focus(), t0.plusSeconds(59))!!.session)
        assertEquals(60, TimerMachine.skip(focus(), t0.plusSeconds(60))!!.session!!.actualSeconds)
        val done = TimerMachine.finishIfElapsed(focus(), t0.plusSeconds(1500))!!.timer!!
        assertNull(TimerMachine.stop(done, t0.plusSeconds(1600)).session)
        assertNull(TimerMachine.stop(done, t0.plusSeconds(1600)).timer)
    }

    @Test
    fun everyNthFocusPhaseIsFollowedByTheLongBreak() {
        fun next(count: Int, kind: PhaseKind = PhaseKind.FOCUS, every: Int = 4) = TimerMachine.nextKind(
            ActiveTimer(kind = kind, status = TimerStatus.DONE, startedAt = t0, plannedSeconds = 60, focusCount = count),
            settings.copy(longBreakEvery = every),
        )

        assertEquals(listOf(PhaseKind.SHORT_BREAK, PhaseKind.SHORT_BREAK, PhaseKind.SHORT_BREAK, PhaseKind.LONG_BREAK, PhaseKind.SHORT_BREAK), (1..5).map { next(it) })
        assertEquals(PhaseKind.LONG_BREAK, next(2, every = 2))
        assertEquals(PhaseKind.FOCUS, next(4, kind = PhaseKind.LONG_BREAK))
        assertEquals(PhaseKind.FOCUS, next(1, kind = PhaseKind.SHORT_BREAK))
    }

    @Test
    fun settingsMustStayInRange() {
        assertEquals(true, TimerSettings().isValid)
        assertEquals(false, TimerSettings(focusMinutes = 0).isValid)
        assertEquals(false, TimerSettings(focusMinutes = 181).isValid)
        assertEquals(false, TimerSettings(longBreakEvery = 1).isValid)
        assertNotNull(TimerSettings(focusMinutes = 1, shortBreakMinutes = 1, longBreakMinutes = 1, longBreakEvery = 2).takeIf { it.isValid })
    }
}
