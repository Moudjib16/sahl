package io.github.moudjib16.sahl.core.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle

/**
 * A time of day as the phone shows it: the language's default format would give "9:00 AM" in
 * English even when the user has turned on 24-hour time in the system settings.
 */
@Composable
fun timeText(time: LocalTime): String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    val formatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        .withDecimalStyle(DecimalStyle.of(locale))
    return time.format(formatter)
}
