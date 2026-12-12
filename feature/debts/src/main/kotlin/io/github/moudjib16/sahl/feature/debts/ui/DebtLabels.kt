package io.github.moudjib16.sahl.feature.debts.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.feature.debts.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun dateLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.debts_today)
    today.minusDays(1) -> stringResource(R.string.debts_yesterday)
    else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized())
}

@Composable
internal fun dueLabel(dueDate: LocalDate, today: LocalDate, overdue: Boolean): String {
    val formatted = dueDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).localized())
    return when {
        overdue -> stringResource(R.string.debts_overdue_since, formatted)
        dueDate == today -> stringResource(R.string.debts_due_today)
        else -> stringResource(R.string.debts_due, formatted)
    }
}
