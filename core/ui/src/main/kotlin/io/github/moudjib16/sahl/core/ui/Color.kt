package io.github.moudjib16.sahl.core.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.pow

internal val Chalk = Color(0xFFF5F7FA)
internal val InkIndigo = Color(0xFF1E2A5A)
internal val ZelligeTeal = Color(0xFF12807A)
internal val Saffron = Color(0xFFE0A526)
// Saffron as text on chalk is only ~2.0:1; this deep ochre clears 4.5:1 while the bright saffron stays decorative.
internal val SaffronText = Color(0xFF8C6000)
private val ZelligeTealDeep = Color(0xFF0F766E)
private val Brick = Color(0xFFB23A3A)

private val Night = Color(0xFF0F1428)
private val NightSurface = Color(0xFF1A2142)
private val TealLight = Color(0xFF5CC8C0)
private val SaffronLight = Color(0xFFF0C14B)

internal val LightColors = lightColorScheme(
    primary = ZelligeTealDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9EBE7),
    onPrimaryContainer = Color(0xFF00302D),
    secondary = InkIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE1F4),
    onSecondaryContainer = InkIndigo,
    tertiary = SaffronText,
    onTertiary = Color(0xFF2A1E00),
    tertiaryContainer = Color(0xFFFBEBC4),
    onTertiaryContainer = Color(0xFF4A3500),
    error = Brick,
    onError = Color.White,
    errorContainer = Color(0xFFF8DAD7),
    onErrorContainer = Color(0xFF5C1414),
    background = Chalk,
    onBackground = Color(0xFF1A2340),
    surface = Chalk,
    onSurface = Color(0xFF1A2340),
    surfaceVariant = Color(0xFFE3E7EF),
    onSurfaceVariant = Color(0xFF4A5372),
    surfaceTint = ZelligeTeal,
    outline = Color(0xFF7A839C),
    outlineVariant = Color(0xFFC9CFDB),
    inverseSurface = InkIndigo,
    inverseOnSurface = Chalk,
    inversePrimary = TealLight,
    surfaceDim = Color(0xFFD6DBE3),
    surfaceBright = Chalk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFF2F6),
    surfaceContainer = Color(0xFFE9EDF2),
    surfaceContainerHigh = Color(0xFFE3E7EE),
    surfaceContainerHighest = Color(0xFFDDE2EA),
)

internal val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = Color(0xFF00332F),
    primaryContainer = Color(0xFF0B5E59),
    onPrimaryContainer = Color(0xFFC9F2EE),
    secondary = Color(0xFFB8C2EC),
    onSecondary = InkIndigo,
    secondaryContainer = Color(0xFF2E3A6E),
    onSecondaryContainer = Color(0xFFDDE1F4),
    tertiary = SaffronLight,
    onTertiary = Color(0xFF3A2900),
    tertiaryContainer = Color(0xFF5A4300),
    onTertiaryContainer = Color(0xFFFBE6B0),
    error = Color(0xFFF2938B),
    onError = Color(0xFF5C1414),
    errorContainer = Color(0xFF8A2A2A),
    onErrorContainer = Color(0xFFF8DAD7),
    background = Night,
    onBackground = Color(0xFFE4E8F5),
    surface = Night,
    onSurface = Color(0xFFE4E8F5),
    surfaceVariant = Color(0xFF2A335C),
    onSurfaceVariant = Color(0xFFA9B1CC),
    surfaceTint = TealLight,
    outline = Color(0xFF737C99),
    outlineVariant = Color(0xFF343D63),
    inverseSurface = Color(0xFFE4E8F5),
    inverseOnSurface = NightSurface,
    inversePrimary = ZelligeTeal,
    surfaceDim = Night,
    surfaceBright = Color(0xFF2F3863),
    surfaceContainerLowest = Color(0xFF0A0E1E),
    surfaceContainerLow = Color(0xFF141A33),
    surfaceContainer = NightSurface,
    surfaceContainerHigh = Color(0xFF222A4F),
    surfaceContainerHighest = Color(0xFF2A335C),
)

/**
 * The palette a home-screen widget paints with. Glance has no MaterialTheme, so the app module
 * hands it these colors; wallpaper colors are never used on a widget.
 */
fun sahlWidgetColors(dark: Boolean, amoled: Boolean): ColorScheme = when {
    !dark -> LightColors
    amoled -> DarkColors.toAmoled()
    else -> DarkColors
}

internal fun contrastRatio(first: Color, second: Color): Double {
    fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }
    val lighter = maxOf(luminance(first), luminance(second))
    val darker = minOf(luminance(first), luminance(second))
    return (lighter + 0.05) / (darker + 0.05)
}

// Pure black backgrounds switch pixels off on OLED screens; raised surfaces keep a hint of indigo.
internal fun ColorScheme.toAmoled() = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF07090F),
    surfaceContainer = Color(0xFF0D1122),
    surfaceContainerHigh = Color(0xFF141A30),
    surfaceContainerHighest = Color(0xFF1B2240),
    surfaceBright = Color(0xFF22294A),
    inverseOnSurface = Color.Black,
)
