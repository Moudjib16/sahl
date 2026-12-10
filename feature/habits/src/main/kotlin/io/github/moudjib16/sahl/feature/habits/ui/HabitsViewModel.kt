package io.github.moudjib16.sahl.feature.habits.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.habits.data.Habit
import io.github.moudjib16.sahl.feature.habits.data.HabitCheck
import io.github.moudjib16.sahl.feature.habits.data.HabitsRepository
import io.github.moudjib16.sahl.feature.habits.data.freezeWeekStart
import io.github.moudjib16.sahl.feature.habits.data.stats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HabitRow(val habit: Habit, val doneToday: Boolean, val streak: Int)

data class HabitsUiState(
    val today: LocalDate? = null,
    /** Habits scheduled today, in the user's order. */
    val scheduled: List<HabitRow> = emptyList(),
    val notToday: List<HabitRow> = emptyList(),
    val archived: List<HabitRow> = emptyList(),
) {
    val isLoading get() = today == null
    val isEmpty get() = scheduled.isEmpty() && notToday.isEmpty() && archived.isEmpty()
}

internal fun List<HabitCheck>.datesByHabit(): Map<Long, Set<LocalDate>> =
    groupBy({ it.habitId }, { it.date }).mapValues { it.value.toSet() }

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val repository: HabitsRepository,
    preferences: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<HabitsUiState> =
        combine(repository.today, repository.habits, repository.checks, preferences.freezeWeekStart) { today, habits, checks, freezeWeekStart ->
            val done = checks.datesByHabit()
            val rows = habits.map { habit ->
                val days = done[habit.id].orEmpty()
                HabitRow(habit, today in days, habit.stats(days, repository.startDate(habit), today, freezeWeekStart).currentStreak)
            }
            val (archived, active) = rows.partition { it.habit.archived }
            val (scheduled, notToday) = active.partition { it.habit.isScheduledOn(today) }
            HabitsUiState(today, scheduled, notToday, archived)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsUiState())

    fun toggleToday(habit: Habit) {
        val today = uiState.value.today ?: return
        viewModelScope.launch { repository.toggle(habit, today) }
    }

    fun add(name: String, color: Int, weekdays: Int) {
        viewModelScope.launch { repository.add(name, color, weekdays) }
    }

    fun update(habit: Habit) {
        viewModelScope.launch { repository.update(habit) }
    }

    fun setArchived(habit: Habit, archived: Boolean) {
        viewModelScope.launch { repository.setArchived(habit, archived) }
    }

    fun move(habit: Habit, offset: Int) {
        viewModelScope.launch { repository.move(habit, offset) }
    }
}
