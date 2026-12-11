package io.github.moudjib16.sahl.feature.habits.data

import io.github.moudjib16.sahl.core.featureapi.HabitsWidgetSource
import io.github.moudjib16.sahl.core.featureapi.WidgetHabit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** Feeds the Habits widget from the same habits and checks as the app, and ticks them from it. */
class HabitsWidgetData @Inject constructor(
    private val repository: HabitsRepository,
) : HabitsWidgetSource {
    override val today: Flow<List<WidgetHabit>> =
        combine(repository.today, repository.habits, repository.checks) { today, habits, checks ->
            val done = checks.filter { it.date == today }.mapTo(mutableSetOf()) { it.habitId }
            habits
                .filter { !it.archived && it.isScheduledOn(today) }
                .map { habit -> WidgetHabit(id = habit.id, name = habit.name, isDone = habit.id in done) }
        }

    override suspend fun toggleToday(id: Long) = repository.toggleToday(id)
}
