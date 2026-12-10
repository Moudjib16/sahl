package io.github.moudjib16.sahl.feature.habits.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.habits.HabitDetailRoute
import io.github.moudjib16.sahl.feature.habits.data.Habit
import io.github.moudjib16.sahl.feature.habits.data.HabitStats
import io.github.moudjib16.sahl.feature.habits.data.HabitsRepository
import io.github.moudjib16.sahl.feature.habits.data.freezeWeekStart
import io.github.moudjib16.sahl.feature.habits.data.stats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HabitDetailUiState(
    val habit: Habit,
    val today: LocalDate,
    val start: LocalDate,
    val done: Set<LocalDate>,
    val stats: HabitStats,
)

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    private val repository: HabitsRepository,
    private val savedStateHandle: SavedStateHandle,
    preferences: UserPreferencesRepository,
) : ViewModel() {
    private val id = savedStateHandle.toRoute<HabitDetailRoute>().id

    /** Null while loading, and once the habit has been deleted. */
    val uiState: StateFlow<HabitDetailUiState?> =
        combine(repository.habit(id), repository.checks(id), repository.today, preferences.freezeWeekStart) { habit, checks, today, freezeWeekStart ->
            habit?.let {
                val done = checks.map { check -> check.date }.toSet()
                val start = repository.startDate(it)
                HabitDetailUiState(it, today, start, done, it.stats(done, start, today, freezeWeekStart))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The month shown in the calendar; null means the current one. */
    var month by mutableStateOf(savedStateHandle.get<String>(KEY_MONTH)?.let(YearMonth::parse))
        private set

    /** Set once the habit is deleted and the screen should close. */
    var isFinished by mutableStateOf(false)
        private set

    fun showMonth(month: YearMonth) {
        this.month = month
        savedStateHandle[KEY_MONTH] = month.toString()
    }

    /** Days after today cannot be done yet, so only today and earlier toggle. */
    fun toggle(date: LocalDate) {
        val state = uiState.value ?: return
        if (date.isAfter(state.today)) return
        viewModelScope.launch { repository.toggle(state.habit, date) }
    }

    fun update(habit: Habit) {
        viewModelScope.launch { repository.update(habit) }
    }

    fun setArchived(archived: Boolean) {
        val habit = uiState.value?.habit ?: return
        viewModelScope.launch { repository.setArchived(habit, archived) }
    }

    fun delete() {
        val habit = uiState.value?.habit ?: return
        viewModelScope.launch {
            repository.delete(habit)
            isFinished = true
        }
    }

    private companion object {
        const val KEY_MONTH = "month"
    }
}
