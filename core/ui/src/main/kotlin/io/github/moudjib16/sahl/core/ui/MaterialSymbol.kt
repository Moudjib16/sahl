package io.github.moudjib16.sahl.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Builds a 24dp icon from Material Symbols path data (960 × 960 viewport, Apache 2.0).
 * [autoMirror] flips directional icons in right-to-left layouts.
 */
fun materialSymbol(name: String, pathData: String, autoMirror: Boolean = false): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
        autoMirror = autoMirror,
    ).addPath(addPathNodes(pathData), fill = SolidColor(Color.Black)).build()
