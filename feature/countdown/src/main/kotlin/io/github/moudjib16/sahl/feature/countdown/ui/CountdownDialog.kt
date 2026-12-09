package io.github.moudjib16.sahl.feature.countdown.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.core.ui.DateDialog
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.SwatchPicker
import io.github.moudjib16.sahl.feature.countdown.R
import io.github.moudjib16.sahl.feature.countdown.data.Countdown
import java.time.LocalDate

/** Adds a countdown when [initial] is null, starting on [defaultDate]; otherwise edits it. */
@Composable
internal fun CountdownDialog(
    initial: Countdown?,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (title: String, date: LocalDate, color: Int) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(initial?.date ?: defaultDate) }
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: SwatchColors.first()) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.countdown_new else R.string.countdown_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.countdown_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                val dateLabel = stringResource(R.string.countdown_date)
                val dateText = date.longText()
                OutlinedButton(
                    onClick = { pickingDate = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "$dateLabel, $dateText" },
                ) {
                    Icon(SahlIcons.Calendar, contentDescription = null)
                    Text(dateText, modifier = Modifier.padding(start = 8.dp))
                }
                SwatchPicker(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, date, color) }, enabled = title.isNotBlank()) {
                Text(stringResource(R.string.countdown_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.countdown_cancel)) } },
    )

    if (pickingDate) {
        DateDialog(
            initial = date,
            onDismiss = { pickingDate = false },
            onConfirm = { date = it; pickingDate = false },
        )
    }
}
