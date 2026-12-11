package io.github.moudjib16.sahl.core.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath

private const val ADAPTIVE_ICON_SIZE_DP = 108f
private const val ADAPTIVE_FOREGROUND_DP = 44f

/**
 * Renders [this] vector icon onto a 108dp-proportioned bitmap so launcher shortcuts use the same
 * `SahlIcons` glyphs inside the adaptive icon safe zone.
 */
fun ImageVector.toAdaptiveShortcutBitmap(
    density: Float,
    backgroundArgb: Int = InkIndigo.toArgb(),
    foregroundArgb: Int = Chalk.toArgb(),
): Bitmap {
    val sizePx = (ADAPTIVE_ICON_SIZE_DP * density).toInt().coerceAtLeast(108)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(backgroundArgb)

    val glyphPx = ADAPTIVE_FOREGROUND_DP * density
    val insetX = (sizePx - glyphPx) / 2f
    val insetY = (sizePx - glyphPx) / 2f
    val matrix = Matrix().apply {
        setScale(glyphPx / viewportWidth, glyphPx / viewportHeight)
        postTranslate(insetX, insetY)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foregroundArgb
        style = Paint.Style.FILL
    }

    fun drawGroup(group: VectorGroup) {
        for (node in group) {
            when (node) {
                is VectorGroup -> drawGroup(node)
                is VectorPath -> {
                    val path = android.graphics.Path().apply {
                        set(node.pathData.toPath(Path()).asAndroidPath())
                        fillType = if (node.pathFillType == PathFillType.EvenOdd) {
                            android.graphics.Path.FillType.EVEN_ODD
                        } else {
                            android.graphics.Path.FillType.WINDING
                        }
                        transform(matrix)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
    }

    drawGroup(root)
    return bitmap
}
