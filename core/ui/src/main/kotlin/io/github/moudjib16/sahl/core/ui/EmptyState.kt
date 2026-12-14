package io.github.moudjib16.sahl.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StarMotif(Modifier.size(96.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) action()
    }
}

/** A line-drawn star that draws itself in once when it enters the screen. */
@Composable
private fun StarMotif(modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            progress.animateTo(1f, SahlMotion.draw<Float>())
        } else {
            progress.snapTo(1f)
        }
    }
    val outerColor = MaterialTheme.colorScheme.primary
    val innerColor = MaterialTheme.colorScheme.tertiary
    Canvas(modifier) {
        val stroke = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
        val radius = size.minDimension / 2 - stroke.width
        drawPartial(eightPointStarPath(center, radius), progress.value, outerColor, stroke)
        drawPartial(eightPointStarPath(center, radius * 0.45f, rotationDegrees = 22.5f), progress.value, innerColor, stroke)
    }
}

private fun DrawScope.drawPartial(path: Path, fraction: Float, color: Color, stroke: Stroke) {
    val measure = PathMeasure().apply { setPath(path, forceClosed = true) }
    val segment = Path()
    measure.getSegment(0f, measure.length * fraction, segment, startWithMoveTo = true)
    drawPath(segment, color, style = stroke)
}
