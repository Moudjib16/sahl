package io.github.moudjib16.sahl.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.core.common.Digits
import java.text.DecimalFormatSymbols

/** The typed amount in large type with its currency code; [AmountInput] produces [amountText]. */
@Composable
fun AmountDisplay(amountText: String, currencyCode: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    val shown = AmountInput.display(amountText)
    val description = stringResource(R.string.amount_description, shown, currencyCode)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = shown,
            style = MaterialTheme.typography.displayMedium,
            color = color,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = currencyCode,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

/** The amount keypad: digits, the locale's decimal separator when the currency has decimals, and backspace. */
@Composable
fun AmountKeypad(showSeparator: Boolean, onDigit: (Char) -> Unit, onSeparator: () -> Unit, onBackspace: () -> Unit) {
    val separator = DecimalFormatSymbols.getInstance().decimalSeparator.toString()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit -> Key(onClick = { onDigit(digit) }) { KeyText(Digits.localize(digit.toString())) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showSeparator) {
                val description = stringResource(R.string.keypad_separator)
                Key(onClick = onSeparator, modifier = Modifier.semantics { contentDescription = description }) { KeyText(separator) }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Key(onClick = { onDigit('0') }) { KeyText(Digits.localize("0")) }
            Key(onClick = onBackspace) {
                Icon(Backspace, contentDescription = stringResource(R.string.keypad_backspace))
            }
        }
    }
}

private val Backspace = materialSymbol(
    "Backspace",
    "M318,760L120,480L318,200L840,200L840,760L318,760ZM360,680L760,680L760,280L360,280L218,480L360,680ZM456,640L560,536L664,640L720,584L616,480L720,376L664,320L560,424L456,320L400,376L504,480L400,584L456,640ZM760,680L760,480L760,280L760,280L760,680L760,680Z",
    autoMirror = true,
)

@Composable
private fun RowScope.Key(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val haptics = rememberSahlHaptics()
    Surface(
        onClick = {
            SahlHaptics.keyboardTap(haptics)
            onClick()
        },
        shape = CutCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .weight(1f)
            .height(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun KeyText(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall)
}
