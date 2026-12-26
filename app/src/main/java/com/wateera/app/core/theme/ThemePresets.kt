package com.wateera.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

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
        val bg = if (amoled) Color(0xFF000000) else darkBackground
        val surf = if (amoled) Color(0xFF0C0D0F) else darkSurface
        val surfHigh = if (amoled) Color(0xFF16181C) else darkSurface.copy(alpha = 0.92f).compositeOverSafe(Color(0xFF23262E))
        darkColorScheme(
            primary = primary.lighten(0.18f),
            onPrimary = Color(0xFF0A1418),
            primaryContainer = primary.darken(0.32f),
            onPrimaryContainer = primary.lighten(0.75f),
            secondary = secondary.lighten(0.15f),
            onSecondary = Color(0xFF101317),
            secondaryContainer = secondary.darken(0.35f),
            onSecondaryContainer = secondary.lighten(0.75f),
            tertiary = tertiary.lighten(0.12f),
            background = bg,
            onBackground = Color(0xFFECEFF4),
            surface = surf,
            onSurface = Color(0xFFECEFF4),
            surfaceVariant = surfHigh,
            onSurfaceVariant = Color(0xFFB5BDC9),
            surfaceContainerLowest = bg,
            surfaceContainerLow = surf,
            surfaceContainer = surfHigh,
            surfaceContainerHigh = surfHigh.lighten(0.05f),
            surfaceContainerHighest = surfHigh.lighten(0.10f),
            outline = Color(0xFF39414E),
            outlineVariant = Color(0xFF232832)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.lighten(0.72f),
            onPrimaryContainer = primary.darken(0.42f),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.lighten(0.72f),
            onSecondaryContainer = secondary.darken(0.40f),
            tertiary = tertiary,
            background = lightBackground,
            onBackground = Color(0xFF182026),
            surface = lightSurface,
            onSurface = Color(0xFF182026),
            surfaceVariant = lightBackground.darken(0.04f),
            onSurfaceVariant = Color(0xFF4F5D6B),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lightSurface,
            surfaceContainer = lightBackground.darken(0.03f),
            surfaceContainerHigh = lightBackground.darken(0.06f),
            surfaceContainerHighest = lightBackground.darken(0.09f),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0)
        )
    }
}

private fun Color.lighten(factor: Float): Color = Color(
    red = red + (1f - red) * factor,
    green = green + (1f - green) * factor,
    blue = blue + (1f - blue) * factor,
    alpha = alpha
)

private fun Color.darken(factor: Float): Color = Color(
    red = red * (1f - factor),
    green = green * (1f - factor),
    blue = blue * (1f - factor),
    alpha = alpha
)

private fun Color.compositeOverSafe(other: Color): Color = Color(
    red = (red * alpha + other.red * (1f - alpha)).coerceIn(0f, 1f),
    green = (green * alpha + other.green * (1f - alpha)).coerceIn(0f, 1f),
    blue = (blue * alpha + other.blue * (1f - alpha)).coerceIn(0f, 1f),
    alpha = 1f
)

object ThemePresets {
    val all: List<WateeraThemePreset> = listOf(
        WateeraThemePreset("wateera_classic", "وتيرة كلاسيك", "Wateera Classic", Color(0xFF0F4C5C), Color(0xFF2A9D8F), Color(0xFFE9C46A), Color(0xFFF8F6F1), Color(0xFFFFFFFF), Color(0xFF0E171A), Color(0xFF162328)),
        WateeraThemePreset("amoled_midnight", "منتصف الليل", "AMOLED Midnight", Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFFF59E0B), Color(0xFFF1F5F4), Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF0D1114)),
        WateeraThemePreset("liquid_glass", "زجاج سائل", "Liquid Glass", Color(0xFF2563EB), Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFF0F6FF), Color(0xFFFFFFFF), Color(0xFF0A101E), Color(0xFF121B30), isGlassStyle = true),
        WateeraThemePreset("claymorphism", "كلايمورفيزم", "Claymorphism", Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFFF59E0B), Color(0xFFF6F2FF), Color(0xFFFFFFFF), Color(0xFF140F20), Color(0xFF1F1830)),
        WateeraThemePreset("soft_ui", "ناعم هادي", "Soft UI", Color(0xFF3B82F6), Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFEFF3F8), Color(0xFFF7F9FC), Color(0xFF12151C), Color(0xFF1B202B)),
        WateeraThemePreset("rose_pine", "روز باين", "Rosé Pine", Color(0xFF907AA9), Color(0xFF56949F), Color(0xFFD7827E), Color(0xFFFAF4ED), Color(0xFFFFFAF3), Color(0xFF191724), Color(0xFF1F1D2E)),
        WateeraThemePreset("fluent_mica", "فلونت مايكا", "Fluent Mica", Color(0xFF0067C0), Color(0xFF0F7B0F), Color(0xFF8764B8), Color(0xFFF3F3F3), Color(0xFFFFFFFF), Color(0xFF1C1C1C), Color(0xFF252525)),
        WateeraThemePreset("night_sky", "سماء الليل", "Night Sky", Color(0xFF3730A3), Color(0xFFD97706), Color(0xFF60A5FA), Color(0xFFF4F5FB), Color(0xFFFFFFFF), Color(0xFF0B0E1A), Color(0xFF14192E)),
        WateeraThemePreset("quiet_desk", "مكتب هادي", "Quiet Desk", Color(0xFF6B4F3B), Color(0xFF8A6A4F), Color(0xFFC18C5D), Color(0xFFF6F1E7), Color(0xFFFDFBF6), Color(0xFF191410), Color(0xFF241D17)),
        WateeraThemePreset("serenity", "سكينة", "Serenity", Color(0xFF3E7C64), Color(0xFF68A691), Color(0xFFA7C4BC), Color(0xFFF2F6F4), Color(0xFFFFFFFF), Color(0xFF101815), Color(0xFF182420)),
        WateeraThemePreset("breathe", "تَنَفّس", "Breathe", Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFF0F9FF), Color(0xFFFFFFFF), Color(0xFF0B1520), Color(0xFF132232)),
        WateeraThemePreset("violet_morning", "صباح بنفسجي", "Violet Morning", Color(0xFF6D28D9), Color(0xFFF97316), Color(0xFFA855F7), Color(0xFFFAF5FF), Color(0xFFFFFFFF), Color(0xFF150F1E), Color(0xFF21172E)),
        WateeraThemePreset("blank_page", "صفحة بيضا", "Blank Page", Color(0xFF18181B), Color(0xFF52525B), Color(0xFF71717A), Color(0xFFFAFAFA), Color(0xFFFFFFFF), Color(0xFF09090B), Color(0xFF18181B)),
        WateeraThemePreset("priorities", "الأولويات", "Priorities", Color(0xFFDC2626), Color(0xFFD97706), Color(0xFF16A34A), Color(0xFFFAF8F8), Color(0xFFFFFFFF), Color(0xFF181212), Color(0xFF241B1B)),
        WateeraThemePreset("candy", "باستيل لطيف", "Candy", Color(0xFFDB2777), Color(0xFF8B5CF6), Color(0xFF06B6D4), Color(0xFFFFF5F9), Color(0xFFFFFFFF), Color(0xFF1A1018), Color(0xFF261724)),
        WateeraThemePreset("timeline_focus", "تركيز زمني", "Timeline Focus", Color(0xFF334155), Color(0xFFD97706), Color(0xFF0D9488), Color(0xFFF8FAFC), Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFF1E293B))
    )

    fun byId(id: String): WateeraThemePreset = all.firstOrNull { it.id == id } ?: all.first()
}
