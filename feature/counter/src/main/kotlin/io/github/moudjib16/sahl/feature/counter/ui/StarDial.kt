package io.github.moudjib16.sahl.feature.counter.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.core.ui.eightPointStarPath

/**
 * The eight-point star as a progress dial: [progress] (0 to 1) is traced clockwise from the top
 * point, and once [reached] the star turns a little and fills, as a completed task's star does.
 * With no target, pass null and the outline is simply drawn in full.
 */
@Composable
internal fun StarDial(
    progress: Float?,
    reached: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val traced by animateFloatAsState(progress ?: 1f, tween(durationMillis = 250), label = "starDialProgress")
    // A bouncy spring overshoots past 1, which reads as a small pop when the target is reached.
    val fill by animateFloatAsState(
        targetValue = if (reached) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "starDialFill",
    )
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val strokeWidth = 4.dp.toPx()
            val star = eightPointStarPath(center, size.minDimension / 2 - strokeWidth, rotationDegrees = 45f * fill)
            drawPath(star, color.copy(alpha = 0.24f * fill.coerceIn(0f, 1f)))
            drawPath(star, color.copy(alpha = 0.35f), style = Stroke(strokeWidth / 2, join = StrokeJoin.Round))
            if (traced > 0f) {
                val measure = PathMeasure().apply { setPath(star, forceClosed = true) }
                val segment = Path()
                measure.getSegment(0f, measure.length * traced.coerceIn(0f, 1f), segment)
                drawPath(segment, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        content()
    }
}
