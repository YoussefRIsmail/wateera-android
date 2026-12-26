package com.wateera.app.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.wateera.app.R
import com.wateera.app.core.preferences.WateeraFont

private val CairoFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold)
)

private val TajawalFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.SemiBold),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

private val IbmPlexFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

// Mandatory 2026 Arabic clipping fix (no cropped ascenders/descenders in mixed Arabic/English)
private val SafeLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
    mode = LineHeightStyle.Mode.Minimum
)

private val SafePlatformStyle = PlatformTextStyle(includeFontPadding = false)

fun wateeraTypography(font: WateeraFont, scale: Float = 1f): Typography {
    val family = when (font) {
        WateeraFont.CAIRO -> CairoFamily
        WateeraFont.TAJAWAL -> TajawalFamily
        WateeraFont.IBM_PLEX -> IbmPlexFamily
    }
    fun style(size: Float, lineHeight: Float, weight: FontWeight) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = (size * scale).sp,
        lineHeight = (lineHeight * scale).sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = SafeLineHeightStyle
    )

    return Typography(
        displaySmall = style(30f, 40f, FontWeight.Bold),
        headlineLarge = style(26f, 36f, FontWeight.Bold),
        headlineMedium = style(22f, 32f, FontWeight.Bold),
        headlineSmall = style(19f, 28f, FontWeight.SemiBold),
        titleLarge = style(18f, 27f, FontWeight.SemiBold),
        titleMedium = style(16f, 25f, FontWeight.Medium),
        titleSmall = style(14f, 22f, FontWeight.Medium),
        bodyLarge = style(15f, 24f, FontWeight.Normal),
        bodyMedium = style(14f, 22f, FontWeight.Normal),
        bodySmall = style(12f, 19f, FontWeight.Normal),
        labelLarge = style(14f, 20f, FontWeight.SemiBold),
        labelMedium = style(12f, 17f, FontWeight.Medium),
        labelSmall = style(11f, 15f, FontWeight.Medium)
    )
}
