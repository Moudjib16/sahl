package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import io.github.moudjib16.sahl.feature.todo.R

internal fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }

/** Dragging is out of reach for screen readers, so the handle also offers Move up and Move down. */
@Composable
internal fun Modifier.reorderSemantics(label: String, index: Int, count: Int, onMove: (from: Int, to: Int) -> Unit): Modifier {
    val description = stringResource(R.string.todo_reorder, label)
    val moveUp = stringResource(R.string.todo_move_up)
    val moveDown = stringResource(R.string.todo_move_down)
    return semantics {
        contentDescription = description
        customActions = listOfNotNull(
            CustomAccessibilityAction(moveUp) { onMove(index, index - 1); true }.takeIf { index > 0 },
            CustomAccessibilityAction(moveDown) { onMove(index, index + 1); true }.takeIf { index < count - 1 },
        )
    }
}
