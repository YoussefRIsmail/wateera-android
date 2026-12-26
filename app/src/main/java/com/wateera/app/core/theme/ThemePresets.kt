package com.wateera.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Returns a high-contrast foreground color (WCAG AA+ >= 4.5:1) for any background color.
 */
fun Color.contrastingOnColor(): Color =
    if (luminance() > 0.179f) Color(0xFF0E1416) else Color(0xFFF8FAFC)

/**
 * Computes WCAG 2.1 contrast ratio between two opaque colors (1.0 to 21.0).
 */
fun contrastRatio(fg: Color, bg: Color): Float {
    val l1 = maxOf(fg.luminance(), bg.luminance())
    val l2 = minOf(fg.luminance(), bg.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

data class WateeraThemePreset(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val isGlassStyle: Boolean = false
) {
    fun toColorScheme(dark: Boolean, amoled: Boolean): ColorScheme = if (dark || amoled) {
        val bg = if (amoled) Color.Black else darkBackground
        val surf = if (amoled) Color.Black else darkSurface
        val surfLow = if (amoled) Color(0xFF0A0A0A) else darkSurface
        val surfContainer = if (amoled) Color(0xFF101010) else darkSurface.lighten(0.06f)
        val surfHigh = if (amoled) Color(0xFF161616) else darkSurface.lighten(0.10f)
        val surfHighest = if (amoled) Color(0xFF1E1E1E) else surfHigh.lighten(0.04f)
        val darkPrimary = primary.lighten(0.28f)
        val darkSecondary = secondary.lighten(0.24f)
        val darkPrimaryContainer = primary.darken(0.30f)
        val darkSecondaryContainer = secondary.darken(0.30f)
        val darkError = Color(0xFFF87171)
        val darkErrorContainer = Color(0xFF7F1D1D)
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = darkPrimary.contrastingOnColor(),
            primaryContainer = darkPrimaryContainer,
            onPrimaryContainer = darkPrimaryContainer.contrastingOnColor(),
            secondary = darkSecondary,
            onSecondary = darkSecondary.contrastingOnColor(),
            secondaryContainer = darkSecondaryContainer,
            onSecondaryContainer = darkSecondaryContainer.contrastingOnColor(),
            tertiary = tertiary.lighten(0.16f),
            onTertiary = tertiary.lighten(0.16f).contrastingOnColor(),
            error = darkError,
            onError = darkError.contrastingOnColor(),
            errorContainer = darkErrorContainer,
            onErrorContainer = Color(0xFFFEE2E2),
            background = bg,
            onBackground = Color(0xFFF1F5F9),
            surface = surf,
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = surfHigh,
            onSurfaceVariant = Color(0xFFC2CBD6),
            surfaceContainerLowest = bg,
            surfaceContainerLow = surfLow,
            surfaceContainer = surfContainer,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHighest,
            outline = Color(0xFF475569),
            outlineVariant = Color(0xFF283241)
        )
    } else {
        val lightPrimaryContainer = primary.lighten(0.76f)
        val lightSecondaryContainer = secondary.lighten(0.76f)
        val lightError = Color(0xFFDC2626)
        val lightErrorContainer = Color(0xFFFEE2E2)
        lightColorScheme(
            primary = primary,
            onPrimary = primary.contrastingOnColor(),
            primaryContainer = lightPrimaryContainer,
            onPrimaryContainer = lightPrimaryContainer.contrastingOnColor(),
            secondary = secondary,
            onSecondary = secondary.contrastingOnColor(),
            secondaryContainer = lightSecondaryContainer,
            onSecondaryContainer = lightSecondaryContainer.contrastingOnColor(),
            tertiary = tertiary,
            onTertiary = tertiary.contrastingOnColor(),
            error = lightError,
            onError = lightError.contrastingOnColor(),
            errorContainer = lightErrorContainer,
            onErrorContainer = Color(0xFF7F1D1D),
            background = lightBackground,
            onBackground = Color(0xFF141C24),
            surface = Color.White,
            onSurface = Color(0xFF141C24),
            surfaceVariant = lightBackground.darken(0.03f),
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lightBackground.lighten(0.02f),
            surfaceContainer = lightBackground.darken(0.02f),
            surfaceContainerHigh = lightBackground.darken(0.04f),
            surfaceContainerHighest = lightBackground.darken(0.06f),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0)
        )
    }
}

private fun Color.lighten(factor: Float): Color = Color(
    red = (red + (1f - red) * factor).coerceIn(0f, 1f),
    green = (green + (1f - green) * factor).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * factor).coerceIn(0f, 1f),
    alpha = alpha
)

private fun Color.darken(factor: Float): Color = Color(
    red = (red * (1f - factor)).coerceIn(0f, 1f),
    green = (green * (1f - factor)).coerceIn(0f, 1f),
    blue = (blue * (1f - factor)).coerceIn(0f, 1f),
    alpha = alpha
)

