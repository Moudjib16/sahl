package io.github.moudjib16.sahl.feature.countdown.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.feature.countdown.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "Today", "Tomorrow", "12 days", "Yesterday" or "3 days ago". */
@Composable
internal fun daysLabel(days: Long): String {
    val count = Math.abs(days).toInt()
    return when {
        days == 0L -> stringResource(R.string.countdown_today)
        days == 1L -> stringResource(R.string.countdown_tomorrow)
        days == -1L -> stringResource(R.string.countdown_yesterday)
        days > 0 -> pluralStringResource(R.plurals.countdown_days_left, count, count)
        else -> pluralStringResource(R.plurals.countdown_days_ago, count, count)
    }
}

/** The full date in the user's language, such as "Monday, January 18, 2027". */
internal fun LocalDate.fullText(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))

/** The date without the weekday, such as "January 18, 2027", for narrow places like the dialog's button. */
internal fun LocalDate.longText(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
