package io.github.moudjib16.sahl.core.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastAndMotionTest {
    @Test
    fun `light text colors clear 4_5 on their surfaces`() {
        val textPairs = listOf(
            LightColors.onBackground to LightColors.background,
            LightColors.onSurface to LightColors.surface,
            LightColors.onSurface to LightColors.surfaceContainer,
            LightColors.onSurfaceVariant to LightColors.surfaceVariant,
            LightColors.onSurfaceVariant to LightColors.surfaceContainer,
            LightColors.primary to LightColors.background,
            LightColors.primary to LightColors.surfaceContainer,
            LightColors.tertiary to LightColors.background,
            LightColors.tertiary to LightColors.surfaceContainer,
            LightColors.tertiary to LightColors.surface,
            LightColors.error to LightColors.background,
            LightColors.onPrimaryContainer to LightColors.primaryContainer,
            LightColors.onTertiaryContainer to LightColors.tertiaryContainer,
            LightColors.onErrorContainer to LightColors.errorContainer,
        )
        textPairs.forEach { (fg, bg) ->
            assertTrue("$fg on $bg = ${contrastRatio(fg, bg)}", contrastRatio(fg, bg) >= 4.5)
        }
    }

    @Test
    fun `dark and amoled text colors clear 4_5`() {
        for (scheme in listOf(DarkColors, DarkColors.toAmoled())) {
            val pairs = listOf(
                scheme.onBackground to scheme.background,
                scheme.onSurface to scheme.surface,
                scheme.onSurface to scheme.surfaceContainer,
                scheme.onSurfaceVariant to scheme.surfaceContainer,
                scheme.primary to scheme.background,
                scheme.tertiary to scheme.background,
                scheme.tertiary to scheme.surfaceContainer,
                scheme.error to scheme.background,
                scheme.onPrimary to scheme.primary,
                scheme.onSecondary to scheme.secondary,
                scheme.onTertiary to scheme.tertiary,
            )
            pairs.forEach { (fg, bg) ->
                assertTrue("$fg on $bg = ${contrastRatio(fg, bg)}", contrastRatio(fg, bg) >= 4.5)
            }
            assertTrue(contrastRatio(scheme.outline, scheme.background) >= 3.0)
        }
    }

    @Test
    fun `light outline clears 3_0 for meaningful borders`() {
        assertTrue(contrastRatio(LightColors.outline, LightColors.background) >= 3.0)
    }

    @Test
    fun `all accent colors clear 4_5 in light, dark and amoled`() {
        for (accent in SahlAccent.entries) {
            val light = lightColors(accent)
            val lightPairs = listOf(
                light.primary to light.background,
                light.primary to light.surfaceContainer,
                light.onPrimary to light.primary,
                light.onPrimaryContainer to light.primaryContainer,
            )
            lightPairs.forEach { (fg, bg) ->
                assertTrue("$accent light $fg on $bg = ${contrastRatio(fg, bg)}", contrastRatio(fg, bg) >= 4.5)
            }
            for (dark in listOf(darkColors(accent), darkColors(accent).toAmoled())) {
                val darkPairs = listOf(
                    dark.primary to dark.background,
                    dark.primary to dark.surfaceContainer,
                    dark.onPrimary to dark.primary,
                    dark.onPrimaryContainer to dark.primaryContainer,
                )
                darkPairs.forEach { (fg, bg) ->
                    assertTrue("$accent dark $fg on $bg = ${contrastRatio(fg, bg)}", contrastRatio(fg, bg) >= 4.5)
                }
            }
        }
    }

    @Test
    fun `contrast ratio is symmetric and black on white is 21`() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 0.1)
        assertEquals(
            contrastRatio(Color.Black, Color.White),
            contrastRatio(Color.White, Color.Black),
            0.001,
        )
    }

    @Test
    fun `reduced motion is exactly a zero animator scale`() {
        assertTrue(SahlMotion.isReducedMotion(0f))
        assertTrue(!SahlMotion.isReducedMotion(1f))
        assertTrue(!SahlMotion.isReducedMotion(0.5f))
    }
}
