package io.github.moudjib16.sahl.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.featureapi.WidgetTask
import io.github.moudjib16.sahl.feature.todo.TodoDeepLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Overdue tasks first, then today's, done ones included and struck through. */
class TodoWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = context.widgetEntryPoint()
        val flow = entryPoint.todoWidgetSource().today
        val initial = flow.first()
        val colorsFlow = widgetColorsFlow(entryPoint.preferences())
        val initialColors = colorsFlow.first()
        provideContent {
            val colors by colorsFlow.collectAsState(initial = initialColors)
            GlanceTheme(colors) { TodoWidgetContent(flow, initial) }
        }
    }
}

@Composable
private fun TodoWidgetContent(flow: Flow<List<WidgetTask>>, initial: List<WidgetTask>) {
    val tasks by flow.collectAsState(initial = initial)
    val context = LocalContext.current
    WidgetFrame(TodoDeepLink) {
        WidgetHeader(
            title = context.getString(R.string.widget_todo_name),
            badge = if (tasks.isEmpty()) null else context.getString(
                R.string.widget_done_badge,
                tasks.count { it.isDone },
                tasks.size,
            ),
        )
        if (tasks.isEmpty()) {
            WidgetEmpty(context.getString(R.string.widget_todo_empty))
        } else {
            val shown = tasks.take(MAX_TASK_ROWS)
            shown.forEach { task -> WidgetCheckRow(label = task.title, done = task.isDone, overdue = task.isOverdue) }
            val rest = tasks.size - shown.size
            if (rest > 0) {
                Text(
                    text = context.resources.getQuantityString(R.plurals.widget_more_tasks, rest, rest),
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
        }
    }
}

private const val MAX_TASK_ROWS = 4
