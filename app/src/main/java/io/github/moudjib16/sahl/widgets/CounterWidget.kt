package io.github.moudjib16.sahl.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.BidiFormatter
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.featureapi.WidgetCounter
import io.github.moudjib16.sahl.feature.counter.CounterDeepLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.NumberFormat

/** The counter used last, with the same step its + button adds, without opening the app. */
class CounterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = context.widgetEntryPoint()
        val flow = entryPoint.counterWidgetSource().latest
        val initial = flow.first()
        val colorsFlow = widgetColorsFlow(entryPoint.preferences())
        val initialColors = colorsFlow.first()
        val lockedFlow = entryPoint.preferences().appLockEnabled
        val initialLocked = lockedFlow.first()
        provideContent {
            val colors by colorsFlow.collectAsState(initial = initialColors)
            val locked by lockedFlow.collectAsState(initial = initialLocked)
            GlanceTheme(colors) { CounterWidgetContent(flow, initial, locked) }
        }
    }
}

@Composable
private fun CounterWidgetContent(flow: Flow<WidgetCounter?>, initial: WidgetCounter?, locked: Boolean) {
    val observed by flow.collectAsState(initial = initial)
    val counter = observed
    val context = LocalContext.current
    WidgetFrame(CounterDeepLink) {
        if (counter == null) {
            WidgetHeader(title = context.getString(R.string.widget_counter_name))
            WidgetEmpty(context.getString(R.string.widget_counter_empty))
        } else {
            Text(
                text = counter.name,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = NumberFormat.getIntegerInstance().format(counter.count),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Button(
                    text = context.getString(R.string.widget_counter_add, counter.step),
                    // With app lock on, the button opens the app to unlock instead of counting.
                    onClick = if (locked) {
                        widgetTap(context, CounterDeepLink)
                    } else {
                        actionRunCallback<CounterIncrementAction>(actionParametersOf(CounterIdKey to counter.id))
                    },
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = GlanceTheme.colors.primary,
                        contentColor = GlanceTheme.colors.onPrimary,
                    ),
                )
            }
            val target = counter.target
            if (target != null && target > 0) {
                Text(
                    // The launcher's paragraph is LTR, so wrap for an LTR context (not the app locale's).
                    text = BidiFormatter.getInstance(false).unicodeWrap(
                        context.getString(R.string.widget_counter_progress, counter.count, target),
                    ),
                    maxLines = 1,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                )
                WidgetProgress(counter.count.toFloat() / target)
            }
        }
    }
}

internal val CounterIdKey = ActionParameters.Key<Long>("counterId")

/**
 * Adds one step through the repository, then redraws every counter widget in place. Glance
 * instantiates this class on its own, so it must keep a public zero-argument constructor.
 * A widget drawn before app lock was turned on can still send this, so the lock is checked
 * here too; the redraw then swaps the button for one that opens the app.
 */
class CounterIncrementAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[CounterIdKey] ?: return
        val entryPoint = context.widgetEntryPoint()
        if (!entryPoint.preferences().appLockEnabled.first()) entryPoint.counterWidgetSource().increment(id)
        CounterWidget().updateAll(context)
    }
}
