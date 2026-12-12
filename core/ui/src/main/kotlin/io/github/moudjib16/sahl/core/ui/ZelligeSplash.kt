package io.github.moudjib16.sahl.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

/**
 * The opening screen: zellige stars spin into place in a wave from the middle, and سهل is written
 * right to left behind a small saffron star, like a pen. The animation takes [SPLASH_ANIMATION_MILLIS];
 * with [animated] false the finished picture shows at once, and while it is null (the setting is
 * still loading) only the indigo background does.
 */
@Composable
fun ZelligeSplash(animated: Boolean?, modifier: Modifier = Modifier) {
    val reveal = remember { Animatable(0f) }
    val ink = remember { Animatable(0f) }
    LaunchedEffect(animated) {
        when (animated) {
            null -> Unit
            false -> {
                reveal.snapTo(1f)
                ink.snapTo(1f)
            }
            true -> {
                launch { reveal.animateTo(1f, tween(durationMillis = 1300, easing = FastOutSlowInEasing)) }
                // A steadier pace than the tiles, closer to a hand writing.
                ink.animateTo(1f, tween(durationMillis = 1200, delayMillis = 300, easing = EaseInOutSine))
            }
        }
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
        Spacer(Modifier.fillMaxSize().zelligeTiles { reveal.value })
        Text(
            text = stringResource(R.string.splash_wordmark),
            color = Chalk,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp, lineHeight = 120.sp),
            modifier = Modifier
                .writtenRightToLeft { ink.value }
                // The layer clips to its bounds, and Arabic glyphs reach past the text box, below most of all.
                .padding(horizontal = 24.dp, vertical = 40.dp),
        )
    }
}

/**
 * Reveals the content from its right edge with a soft ink edge and a star riding on it. The
 * offscreen layer lets the gradient mask only this text, not the tiles behind it.
 */
private fun Modifier.writtenRightToLeft(progress: () -> Float): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        val ink = progress()
        val feather = 32.dp.toPx()
        // Moves from just past the right edge (nothing shown) to the left edge (everything shown).
        val edge = (size.width + feather) * (1f - ink)
        drawContent()
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = edge - feather, endX = edge),
            blendMode = BlendMode.DstIn,
        )
        val penAlpha = min(ink / 0.1f, (1f - ink) / 0.2f).coerceIn(0f, 1f)
        if (penAlpha > 0f) {
            val pen = Offset((edge - feather / 2).coerceIn(0f, size.width), size.height * 0.6f)
            drawPath(eightPointStarPath(pen, 7.dp.toPx(), rotationDegrees = ink * 180f), Saffron, penAlpha)
        }
    }

/**
 * The star shapes are built once around the origin and moved into place per tile, so a frame
 * allocates nothing however many tiles the screen holds.
 */
private fun Modifier.zelligeTiles(reveal: () -> Float): Modifier = drawWithCache {
    val pitch = 64.dp.toPx()
    val starRadius = pitch * 0.42f
    // Tiles stay out of this circle so the word sits on plain indigo.
    val clearRadius = 128.dp.toPx()
    val columns = ceil(size.width / 2 / pitch).toInt() + 1
    val rows = ceil(size.height / 2 / pitch).toInt() + 1
    // The filled stars repeat the launcher icon: teal, an indigo ring, a saffron heart.
    val star = eightPointStarPath(Offset.Zero, starRadius)
    val ring = eightPointStarPath(Offset.Zero, starRadius * 0.47f)
    val heart = eightPointStarPath(Offset.Zero, starRadius * 0.33f)
    val outlined = eightPointStarPath(Offset.Zero, starRadius, rotationDegrees = 22.5f)
    val diamond = diamondPath(pitch * 0.12f)
    val outline = Stroke(width = 1.5.dp.toPx())
    onDrawBehind {
        val front = reveal() * (center.getDistance() + pitch)
        for (row in -rows..rows) {
            for (column in -columns..columns) {
                val tile = center + Offset(column * pitch, row * pitch)
                val distance = (tile - center).getDistance()
                // 0 before the wave reaches this tile, 1 once it has passed.
                val arrived = ((front - distance) / pitch).coerceIn(0f, 1f)
                val alpha = arrived * ((distance - clearRadius) / pitch).coerceIn(0f, 1f)
                if (alpha == 0f) continue
                val filled = (row + column) % 2 == 0
                val scale = 0.6f + 0.4f * arrived
                // Neighbours turn opposite ways, like interlocking tiles settling.
                val turn = (1f - arrived) * if (filled) 45f else -45f
                withTransform({
                    translate(tile.x, tile.y)
                    rotate(turn, pivot = Offset.Zero)
                    scale(scale, scale, pivot = Offset.Zero)
                }) {
                    if (filled) {
                        drawPath(star, ZelligeTeal, alpha)
                        drawPath(ring, InkIndigo, alpha)
                        // One pulse as the star lands.
                        val pulse = 1f + 0.35f * sin(arrived * PI.toFloat())
                        scale(pulse, pulse, pivot = Offset.Zero) { drawPath(heart, Saffron, alpha) }
                    } else {
                        drawPath(outlined, Saffron, alpha, outline)
                    }
                }
                translate(tile.x + pitch / 2, tile.y + pitch / 2) { drawPath(diamond, Chalk, alpha * 0.8f) }
            }
        }
    }
}

private fun diamondPath(radius: Float) = Path().apply {
    moveTo(0f, -radius)
    lineTo(radius, 0f)
    lineTo(0f, radius)
    lineTo(-radius, 0f)
    close()
}

/** How long the animated splash takes to finish drawing. */
const val SPLASH_ANIMATION_MILLIS = 1500L

@Preview
@Composable
private fun ZelligeSplashPreview() {
    SahlTheme { ZelligeSplash(animated = false) }
}
