package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.DateOnlyTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A small diamond: a square with fully cut corners, echoing the zellige tiles. */
@Composable
internal fun ListMarker(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(10.dp)
            .background(color, CutCornerShape(50)),
    )
}

@Composable
internal fun dateLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.todo_due_today)
        today.plusDays(1) -> stringResource(R.string.todo_due_tomorrow)
        today.minusDays(1) -> stringResource(R.string.todo_due_yesterday)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

internal fun timeLabel(time: LocalTime): String =
    time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

@Composable
internal fun dateTimeLabel(date: LocalDate, time: LocalTime): String =
    stringResource(R.string.todo_due_with_time, dateLabel(date), timeLabel(time))

@Composable
internal fun dueLabel(dueAt: Instant): String {
    val due = dueAt.atZone(ZoneId.systemDefault())
    val time = due.toLocalTime()
    return if (time == DateOnlyTime) dateLabel(due.toLocalDate()) else dateTimeLabel(due.toLocalDate(), time)
}
