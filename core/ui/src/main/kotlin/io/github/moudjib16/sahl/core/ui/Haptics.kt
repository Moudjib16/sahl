package io.github.moudjib16.sahl.core.ui

import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.snapshotFlow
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

/** Fires once when a swipe crosses its dismiss threshold, so the delete/complete is felt before release. */
@Composable
fun SwipeDismissThresholdHaptics(state: SwipeToDismissBoxState) {
    val haptics = LocalHapticFeedback.current
    var wasBeyond by remember(state) { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.targetValue != SwipeToDismissBoxValue.Settled }.distinctUntilChanged().collect { beyond ->
            if (beyond && !wasBeyond) {
                SahlHaptics.gestureThreshold(haptics)
            }
            wasBeyond = beyond
        }
    }
}
