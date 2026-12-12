package io.github.moudjib16.sahl.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.BidiFormatter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.featureapi.WidgetCountdown
import io.github.moudjib16.sahl.feature.countdown.CountdownDeepLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** The next date coming up, labeled the way its own feature labels it. */
class CountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = context.widgetEntryPoint()
        val flow = entryPoint.countdownWidgetSource().next
        val initial = flow.first()
        val colorsFlow = widgetColorsFlow(entryPoint.preferences())
        val initialColors = colorsFlow.first()
        provideContent {
            val colors by colorsFlow.collectAsState(initial = initialColors)
            GlanceTheme(colors) { CountdownWidgetContent(flow, initial) }
        }
    }
}

@Composable
private fun CountdownWidgetContent(flow: Flow<WidgetCountdown?>, initial: WidgetCountdown?) {
    val observed by flow.collectAsState(initial = initial)
    val countdown = observed
    val context = LocalContext.current
    WidgetFrame(CountdownDeepLink) {
        WidgetHeader(title = context.getString(R.string.widget_countdown_name))
        if (countdown == null) {
            WidgetEmpty(context.getString(R.string.widget_countdown_empty))
        } else {
            Text(
                text = countdown.title,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Text(
                text = countdown.timeLeft,
                maxLines = 1,
                modifier = GlanceModifier.padding(top = 2.dp),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                // The launcher's paragraph is LTR, so wrap for an LTR context (not the app locale's).
                text = BidiFormatter.getInstance(false).unicodeWrap(countdown.date),
                maxLines = 1,
                modifier = GlanceModifier.padding(top = 2.dp),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            )
        }
    }
}
