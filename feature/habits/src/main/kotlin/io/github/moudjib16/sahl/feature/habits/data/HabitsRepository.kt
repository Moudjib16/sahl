package io.github.moudjib16.sahl.feature.habits.data

import io.github.moudjib16.sahl.core.common.currentDate
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitsRepository @Inject constructor(
    private val dao: HabitDao,
    private val clock: Clock,
) {
    val habits: Flow<List<Habit>> = dao.observeHabits()

    val checks: Flow<List<HabitCheck>> = dao.observeChecks()

    /** Today, moving on at each midnight. */
    val today: Flow<LocalDate> = currentDate(clock)

    fun habit(id: Long): Flow<Habit?> = dao.observeHabit(id)

    fun checks(habitId: Long): Flow<List<HabitCheck>> = dao.observeChecks(habitId)

    /** The local day the habit was created, from which its streaks start. */
    fun startDate(habit: Habit): LocalDate = habit.createdAt.atZone(clock.zone).toLocalDate()

    suspend fun add(name: String, color: Int, weekdays: Int) {
        dao.insertHabit(Habit(name = name.trim(), color = color, weekdays = weekdays, position = dao.nextPosition(), createdAt = clock.instant()))
    }

    suspend fun update(habit: Habit) = dao.updateHabit(habit.copy(name = habit.name.trim()))

    suspend fun setArchived(habit: Habit, archived: Boolean) = dao.updateHabit(habit.copy(archived = archived))

    suspend fun move(habit: Habit, offset: Int) = dao.move(habit.id, offset)

    /** Deletes the habit and its whole history. */
    suspend fun delete(habit: Habit) = dao.deleteHabit(habit)

    suspend fun toggle(habit: Habit, date: LocalDate) = dao.toggle(habit.id, date)

    suspend fun toggleToday(habitId: Long) = dao.toggle(habitId, LocalDate.now(clock))
}