object ThemePresets {
    val all: List<WateeraThemePreset> = listOf(
        WateeraThemePreset("wateera_classic", "وتيرة كلاسيك", "Wateera Classic", Color(0xFF0F4C5C), Color(0xFF2A9D8F), Color(0xFFE9C46A), Color(0xFFF5F6F3), Color(0xFFFAFBF9), Color(0xFF0E171A), Color(0xFF162328)),
        WateeraThemePreset("amoled_midnight", "منتصف الليل", "AMOLED Midnight", Color(0xFF059669), Color(0xFF0891B2), Color(0xFFD97706), Color(0xFFF2F6F5), Color(0xFFF9FBFA), Color(0xFF000000), Color(0xFF0D1114)),
        WateeraThemePreset("liquid_glass", "زجاج سائل", "Liquid Glass", Color(0xFF2563EB), Color(0xFF0284C7), Color(0xFF6366F1), Color(0xFFF2F6FC), Color(0xFFFAFCFF), Color(0xFF0A101E), Color(0xFF121B30), isGlassStyle = true),
        WateeraThemePreset("claymorphism", "كلايمورفيزم", "Claymorphism", Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFFD97706), Color(0xFFF6F3FC), Color(0xFFFCFAFF), Color(0xFF140F20), Color(0xFF1F1830)),
        WateeraThemePreset("soft_ui", "ناعم هادي", "Soft UI", Color(0xFF2563EB), Color(0xFF4F46E5), Color(0xFF0D9488), Color(0xFFF1F5F9), Color(0xFFF8FAFC), Color(0xFF12151C), Color(0xFF1B202B)),
        WateeraThemePreset("rose_pine", "روز باين", "Rosé Pine", Color(0xFF6E578A), Color(0xFF3F7782), Color(0xFFC06561), Color(0xFFFAF4ED), Color(0xFFFFFAF3), Color(0xFF191724), Color(0xFF1F1D2E)),
        WateeraThemePreset("fluent_mica", "فلونت مايكا", "Fluent Mica", Color(0xFF0067C0), Color(0xFF0F7B0F), Color(0xFF7348AD), Color(0xFFF4F4F5), Color(0xFFFAFAFA), Color(0xFF18181B), Color(0xFF232327)),
        WateeraThemePreset("night_sky", "سماء الليل", "Night Sky", Color(0xFF3730A3), Color(0xFFB45309), Color(0xFF3B82F6), Color(0xFFF3F4FA), Color(0xFFFAFAFE), Color(0xFF0B0E1A), Color(0xFF14192E)),
        WateeraThemePreset("quiet_desk", "مكتب هادي", "Quiet Desk", Color(0xFF6B4F3B), Color(0xFF7C5E44), Color(0xFFA8764B), Color(0xFFF6F2EA), Color(0xFFFCF9F4), Color(0xFF191410), Color(0xFF241D17)),
        WateeraThemePreset("serenity", "سكينة", "Serenity", Color(0xFF2E6B55), Color(0xFF4A8571), Color(0xFF5A7F74), Color(0xFFF2F6F4), Color(0xFFF9FBFA), Color(0xFF101815), Color(0xFF182420)),
        WateeraThemePreset("breathe", "تَنَفّس", "Breathe", Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFFF1F8FD), Color(0xFFF9FCFF), Color(0xFF0B1520), Color(0xFF132232)),
        WateeraThemePreset("violet_morning", "صباح بنفسجي", "Violet Morning", Color(0xFF6D28D9), Color(0xFFC2410C), Color(0xFF9333EA), Color(0xFFFAF5FF), Color(0xFFFDFAFF), Color(0xFF150F1E), Color(0xFF21172E)),
        WateeraThemePreset("blank_page", "صفحة بيضا", "Blank Page", Color(0xFF18181B), Color(0xFF52525B), Color(0xFF71717A), Color(0xFFF8F8F9), Color(0xFFFCFCFD), Color(0xFF09090B), Color(0xFF18181B)),
        WateeraThemePreset("priorities", "الأولويات", "Priorities", Color(0xFFDC2626), Color(0xFFB45309), Color(0xFF15803D), Color(0xFFFAF6F6), Color(0xFFFFFCFC), Color(0xFF181212), Color(0xFF241B1B)),
        WateeraThemePreset("candy", "باستيل لطيف", "Candy", Color(0xFFBE185D), Color(0xFF7C3AED), Color(0xFF0891B2), Color(0xFFFFF5F8), Color(0xFFFFFAFC), Color(0xFF1A1018), Color(0xFF261724)),
        WateeraThemePreset("timeline_focus", "تركيز زمني", "Timeline Focus", Color(0xFF334155), Color(0xFFB45309), Color(0xFF0F766E), Color(0xFFF4F6F9), Color(0xFFFAFBFD), Color(0xFF0F172A), Color(0xFF1E293B))
    )

    fun byId(id: String): WateeraThemePreset = all.firstOrNull { it.id == id } ?: all.first()
}
