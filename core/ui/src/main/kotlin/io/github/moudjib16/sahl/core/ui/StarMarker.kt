package io.github.moudjib16.sahl.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** A small filled star in an item's own color, marking it in lists and on Home cards. */
@Composable
fun StarMarker(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(16.dp)) { drawPath(eightPointStarPath(center, size.minDimension / 2), color) }
}
