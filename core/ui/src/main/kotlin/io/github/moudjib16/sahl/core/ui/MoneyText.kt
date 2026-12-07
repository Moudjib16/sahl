package io.github.moudjib16.sahl.core.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import io.github.moudjib16.sahl.core.common.MoneyFormatter

@Composable
fun MoneyText(
    amountMinor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val text = remember(amountMinor, currencyCode) { MoneyFormatter.format(amountMinor, currencyCode) }
    // Tabular figures keep amounts aligned when they are stacked in a list.
    Text(text = text, modifier = modifier, color = color, style = style.copy(fontFeatureSettings = "tnum"))
}
