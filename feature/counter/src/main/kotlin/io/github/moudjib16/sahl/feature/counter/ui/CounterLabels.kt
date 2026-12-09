package io.github.moudjib16.sahl.feature.counter.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.feature.counter.R
import io.github.moudjib16.sahl.feature.counter.data.Counter
import java.text.NumberFormat

/** Counts in the user's locale, with grouping ("1,250") and local digits where the locale uses them. */
@Composable
internal fun rememberCountFormat(): NumberFormat = remember { NumberFormat.getIntegerInstance() }

/** The line under a counter's name, or null for a plain counter that adds one with no target. */
@Composable
internal fun counterSummary(counter: Counter, format: NumberFormat): String? {
    val target = counter.target?.let { format.format(it) }
    return when {
        target != null && counter.step > 1 -> stringResource(R.string.counter_target_and_step, target, counter.step)
        target != null -> stringResource(R.string.counter_target, target)
        counter.step > 1 -> stringResource(R.string.counter_step_summary, counter.step)
        else -> null
    }
}
