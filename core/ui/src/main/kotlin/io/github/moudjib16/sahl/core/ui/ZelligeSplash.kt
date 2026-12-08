package io.github.moudjib16.sahl.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/** The opening screen: سهل on indigo, ringed by zellige tiles that spread out from the middle. */
@Composable
fun ZelligeSplash(modifier: Modifier = Modifier) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InkIndigo)
            // An empty pointer handler still wins the hit test, so taps don't reach the app underneath.
            .pointerInput(Unit) {}
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawZellige(reveal.value) }
        Text(
            text = stringResource(R.string.splash_wordmark),
            color = Chalk,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp, lineHeight = 120.sp),
            modifier = Modifier.graphicsLayer {
                alpha = reveal.value
                translationY = (1f - reveal.value) * 12.dp.toPx()
            },
        )
    }
}

private fun DrawScope.drawZellige(reveal: Float) {
    val pitch = 64.dp.toPx()
    val starRadius = pitch * 0.42f
    // Tiles stay out of this circle so the word sits on plain indigo.
    val clearRadius = 128.dp.toPx()
    val front = reveal * (center.getDistance() + pitch)
    val columns = ceil(size.width / 2 / pitch).toInt() + 1
    val rows = ceil(size.height / 2 / pitch).toInt() + 1
    val outline = Stroke(width = 1.5.dp.toPx())
    for (row in -rows..rows) {
        for (column in -columns..columns) {
            val star = center + Offset(column * pitch, row * pitch)
            val distance = (star - center).getDistance()
            val alpha = ((front - distance) / pitch).coerceIn(0f, 1f) *
                ((distance - clearRadius) / pitch).coerceIn(0f, 1f)
            if (alpha == 0f) continue
            // The filled stars repeat the launcher icon: teal, an indigo ring, a saffron heart.
            if ((row + column) % 2 == 0) {
                drawPath(eightPointStarPath(star, starRadius), ZelligeTeal, alpha)
                drawPath(eightPointStarPath(star, starRadius * 0.47f), InkIndigo, alpha)
                drawPath(eightPointStarPath(star, starRadius * 0.33f), Saffron, alpha)
            } else {
                drawPath(eightPointStarPath(star, starRadius, rotationDegrees = 22.5f), Saffron, alpha, outline)
            }
            drawPath(diamondPath(star + Offset(pitch / 2, pitch / 2), pitch * 0.12f), Chalk, alpha * 0.8f)
        }
    }
}

private fun diamondPath(center: Offset, radius: Float) = Path().apply {
    moveTo(center.x, center.y - radius)
    lineTo(center.x + radius, center.y)
    lineTo(center.x, center.y + radius)
    lineTo(center.x - radius, center.y)
    close()
}

@Preview
@Composable
private fun ZelligeSplashPreview() {
    SahlTheme { ZelligeSplash() }
}
