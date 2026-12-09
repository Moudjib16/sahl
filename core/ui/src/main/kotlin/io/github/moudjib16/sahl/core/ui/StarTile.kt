package io.github.moudjib16.sahl.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

/** One star in a Home card's progress strip: an outline that fills when [filled]. */
@Composable
fun StarTile(filled: Boolean, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val fill by animateFloatAsState(if (filled) 1f else 0f, tween(durationMillis = 400), label = "starTile")
    val outline = MaterialTheme.colorScheme.outline
    Canvas(modifier.size(18.dp)) {
        val strokeWidth = 1.dp.toPx()
        val star = eightPointStarPath(center, size.minDimension / 2 - strokeWidth)
        drawPath(star, outline, style = Stroke(strokeWidth, join = StrokeJoin.Round))
        scale(fill, pivot = center) { drawPath(star, color) }
    }
}
