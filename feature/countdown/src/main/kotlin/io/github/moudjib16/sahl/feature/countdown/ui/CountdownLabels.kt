package io.github.moudjib16.sahl.feature.countdown.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.timeText
import io.github.moudjib16.sahl.feature.countdown.R
import io.github.moudjib16.sahl.feature.countdown.data.Countdown
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The large label: hours or minutes left for a countdown counted in hours, otherwise "Today",
 * "Tomorrow", "12 days", "Earlier today", "Yesterday" or "3 days ago".
 */
@Composable
internal fun timeLeftLabel(countdown: Countdown, now: ZonedDateTime): String {
    val days = countdown.daysLeft(now.toLocalDate())
    val past = countdown.isPast(now)
    // A countdown for a whole day has no hour to count to once its day has come.
    if (countdown.inHours && !past && !(countdown.time == null && days == 0L)) {
        val left = countdown.timeLeft(now)
        val hours = left.toHours().toInt()
        if (hours >= 1) return pluralStringResource(R.plurals.countdown_hours_left, hours, hours)
        val minutes = left.toMinutes().toInt().coerceAtLeast(1)
        return pluralStringResource(R.plurals.countdown_minutes_left, minutes, minutes)
    }
    if (past && days == 0L) return stringResource(R.string.countdown_earlier_today)
    return daysLabel(days)
}

/** Whether the countdown is due today and still to come, for the saffron highlight. */
internal fun Countdown.isToday(now: ZonedDateTime): Boolean = date == now.toLocalDate() && !isPast(now)

@Composable
private fun daysLabel(days: Long): String {
    val count = Math.abs(days).toInt()
    return when {
        days == 0L -> stringResource(R.string.countdown_today)
        days == 1L -> stringResource(R.string.countdown_tomorrow)
        days == -1L -> stringResource(R.string.countdown_yesterday)
        days > 0 -> pluralStringResource(R.plurals.countdown_days_left, count, count)
        else -> pluralStringResource(R.plurals.countdown_days_ago, count, count)
    }
}

/** The full date, with the time when there is one: "Monday, January 18, 2027, 09:00". */
@Composable
internal fun Countdown.dateText(): String {
    val time = time ?: return date.fullText()
    return stringResource(R.string.countdown_date_and_time, date.fullText(), timeText(time))
}

private fun LocalDate.fullText(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).localized())

/** The date without the weekday, such as "January 18, 2027", for narrow places like the dialog's button. */
internal fun LocalDate.longText(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).localized())
