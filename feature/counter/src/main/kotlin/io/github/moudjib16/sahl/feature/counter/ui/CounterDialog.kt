package io.github.moudjib16.sahl.feature.counter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.core.common.Digits
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.SwatchPicker
import io.github.moudjib16.sahl.feature.counter.R
import io.github.moudjib16.sahl.feature.counter.data.Counter

/** Adds a counter when [initial] is null, otherwise edits it. A blank target means none. */
@Composable
internal fun CounterDialog(
    initial: Counter?,
    onDismiss: () -> Unit,
    onSave: (name: String, color: Int, step: Int, target: Int?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: SwatchColors.first()) }
    var step by rememberSaveable { mutableStateOf(Digits.localize((initial?.step ?: 1).toString())) }
    var target by rememberSaveable { mutableStateOf(initial?.target?.let { Digits.localize(it.toString()) }.orEmpty()) }
    val stepValue = step.toIntOrNull()?.takeIf { it >= 1 }
    val targetValue = target.toIntOrNull()?.takeIf { it >= 1 }
    val valid = name.isNotBlank() && stepValue != null && (target.isEmpty() || targetValue != null)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.counter_new else R.string.counter_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.counter_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(step, { step = it }, stringResource(R.string.counter_step), Modifier.weight(1f))
                    NumberField(
                        value = target,
                        onValueChange = { target = it },
                        label = stringResource(R.string.counter_target_label),
                        placeholder = stringResource(R.string.counter_no_target),
                        modifier = Modifier.weight(1f),
                    )
                }
                SwatchPicker(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, color, stepValue!!, targetValue) }, enabled = valid) {
                Text(stringResource(R.string.counter_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.counter_cancel)) } },
    )
}

// Five digits keep the value well inside Int and the count readable inside the star.
private const val MaxDigits = 5

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= MaxDigits && it.all(Char::isDigit)) onValueChange(it) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
