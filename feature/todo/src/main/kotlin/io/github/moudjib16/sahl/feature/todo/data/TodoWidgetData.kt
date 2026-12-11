package io.github.moudjib16.sahl.feature.todo.data

import io.github.moudjib16.sahl.core.featureapi.TodoWidgetSource
import io.github.moudjib16.sahl.core.featureapi.WidgetTask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Feeds the Tasks widget from the same queries as the Tasks screen. */
class TodoWidgetData @Inject constructor(
    private val repository: TodoRepository,
) : TodoWidgetSource {
    override val today: Flow<List<WidgetTask>> = repository.observeWidgetTasks().map { (overdue, today) ->
        overdue.map { it.toWidgetTask(isOverdue = true) } + today.map { it.toWidgetTask(isOverdue = false) }
    }
}

private fun Task.toWidgetTask(isOverdue: Boolean) = WidgetTask(id = id, title = title, isDone = isDone, isOverdue = isOverdue)
