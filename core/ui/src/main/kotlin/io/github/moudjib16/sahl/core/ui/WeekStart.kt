package io.github.moudjib16.sahl.core.ui

import androidx.compose.runtime.compositionLocalOf
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

/** The day calendars and weekday pickers start on; the app provides the user's choice. */
val LocalWeekStart = compositionLocalOf<DayOfWeek> { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
