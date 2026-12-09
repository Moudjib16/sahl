package io.github.moudjib16.sahl.feature.timer.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class LabelTime(val label: String?, val seconds: Int)

data class FocusStats(
    val todaySeconds: Int = 0,
    val weekSeconds: Int = 0,
    /** This week's focus time per label, the most time first; sessions without a label are grouped under null. */
    val byLabel: List<LabelTime> = emptyList(),
)

fun weekStart(today: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))

/** A session counts on the day it started, in [zone]; one that runs past midnight is not split. */
fun focusStats(sessions: List<StudySession>, today: LocalDate, zone: ZoneId, firstDayOfWeek: DayOfWeek): FocusStats {
    val start = weekStart(today, firstDayOfWeek)
    val thisWeek = sessions.filter { s ->
        val day = s.startedAt.atZone(zone).toLocalDate()
        !day.isBefore(start) && !day.isAfter(today)
    }
    return FocusStats(
        todaySeconds = thisWeek.filter { it.startedAt.atZone(zone).toLocalDate() == today }.sumOf { it.actualSeconds },
        weekSeconds = thisWeek.sumOf { it.actualSeconds },
        byLabel = thisWeek.groupBy { it.label }
            .map { (label, list) -> LabelTime(label, list.sumOf { it.actualSeconds }) }
            .sortedByDescending { it.seconds },
    )
}
