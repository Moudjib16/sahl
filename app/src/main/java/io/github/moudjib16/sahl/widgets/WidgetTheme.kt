package io.github.moudjib16.sahl.widgets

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
 * "System" hands over both palettes so the launcher switches them itself when the phone goes dark,
 * which an app that is not running could not do.
 */
internal fun widgetColorsFlow(preferences: UserPreferencesRepository): Flow<ColorProviders> =
    preferences.themeMode.map { mode ->
        when (mode) {
            ThemeMode.SYSTEM -> materialColorProviders(
                light = sahlWidgetColors(dark = false, amoled = false),
                dark = sahlWidgetColors(dark = true, amoled = false),
            )
            ThemeMode.LIGHT -> materialColorProviders(sahlWidgetColors(dark = false, amoled = false))
            ThemeMode.DARK -> materialColorProviders(sahlWidgetColors(dark = true, amoled = false))
            ThemeMode.AMOLED -> materialColorProviders(sahlWidgetColors(dark = true, amoled = true))
        }
    }
