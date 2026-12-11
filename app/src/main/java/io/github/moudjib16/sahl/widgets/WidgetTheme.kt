package io.github.moudjib16.sahl.widgets

import android.content.Context
import android.content.res.Configuration
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders as materialColorProviders
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.ui.sahlWidgetColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The app theme translated for Glance, as a flow. Widgets cannot read MaterialTheme, so the same
 * Sahl palette and AMOLED rule are resolved here; a wallpaper (dynamic) scheme is never used on a
 * widget. Collected inside the widget composition, so changing the theme repaints a placed widget.
 */
internal fun Context.widgetColorsFlow(preferences: UserPreferencesRepository): Flow<ColorProviders> =
    preferences.themeMode.map { mode ->
        val systemDark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
        }
        materialColorProviders(sahlWidgetColors(dark = dark, amoled = mode == ThemeMode.AMOLED))
    }
