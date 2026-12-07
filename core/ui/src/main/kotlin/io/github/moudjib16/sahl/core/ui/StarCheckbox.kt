package io.github.moudjib16.sahl.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * A checkbox drawn as the eight-point star: an outline when unchecked, and a filled star
 * with a check that springs in when checked.
 */
@Composable
fun StarCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    // A bouncy spring overshoots past 1, which reads as a small pop when the star fills.
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "starCheckbox",
    )
    val outlineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val checkColor = MaterialTheme.colorScheme.onPrimary
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            interactionSource = null,
            indication = ripple(bounded = false, radius = 20.dp),
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }
    Canvas(
        modifier
            .minimumInteractiveComponentSize()
            .then(toggle)
            .padding(2.dp)
            .size(24.dp),
    ) {
        val strokeWidth = 1.5.dp.toPx()
        val radius = size.minDimension / 2 - strokeWidth
        // The star has eight-fold symmetry, so a 45° turn ends on the same shape it started from.
        val rotation = 45f * progress
        val fill = progress.coerceIn(0f, 1f)
        if (fill < 1f) {
            drawPath(
                eightPointStarPath(center, radius, rotation),
                outlineColor.copy(alpha = 1f - fill),
                style = Stroke(strokeWidth, join = StrokeJoin.Round),
            )
        }
        if (progress > 0f) {
            scale(progress, pivot = center) {
                drawPath(eightPointStarPath(center, radius, rotation), color)
                val check = Path().apply {
                    moveTo(center.x - radius * 0.38f, center.y + radius * 0.02f)
                    lineTo(center.x - radius * 0.1f, center.y + radius * 0.3f)
                    lineTo(center.x + radius * 0.4f, center.y - radius * 0.25f)
                }
                drawPath(check, checkColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Preview
@Composable
private fun StarCheckboxPreview() {
    SahlTheme {
        Row {
            StarCheckbox(checked = false, onCheckedChange = {})
            StarCheckbox(checked = true, onCheckedChange = {})
        }
    }
}
