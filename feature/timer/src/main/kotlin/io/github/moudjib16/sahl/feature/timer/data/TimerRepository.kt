package io.github.moudjib16.sahl.feature.timer.data

import io.github.moudjib16.sahl.feature.timer.alarm.AlarmScheduler
import io.github.moudjib16.sahl.feature.timer.alarm.TimerNotifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerRepository @Inject constructor(
    private val dao: TimerDao,
    private val clock: Clock,
    private val scheduler: AlarmScheduler,
    private val notifier: TimerNotifier,
) {
    val timer: Flow<ActiveTimer?> = dao.observeTimer()

    val settings: Flow<TimerSettings> = dao.observeSettings().map { it ?: TimerSettings() }

    fun sessionsSince(from: Instant): Flow<List<StudySession>> = dao.observeSessionsSince(from)

    suspend fun deleteSession(id: Long) = dao.deleteSession(id)

    suspend fun restoreSession(session: StudySession) = dao.insertSession(session)

    suspend fun saveSettings(settings: TimerSettings) {
        if (settings.isValid) dao.putSettings(settings.copy(id = 1))
    }

    /** Starts a focus phase from idle, or the phase that follows the one that just ended. */
    suspend fun start(label: String?) {
        val settings = dao.getSettings() ?: TimerSettings()
        val now = clock.instant()
        val started = dao.change { current ->
            when {
                current == null -> Transition(TimerMachine.start(PhaseKind.FOCUS, label, settings, focusCount = 0, now = now))
                current.status == TimerStatus.DONE ->
                    Transition(TimerMachine.start(TimerMachine.nextKind(current, settings), current.label, settings, current.focusCount, now))
                else -> null
            }
        }
        started?.let { sync(it.timer) }
    }

    suspend fun pause() = apply { TimerMachine.pause(it, now())?.let(::Transition) }

    suspend fun resume() = apply { TimerMachine.resume(it, now())?.let(::Transition) }

    /** Ends the phase now without ringing, and waits for the next one to be started. */
    suspend fun skip() = apply { TimerMachine.skip(it, now()) }

    /** Abandons the cycle; focus time already spent is kept as a session. */
    suspend fun stop() = apply { TimerMachine.stop(it, now()) }

    /**
     * Ends the phase if its time has come and rings. Called by the alarm, by the open app and after a
     * reboot, so whichever notices first does it and the others find nothing to do.
     */
    suspend fun finishIfElapsed(): Boolean {
        val now = clock.instant()
        val finished = dao.change { it?.let { timer -> TimerMachine.finishIfElapsed(timer, now) } } ?: return false
        sync(finished.timer, ring = true)
        return true
    }

    /** After a reboot every alarm and notification is gone: bring back what is still running or paused. */
    suspend fun restore() {
        val current = dao.getTimer() ?: return
        if (current.status == TimerStatus.DONE || finishIfElapsed()) return
        sync(current)
    }

    private fun now() = clock.instant()

    private suspend fun apply(transition: (ActiveTimer) -> Transition?) {
        val changed = dao.change { it?.let(transition) } ?: return
        sync(changed.timer)
    }

    private suspend fun sync(timer: ActiveTimer?, ring: Boolean = false) {
        when (timer?.status) {
            TimerStatus.RUNNING -> {
                scheduler.schedule(requireNotNull(timer.endAt))
                notifier.showRunning(timer)
            }
            TimerStatus.PAUSED -> {
                scheduler.cancel()
                notifier.showPaused(timer)
            }
            TimerStatus.DONE -> {
                scheduler.cancel()
                if (ring) {
                    val settings = dao.getSettings() ?: TimerSettings()
                    val next = TimerMachine.nextKind(timer, settings)
                    notifier.ring(timer.kind, next, settings.minutesFor(next))
                } else {
                    notifier.clear()
                }
            }
            null -> {
                scheduler.cancel()
                notifier.clear()
            }
        }
    }
}
