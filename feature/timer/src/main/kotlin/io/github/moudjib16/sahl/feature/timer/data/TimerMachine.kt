package io.github.moudjib16.sahl.feature.timer.data

import java.time.Duration
import java.time.Instant

/** What a change did: the timer afterwards (null when idle) and the session to record, if any. */
data class Transition(val timer: ActiveTimer?, val session: StudySession? = null)

/**
 * The timer's rules as plain functions of the stored state and the current moment, so they can be
 * tested without a clock or an alarm. Anything that does not apply to the current status returns null.
 */
object TimerMachine {
    fun start(kind: PhaseKind, label: String?, settings: TimerSettings, focusCount: Int, now: Instant): ActiveTimer {
        val planned = settings.minutesFor(kind) * 60
        return ActiveTimer(
            kind = kind,
            label = label?.trim()?.ifEmpty { null },
            status = TimerStatus.RUNNING,
            startedAt = now,
            plannedSeconds = planned,
            endAt = now.plusSeconds(planned.toLong()),
            focusCount = focusCount,
        )
    }

    /** Whole seconds left, rounded up so a phase reads 25:00 at the start and 0 only once it has ended. */
    fun remainingSeconds(timer: ActiveTimer, now: Instant): Int = when (timer.status) {
        TimerStatus.RUNNING -> {
            val millis = Duration.between(now, requireNotNull(timer.endAt)).toMillis()
            if (millis <= 0) 0 else ((millis + 999) / 1000).toInt()
        }
        TimerStatus.PAUSED -> timer.pausedRemainingSeconds
        TimerStatus.DONE -> 0
    }

    fun pause(timer: ActiveTimer, now: Instant): ActiveTimer? {
        if (timer.status != TimerStatus.RUNNING) return null
        return timer.copy(status = TimerStatus.PAUSED, endAt = null, pausedRemainingSeconds = remainingSeconds(timer, now))
    }

    fun resume(timer: ActiveTimer, now: Instant): ActiveTimer? {
        if (timer.status != TimerStatus.PAUSED) return null
        return timer.copy(
            status = TimerStatus.RUNNING,
            endAt = now.plusSeconds(timer.pausedRemainingSeconds.toLong()),
            pausedRemainingSeconds = 0,
        )
    }

    /** Ends a running phase whose time has come; null when it has not, or when it is not running. */
    fun finishIfElapsed(timer: ActiveTimer, now: Instant): Transition? {
        if (timer.status != TimerStatus.RUNNING || remainingSeconds(timer, now) > 0) return null
        return ended(timer, actualSeconds = timer.plannedSeconds, completed = true)
    }

    /** Ends the phase now, as the user chose, and waits for them to start the next one. */
    fun skip(timer: ActiveTimer, now: Instant): Transition? {
        if (timer.status == TimerStatus.DONE) return null
        return ended(timer, actualSeconds = spent(timer, now), completed = false)
    }

    /** Abandons the phase and the cycle; whatever focus time was spent is still recorded. */
    fun stop(timer: ActiveTimer, now: Instant): Transition {
        val session = if (timer.status == TimerStatus.DONE) null else session(timer, spent(timer, now), completed = false)
        return Transition(timer = null, session = session)
    }

    /** The phase that follows the one that ended: a break after focus, focus after a break. */
    fun nextKind(timer: ActiveTimer, settings: TimerSettings): PhaseKind = when {
        timer.kind != PhaseKind.FOCUS -> PhaseKind.FOCUS
        timer.focusCount % settings.longBreakEvery == 0 -> PhaseKind.LONG_BREAK
        else -> PhaseKind.SHORT_BREAK
    }

    private fun spent(timer: ActiveTimer, now: Instant) = timer.plannedSeconds - remainingSeconds(timer, now)

    private fun ended(timer: ActiveTimer, actualSeconds: Int, completed: Boolean): Transition {
        val focus = timer.kind == PhaseKind.FOCUS
        val done = timer.copy(
            status = TimerStatus.DONE,
            endAt = null,
            pausedRemainingSeconds = 0,
            focusCount = if (focus) timer.focusCount + 1 else timer.focusCount,
        )
        return Transition(done, session(timer, actualSeconds, completed))
    }

    // Breaks are not recorded, and neither is a focus phase ended before a full minute has passed.
    private const val MIN_RECORDED_SECONDS = 60

    private fun session(timer: ActiveTimer, actualSeconds: Int, completed: Boolean): StudySession? =
        if (timer.kind == PhaseKind.FOCUS && actualSeconds >= MIN_RECORDED_SECONDS) {
            StudySession(
                label = timer.label,
                startedAt = timer.startedAt,
                plannedSeconds = timer.plannedSeconds,
                actualSeconds = actualSeconds,
                completed = completed,
            )
        } else {
            null
        }
}
