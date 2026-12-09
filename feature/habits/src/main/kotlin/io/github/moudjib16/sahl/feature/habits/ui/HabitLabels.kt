package io.github.moudjib16.sahl.feature.habits.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.feature.habits.R
import io.github.moudjib16.sahl.feature.habits.data.EVERY_DAY
import io.github.moudjib16.sahl.feature.habits.data.Habit
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** The seven weekdays starting on the locale's first day, as calendars there do. */
internal fun weekdaysFor(locale: Locale): List<DayOfWeek> {
    val first = WeekFields.of(locale).firstDayOfWeek
    return (0L until 7L).map { first.plus(it) }
}

@Composable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** "Every day" or the scheduled days, such as "Mon, Wed, Fri". */
@Composable
internal fun scheduleText(habit: Habit): String {
    if (habit.weekdays == EVERY_DAY) return stringResource(R.string.habits_every_day)
    val locale = currentLocale()
    return weekdaysFor(locale).filter(habit::isScheduledOn).joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
}
