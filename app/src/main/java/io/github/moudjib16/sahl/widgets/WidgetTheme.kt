package io.github.moudjib16.sahl.widgets

import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders as materialColorProviders
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.ui.SahlAccent
import io.github.moudjib16.sahl.core.ui.sahlWidgetColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The app theme translated for Glance, as a flow. Widgets cannot read MaterialTheme, so the same
 * Sahl palette and AMOLED rule are resolved here; a wallpaper (dynamic) scheme is never used on a
 * widget. Collected inside the widget composition, so changing the theme repaints a placed widget.
 * "System" hands over both palettes so the launcher switches them itself when the phone goes dark,
 * which an app that is not running could not do.
 */
internal fun widgetColorsFlow(preferences: UserPreferencesRepository): Flow<ColorProviders> =
    combine(preferences.themeMode, preferences.accentColor) { mode, accentColor ->
        val accent = SahlAccent.entries[accentColor.ordinal]
        when (mode) {
            ThemeMode.SYSTEM -> materialColorProviders(
                light = sahlWidgetColors(dark = false, amoled = false, accent = accent),
                dark = sahlWidgetColors(dark = true, amoled = false, accent = accent),
            )
            ThemeMode.LIGHT -> materialColorProviders(sahlWidgetColors(dark = false, amoled = false, accent = accent))
            ThemeMode.DARK -> materialColorProviders(sahlWidgetColors(dark = true, amoled = false, accent = accent))
            ThemeMode.AMOLED -> materialColorProviders(sahlWidgetColors(dark = true, amoled = true, accent = accent))
        }
    }
