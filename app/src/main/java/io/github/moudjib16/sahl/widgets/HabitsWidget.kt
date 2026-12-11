package io.github.moudjib16.sahl.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.updateAll
import androidx.glance.appwidget.provideContent
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.featureapi.WidgetHabit
import io.github.moudjib16.sahl.feature.habits.HabitsDeepLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** The habits scheduled today, with today's tick and nothing archived. */
class HabitsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = context.widgetEntryPoint()
        val flow = entryPoint.habitsWidgetSource().today
        val initial = flow.first()
        val colorsFlow = widgetColorsFlow(entryPoint.preferences())
        val initialColors = colorsFlow.first()
        val lockedFlow = entryPoint.preferences().appLockEnabled
        val initialLocked = lockedFlow.first()
        provideContent {
            val colors by colorsFlow.collectAsState(initial = initialColors)
            val locked by lockedFlow.collectAsState(initial = initialLocked)
            GlanceTheme(colors) { HabitsWidgetContent(flow, initial, locked) }
        }
    }
}

@Composable
private fun HabitsWidgetContent(flow: Flow<List<WidgetHabit>>, initial: List<WidgetHabit>, locked: Boolean) {
    val habits by flow.collectAsState(initial = initial)
    val context = LocalContext.current
    WidgetFrame(HabitsDeepLink) {
        WidgetHeader(
            title = context.getString(R.string.widget_habits_name),
            badge = if (habits.isEmpty()) null else context.getString(
                R.string.widget_done_badge,
                habits.count { it.isDone },
                habits.size,
            ),
        )
        if (habits.isEmpty()) {
            WidgetEmpty(context.getString(R.string.widget_habits_empty))
        } else {
            val shown = habits.take(MAX_HABIT_ROWS)
            shown.forEach { habit ->
                WidgetCheckRow(
                    label = habit.name,
                    done = habit.isDone,
                    // With app lock on, a row has no action of its own, so the tap opens the app to unlock.
                    onClick = if (locked) {
                        null
                    } else {
                        actionRunCallback<HabitToggleAction>(actionParametersOf(HabitIdKey to habit.id))
                    },
                )
            }
            val rest = habits.size - shown.size
            if (rest > 0) {
                Text(
                    text = context.resources.getQuantityString(R.plurals.widget_more_habits, rest, rest),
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

private const val MAX_HABIT_ROWS = 4

internal val HabitIdKey = ActionParameters.Key<Long>("habitId")

/**
 * Ticks or unticks today's check through the repository, then redraws every habits widget in
 * place. Glance instantiates this class on its own, so it must keep a public zero-argument constructor.
 * Checks app lock again for a widget drawn before the lock was turned on, like [CounterIncrementAction].
 */
class HabitToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[HabitIdKey] ?: return
        val entryPoint = context.widgetEntryPoint()
        if (!entryPoint.preferences().appLockEnabled.first()) entryPoint.habitsWidgetSource().toggleToday(id)
        HabitsWidget().updateAll(context)
    }
}
