package io.github.moudjib16.sahl.core.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun alexandria(weight: FontWeight) = Font(
    R.font.alexandria,
    weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Alexandria = FontFamily(
    alexandria(FontWeight.Normal),
    alexandria(FontWeight.Medium),
    alexandria(FontWeight.SemiBold),
)

private val PlexSansArabic = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
)

private fun TextStyle.display(weight: FontWeight) =
    copy(fontFamily = Alexandria, fontWeight = weight)

private fun TextStyle.text(weight: FontWeight = FontWeight.Normal) =
    copy(fontFamily = PlexSansArabic, fontWeight = weight)

internal val SahlTypography = Typography().run {
    copy(
        displayLarge = displayLarge.display(FontWeight.SemiBold).copy(letterSpacing = (-0.5).sp),
        displayMedium = displayMedium.display(FontWeight.SemiBold).copy(letterSpacing = (-0.25).sp),
        displaySmall = displaySmall.display(FontWeight.SemiBold),
        headlineLarge = headlineLarge.display(FontWeight.SemiBold),
        headlineMedium = headlineMedium.display(FontWeight.Medium),
        headlineSmall = headlineSmall.display(FontWeight.Medium),
        titleLarge = titleLarge.display(FontWeight.Medium),
        titleMedium = titleMedium.text(FontWeight.SemiBold),
        titleSmall = titleSmall.text(FontWeight.SemiBold),
        bodyLarge = bodyLarge.text(),
        bodyMedium = bodyMedium.text(),
        bodySmall = bodySmall.text(),
        labelLarge = labelLarge.text(FontWeight.Medium),
        labelMedium = labelMedium.text(FontWeight.Medium),
        labelSmall = labelSmall.text(FontWeight.Medium),
    )
}
