package io.github.moudjib16.sahl.feature.todo.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.common.matchingSnippet
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.TaskEditRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TodoSearchSource internal constructor(
    private val repository: TodoRepository,
    private val completedLabel: () -> String,
) : SearchSource {
    @Inject
    constructor(
        repository: TodoRepository,
        @ApplicationContext context: Context,
    ) : this(repository, { context.getString(R.string.todo_filter_completed) })

    override val featureId: String = "todo"

    override fun search(query: String): Flow<List<SearchResult>> = repository.search(query).map { tasks ->
        val label = completedLabel()
        tasks.map { task ->
            val snippet = matchingSnippet(task.notes, query)
            val detail = when {
                task.isDone && snippet != null -> "$label · $snippet"
                task.isDone -> label
                else -> snippet
            }
            SearchResult(
                title = task.title,
                detail = detail,
                route = TaskEditRoute(taskId = task.id),
            )
        }
    }
}
