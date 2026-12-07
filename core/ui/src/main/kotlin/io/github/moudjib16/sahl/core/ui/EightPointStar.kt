package io.github.moudjib16.sahl.core.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Inner radius where the edges of two overlapping squares cross: cos(45°) / cos(22.5°).
private const val INNER_RATIO = 0.7654f

/** The eight-point star (khatam) of Maghrebi tilework, with one point facing up. */
fun eightPointStarPath(center: Offset, radius: Float, rotationDegrees: Float = 0f): Path = Path().apply {
    for (i in 0 until 16) {
        val r = if (i % 2 == 0) radius else radius * INNER_RATIO
        val angle = (i * 22.5f + rotationDegrees - 90f) * PI.toFloat() / 180f
        val x = center.x + r * cos(angle)
        val y = center.y + r * sin(angle)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
