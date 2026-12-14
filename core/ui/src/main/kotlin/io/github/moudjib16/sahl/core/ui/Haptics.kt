package io.github.moudjib16.sahl.core.ui

import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.flow.distinctUntilChanged

object SahlHaptics {
    fun segmentTick(haptics: HapticFeedback) =
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)

    fun confirm(haptics: HapticFeedback) =
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)

    fun keyboardTap(haptics: HapticFeedback) =
        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)

    fun gestureThreshold(haptics: HapticFeedback) =
        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
}

@Composable
fun rememberSahlHaptics(): HapticFeedback = LocalHapticFeedback.current

fun HapticFeedback.segmentTick() = SahlHaptics.segmentTick(this)

fun HapticFeedback.confirm() = SahlHaptics.confirm(this)

private class BeyondHolder {
    var beyond = false
}

/** Fires once when a swipe crosses its dismiss threshold, so the delete/complete is felt before release. */
@Composable
fun SwipeDismissThresholdHaptics(state: SwipeToDismissBoxState) {
    val haptics = LocalHapticFeedback.current
    // A plain holder, not snapshot state: writing snapshot state from the collector disturbed the
    // swipe box's own settle animation back to its resting position.
    val holder = remember(state) { BeyondHolder() }
    LaunchedEffect(state) {
        snapshotFlow { state.targetValue != SwipeToDismissBoxValue.Settled }.distinctUntilChanged().collect { beyond ->
            if (beyond && !holder.beyond) {
                SahlHaptics.gestureThreshold(haptics)
            }
            holder.beyond = beyond
        }
    }
}
