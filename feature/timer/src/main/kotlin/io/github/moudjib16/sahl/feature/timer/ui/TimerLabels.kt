package io.github.moudjib16.sahl.feature.timer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.feature.timer.R
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind

@Composable
internal fun kindName(kind: PhaseKind): String = stringResource(
    when (kind) {
        PhaseKind.FOCUS -> R.string.timer_focus
        PhaseKind.SHORT_BREAK -> R.string.timer_short_break
        PhaseKind.LONG_BREAK -> R.string.timer_long_break
    },
)

/** "25:00", or "1:05:00" from an hour up. */
internal fun clock(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

/** "1 h 25 min", or "25 min" under an hour; seconds are dropped. */
@Composable
internal fun duration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    return if (minutes >= 60) {
        stringResource(R.string.timer_duration_hm, minutes / 60, minutes % 60)
    } else {
        stringResource(R.string.timer_duration_m, minutes)
    }
}
