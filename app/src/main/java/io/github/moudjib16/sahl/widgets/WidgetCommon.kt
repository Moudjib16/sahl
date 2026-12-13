package io.github.moudjib16.sahl.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import io.github.moudjib16.sahl.MainActivity
import io.github.moudjib16.sahl.R
import kotlin.math.roundToInt

/**
 * Taps open the app through an explicit intent with a deep link, the same private route the
 * launcher shortcuts use: no manifest VIEW filter, and the app lock still covers it.
 */
internal fun widgetTap(context: Context, deepLink: String): Action =
    actionStartActivity(
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse(deepLink))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

/** The frame shared by every widget: Sahl surface, cut corners and the feature's deep link. */
@Composable
internal fun WidgetFrame(deepLink: String, content: @Composable ColumnScope.() -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .appWidgetBackground()
            .cornerRadius(18.dp)
            .clickable(widgetTap(context, deepLink))
            .padding(14.dp),
        content = content,
    )
}

/** The small feature name at the top, with an optional count on the end side. */
@Composable
internal fun WidgetHeader(title: String, badge: String? = null) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        if (badge != null) {
            Text(
                text = badge,
                maxLines = 1,
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            )
        }
    }
}

/**
 * One task or habit: a filled dot when done, struck through, on a single line; an [overdue] task
 * takes the error color, the same warning the Tasks screen uses. With [onClick]
 * the row is its own tap target instead of opening the app, so it gets a little more height.
 */
@Composable
internal fun WidgetCheckRow(label: String, done: Boolean, overdue: Boolean = false, onClick: Action? = null) {
    val context = LocalContext.current
    val description = context.getString(
        when {
            done -> R.string.widget_item_done
            overdue -> R.string.widget_item_overdue
            else -> R.string.widget_item_not_done
        },
        label,
    )
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .then(if (onClick != null) GlanceModifier.clickable(onClick) else GlanceModifier)
            .padding(vertical = if (onClick != null) 4.dp else 2.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(9.dp)
                .background(
                    when {
                        done -> GlanceTheme.colors.primary
                        overdue -> GlanceTheme.colors.error
                        else -> GlanceTheme.colors.outline
                    },
                )
                .cornerRadius(5.dp),
        ) {}
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
            text = label,
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
            style = TextStyle(
                color = when {
                    done -> GlanceTheme.colors.onSurfaceVariant
                    overdue -> GlanceTheme.colors.error
                    else -> GlanceTheme.colors.onSurface
                },
                fontSize = 13.sp,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
            ),
        )
    }
}

/** Centered empty message that takes the rest of the widget. */
@Composable
internal fun ColumnScope.WidgetEmpty(text: String) {
    Box(
        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            maxLines = 2,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
        )
    }
}

/** A thin bar in ten cells, so it stretches with the widget instead of a fixed width. */
@Composable
internal fun WidgetProgress(fraction: Float) {
    val filled = (fraction.coerceIn(0f, 1f) * 10).roundToInt()
    Row(modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp)) {
        repeat(10) { index ->
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(5.dp)
                    .padding(end = if (index < 9) 3.dp else 0.dp)
                    .background(GlanceTheme.colors.surfaceVariant),
            ) {
                if (index < filled) {
                    Box(modifier = GlanceModifier.fillMaxSize().background(GlanceTheme.colors.primary)) {}
                }
            }
        }
    }
}
