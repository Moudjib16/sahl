package io.github.moudjib16.sahl.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll

/** Redraws every Sahl widget; called when the app starts, on data changes and at midnight. */
object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        // Only the Application hands out AppLocale's Resources; a receiver or activity context does not.
        val appContext = context.applicationContext
        TodoWidget().updateAll(appContext)
        CounterWidget().updateAll(appContext)
        HabitsWidget().updateAll(appContext)
        CountdownWidget().updateAll(appContext)
    }
}
