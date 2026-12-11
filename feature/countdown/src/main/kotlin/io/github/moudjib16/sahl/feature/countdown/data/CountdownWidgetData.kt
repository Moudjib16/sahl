package io.github.moudjib16.sahl.feature.countdown.data

import android.content.Context
import android.content.res.Resources
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.featureapi.CountdownWidgetSource
import io.github.moudjib16.sahl.core.featureapi.WidgetCountdown
import io.github.moudjib16.sahl.feature.countdown.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

/** Feeds the Countdown widget, labeling it in the feature's own strings and plurals. */
class CountdownWidgetData @Inject constructor(
    repository: CountdownRepository,
    @ApplicationContext private val context: Context,
) : CountdownWidgetSource {
    private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    private val dateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

    // The repository ticks every minute; only a real change should reach the widget.
    override val next: Flow<WidgetCountdown?> = repository.next.map { next ->
        next.countdown?.let { countdown ->
            WidgetCountdown(
                id = countdown.id,
                title = countdown.title,
                timeLeft = countdown.widgetDaysLeft(context.resources, next.now.toLocalDate()),
                date = countdown.time?.let { countdown.date.atTime(it).format(dateTimeFormatter) }
                    ?: countdown.date.format(dateFormatter),
                endsAt = countdown.endsAt(next.now.zone).toInstant(),
            )
        }
    }.distinctUntilChanged()
}

/**
 * Days even for a countdown the app shows in hours: a widget is redrawn only now and then, so a
 * count of hours would go stale between redraws. Its time is on the date line instead. Past
 * countdowns never get here, since [CountdownRepository.next] skips them.
 */
private fun Countdown.widgetDaysLeft(resources: Resources, today: LocalDate): String {
    val days = daysLeft(today)
    return when (days) {
        0L -> resources.getString(R.string.countdown_today)
        1L -> resources.getString(R.string.countdown_tomorrow)
        else -> resources.getQuantityString(R.plurals.countdown_days_left, days.toInt(), days.toInt())
    }
}
