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
    override val today: Flow<List<WidgetTask>> = repository.observeWidgetToday().map { tasks ->
        tasks.map { task -> WidgetTask(id = task.id, title = task.title, isDone = task.isDone) }
    }
}
