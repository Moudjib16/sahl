package io.github.moudjib16.sahl.feature.countdown.data

import android.content.Context
import android.content.res.Resources
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.featureapi.CountdownWidgetSource
import io.github.moudjib16.sahl.core.featureapi.WidgetCountdown
import io.github.moudjib16.sahl.feature.countdown.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import kotlin.math.abs

/** Feeds the Countdown widget, labeling it in the feature's own strings and plurals. */
class CountdownWidgetData @Inject constructor(
    repository: CountdownRepository,
    @ApplicationContext private val context: Context,
) : CountdownWidgetSource {
    private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

    override val next: Flow<WidgetCountdown?> = repository.next.map { next ->
        next.countdown?.let { countdown ->
            WidgetCountdown(
                id = countdown.id,
                title = countdown.title,
                timeLeft = countdown.widgetTimeLeft(context.resources, next.now),
                date = countdown.date.format(dateFormatter),
            )
        }
    }
}

/** The same wording as the dashboard card: hours or minutes for an hourly countdown, otherwise days. */
private fun Countdown.widgetTimeLeft(resources: Resources, now: ZonedDateTime): String {
    val days = daysLeft(now.toLocalDate())
    val past = isPast(now)
    if (inHours && !past && !(time == null && days == 0L)) {
        val left = timeLeft(now)
        val hours = left.toHours().toInt()
        if (hours >= 1) return resources.getQuantityString(R.plurals.countdown_hours_left, hours, hours)
        val minutes = left.toMinutes().toInt().coerceAtLeast(1)
        return resources.getQuantityString(R.plurals.countdown_minutes_left, minutes, minutes)
    }
    if (past && days == 0L) return resources.getString(R.string.countdown_earlier_today)
    val count = abs(days).toInt()
    return when {
        days == 0L -> resources.getString(R.string.countdown_today)
        days == 1L -> resources.getString(R.string.countdown_tomorrow)
        days == -1L -> resources.getString(R.string.countdown_yesterday)
        days > 0 -> resources.getQuantityString(R.plurals.countdown_days_left, count, count)
        else -> resources.getQuantityString(R.plurals.countdown_days_ago, count, count)
    }
}
