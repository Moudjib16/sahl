package io.github.moudjib16.sahl.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private class Swatch(val argb: Int, @StringRes val name: Int)

// Mid-tones drawn from the Zellige palette, chosen to read on both light and dark surfaces.
private val Swatches = listOf(
    Swatch(0xFF12807A.toInt(), R.string.swatch_teal),
    Swatch(0xFFE0A526.toInt(), R.string.swatch_saffron),
    Swatch(0xFFB23A3A.toInt(), R.string.swatch_brick),
    Swatch(0xFF3B4A8F.toInt(), R.string.swatch_indigo),
    Swatch(0xFF6E7F2E.toInt(), R.string.swatch_olive),
    Swatch(0xFF7A3E6E.toInt(), R.string.swatch_plum),
    Swatch(0xFF2E7DB0.toInt(), R.string.swatch_sky),
    Swatch(0xFF5A6478.toInt(), R.string.swatch_slate),
)

/** The ARGB colors a user can give to things like task lists and budget categories. */
val SwatchColors: List<Int> = Swatches.map { it.argb }

fun SahlAccent.swatchArgb(): Int = Swatches[ordinal].argb

@StringRes
fun SahlAccent.labelRes(): Int = Swatches[ordinal].name

fun accentFromSwatchArgb(argb: Int): SahlAccent =
    SahlAccent.entries.getOrElse(Swatches.indexOfFirst { it.argb == argb }) { SahlAccent.TEAL }

/** The swatches as diamond tiles in a 4x2 grid; the selected one gets an outline in the text color. */
@Composable
fun SwatchPicker(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Swatches.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { swatch ->
                    SwatchTile(
                        color = Color(swatch.argb),
                        name = stringResource(swatch.name),
                        selected = swatch.argb == selected,
                        onClick = { onSelect(swatch.argb) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchTile(color: Color, name: String, selected: Boolean, onClick: () -> Unit) {
    val shape = CutCornerShape(50)
    val ring = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .then(if (selected) Modifier.border(2.dp, ring, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(if (selected) 24.dp else 30.dp)
                    .background(color, shape),
            )
        }
    }
}
