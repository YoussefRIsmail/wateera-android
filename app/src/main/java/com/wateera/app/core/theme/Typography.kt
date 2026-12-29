package com.wateera.app.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

// Mandatory Arabic clipping fix (no cropped ascenders/descenders in mixed Arabic/English)
private val SafeLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
    mode = LineHeightStyle.Mode.Minimum
)

private val SafePlatformStyle = PlatformTextStyle(includeFontPadding = false)

fun wateeraTypography(
    arabicFont: ArabicFontPreset = ArabicFontPreset.IBM_PLEX_ARABIC,
    englishFont: EnglishFontPreset = EnglishFontPreset.PLUS_JAKARTA_SANS,
    isEnglish: Boolean = false,
    scale: Float = 1f
): Typography {
    val family = if (isEnglish) WateeraFonts.fontFamily(englishFont) else WateeraFonts.fontFamily(arabicFont)
    // Always enforce 0.sp letter spacing for Arabic scripts so cursive shaping is never broken.
    val bodyTracking = if (isEnglish) (-0.1).sp else 0.sp
    val displayTracking = if (isEnglish) (-0.4).sp else 0.sp

    fun style(size: Float, ratio: Float, weight: FontWeight, isDisplay: Boolean = false) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = (size * scale).sp,
        lineHeight = (size * ratio * scale).sp,
        letterSpacing = if (isDisplay) displayTracking else bodyTracking,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = SafeLineHeightStyle
    )

    return Typography(
        displaySmall = style(30f, 1.32f, FontWeight.Bold, isDisplay = true),
        headlineLarge = style(26f, 1.32f, FontWeight.Bold, isDisplay = true),
        headlineMedium = style(22f, 1.34f, FontWeight.Bold, isDisplay = true),
        headlineSmall = style(19f, 1.36f, FontWeight.SemiBold, isDisplay = true),
        titleLarge = style(18f, 1.40f, FontWeight.SemiBold),
        titleMedium = style(16f, 1.44f, FontWeight.Medium),
        titleSmall = style(14f, 1.46f, FontWeight.Medium),
        bodyLarge = style(15f, 1.50f, FontWeight.Normal),
        bodyMedium = style(14f, 1.50f, FontWeight.Normal),
        bodySmall = style(12f, 1.50f, FontWeight.Normal),
        labelLarge = style(14f, 1.38f, FontWeight.SemiBold),
        labelMedium = style(12f, 1.38f, FontWeight.Medium),
        labelSmall = style(11f, 1.38f, FontWeight.Medium)
    )
}
