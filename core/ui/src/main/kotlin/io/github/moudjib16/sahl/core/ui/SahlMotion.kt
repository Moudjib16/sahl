package io.github.moudjib16.sahl.core.ui

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

object SahlMotion {
    const val ShortMillis = 150
    const val MediumMillis = 250
    const val LongMillis = 400
    const val ProgressMillis = 600
    const val DrawMillis = 1200

    val Easing = androidx.compose.animation.core.FastOutSlowInEasing

    fun isReducedMotion(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

    fun <T> short(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = ShortMillis, easing = Easing)

    fun <T> medium(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = MediumMillis, easing = Easing)

    fun <T> long(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = LongMillis, easing = Easing)

    fun <T> progress(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = ProgressMillis, easing = Easing)

    fun <T> draw(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = DrawMillis, easing = Easing)

    // Overshoot reads as a small pop when a star fills.
    val popSpring: FiniteAnimationSpec<Float> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)

    fun expandEnter(reduced: Boolean = false): EnterTransition =
        if (reduced) fadeIn(animationSpec = snap()) else fadeIn(animationSpec = medium()) + expandVertically(animationSpec = medium())

    fun expandExit(reduced: Boolean = false): ExitTransition =
        if (reduced) fadeOut(animationSpec = snap()) else fadeOut(animationSpec = medium()) + shrinkVertically(animationSpec = medium())
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        SahlMotion.isReducedMotion(scale)
    }
}

@Composable
fun animateChevron(expanded: Boolean): State<Float> {
    val reduced = rememberReducedMotion()
    return animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = SahlMotion.medium<Float>(reduced),
        label = "chevron",
    )
}
