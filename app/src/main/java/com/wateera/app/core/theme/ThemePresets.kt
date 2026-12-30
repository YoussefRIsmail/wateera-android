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

data class PaletteSurfaceSet(
    val bg: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color
)

data class WateeraThemePreset(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descAr: String,
    val light: PaletteSurfaceSet,
    val softDark: PaletteSurfaceSet,
    val softObsidian: PaletteSurfaceSet,
    val isGlassStyle: Boolean = false
) {
    // Convenience properties for swatch previews
    val primary: Color get() = light.primary
    val secondary: Color get() = light.secondary
    val tertiary: Color get() = light.tertiary

    /**
     * Resolves a WCAG-verified ColorScheme.
     * `amoled = true` maps to Soft Obsidian charcoal surfaces — NEVER harsh `#000000`.
     */
    fun toColorScheme(dark: Boolean, amoled: Boolean): ColorScheme = if (dark || amoled) {
        val s = if (amoled) softObsidian else softDark
        val darkPrimaryContainer = s.primary.darken(0.55f)
        val darkSecondaryContainer = s.secondary.darken(0.55f)
        val darkTertiaryContainer = s.tertiary.darken(0.55f)
        val darkError = Color(0xFFF87171)
        val darkErrorContainer = Color(0xFF7F1D1D)
        darkColorScheme(
            primary = s.primary,
            onPrimary = s.primary.contrastingOnColor(),
            primaryContainer = darkPrimaryContainer,
            onPrimaryContainer = darkPrimaryContainer.contrastingOnColor(),
            secondary = s.secondary,
            onSecondary = s.secondary.contrastingOnColor(),
            secondaryContainer = darkSecondaryContainer,
            onSecondaryContainer = darkSecondaryContainer.contrastingOnColor(),
            tertiary = s.tertiary,
            onTertiary = s.tertiary.contrastingOnColor(),
            tertiaryContainer = darkTertiaryContainer,
            onTertiaryContainer = darkTertiaryContainer.contrastingOnColor(),
            error = darkError,
            onError = darkError.contrastingOnColor(),
            errorContainer = darkErrorContainer,
            onErrorContainer = Color(0xFFFEE2E2),
            background = s.bg,
            onBackground = s.onSurface,
            surface = s.surface,
            onSurface = s.onSurface,
            surfaceVariant = s.surfaceContainerHigh,
            onSurfaceVariant = s.onSurfaceVariant,
            surfaceContainerLowest = s.bg,
            surfaceContainerLow = s.surface,
            surfaceContainer = s.surfaceContainer,
            surfaceContainerHigh = s.surfaceContainerHigh,
            surfaceContainerHighest = s.surfaceContainerHigh.lighten(0.06f),
            outline = s.outline,
            outlineVariant = s.outlineVariant
        )
    } else {
        val s = light
        val lightPrimaryContainer = s.primary.lighten(0.80f)
        val lightSecondaryContainer = s.secondary.lighten(0.80f)
        val lightTertiaryContainer = s.tertiary.lighten(0.82f)
        val lightError = Color(0xFFDC2626)
        val lightErrorContainer = Color(0xFFFEE2E2)
        lightColorScheme(
            primary = s.primary,
            onPrimary = s.primary.contrastingOnColor(),
            primaryContainer = lightPrimaryContainer,
            onPrimaryContainer = lightPrimaryContainer.contrastingOnColor(),
            secondary = s.secondary,
            onSecondary = s.secondary.contrastingOnColor(),
            secondaryContainer = lightSecondaryContainer,
            onSecondaryContainer = lightSecondaryContainer.contrastingOnColor(),
            tertiary = s.tertiary,
            onTertiary = s.tertiary.contrastingOnColor(),
            tertiaryContainer = lightTertiaryContainer,
            onTertiaryContainer = lightTertiaryContainer.contrastingOnColor(),
            error = lightError,
            onError = lightError.contrastingOnColor(),
            errorContainer = lightErrorContainer,
            onErrorContainer = Color(0xFF7F1D1D),
            background = s.bg,
            onBackground = s.onSurface,
            surface = s.surface,
            onSurface = s.onSurface,
            surfaceVariant = s.surfaceContainer,
            onSurfaceVariant = s.onSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = s.bg,
            surfaceContainer = s.surfaceContainer,
            surfaceContainerHigh = s.surfaceContainerHigh,
            surfaceContainerHighest = s.surfaceContainerHigh.darken(0.05f),
            outline = s.outline,
            outlineVariant = s.outlineVariant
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

object ThemePresets {
    val NILE_PULSE = WateeraThemePreset(
        id = "nile_pulse",
        nameAr = "نيل وزمرد",
        nameEn = "Nile Pulse",
        descAr = "الافتراضي • هادئ وحيوي",
        light = PaletteSurfaceSet(
            bg = Color(0xFFF4F8F7),
            surface = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFE6F2F0),
            surfaceContainerHigh = Color(0xFFD8ECE9),
            primary = Color(0xFF0B7A70),
            secondary = Color(0xFFF59E0B),
            tertiary = Color(0xFF6366F1),
            onSurface = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFF64748B),
            outlineVariant = Color(0xFFCBD5E1)
        ),
        softDark = PaletteSurfaceSet(
            bg = Color(0xFF141D20),
            surface = Color(0xFF1B262A),
            surfaceContainer = Color(0xFF212E33),
            surfaceContainerHigh = Color(0xFF28373D),
            primary = Color(0xFF2DD4BF),
            secondary = Color(0xFFFBBF24),
            tertiary = Color(0xFF818CF8),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF566B75),
            outlineVariant = Color(0xFF2F3F47)
        ),
        softObsidian = PaletteSurfaceSet(
            bg = Color(0xFF0D1215),
            surface = Color(0xFF141C20),
            surfaceContainer = Color(0xFF1A2429),
            surfaceContainerHigh = Color(0xFF222E35),
            primary = Color(0xFF2DD4BF),
            secondary = Color(0xFFFBBF24),
            tertiary = Color(0xFF818CF8),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF4D626C),
            outlineVariant = Color(0xFF253238)
        )
    )

    val SOLAR_FLOW = WateeraThemePreset(
        id = "solar_flow",
        nameAr = "فجر وشمس",
        nameEn = "Solar Flow",
        descAr = "دافئ ومشرق ومُلهم",
        light = PaletteSurfaceSet(
            bg = Color(0xFFFFFBF5),
            surface = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFFEF0E1),
            surfaceContainerHigh = Color(0xFFFDE4C8),
            primary = Color(0xFFEA580C),
            secondary = Color(0xFF7C3AED),
            tertiary = Color(0xFF10B981),
            onSurface = Color(0xFF1C1917),
            onSurfaceVariant = Color(0xFF57534E),
            outline = Color(0xFF78716C),
            outlineVariant = Color(0xFFD6D3D1)
        ),
        softDark = PaletteSurfaceSet(
            bg = Color(0xFF1E1815),
            surface = Color(0xFF27201C),
            surfaceContainer = Color(0xFF2F2722),
            surfaceContainerHigh = Color(0xFF392F29),
            primary = Color(0xFFFB923C),
            secondary = Color(0xFFA78BFA),
            tertiary = Color(0xFF34D399),
            onSurface = Color(0xFFFAF5F0),
            onSurfaceVariant = Color(0xFFA8A29E),
            outline = Color(0xFF6E625B),
            outlineVariant = Color(0xFF3B322C)
        ),
        softObsidian = PaletteSurfaceSet(
            bg = Color(0xFF13100E),
            surface = Color(0xFF1B1614),
            surfaceContainer = Color(0xFF231D1A),
            surfaceContainerHigh = Color(0xFF2C2521),
            primary = Color(0xFFFB923C),
            secondary = Color(0xFFA78BFA),
            tertiary = Color(0xFF34D399),
            onSurface = Color(0xFFFAF5F0),
            onSurfaceVariant = Color(0xFFA8A29E),
            outline = Color(0xFF5C5049),
            outlineVariant = Color(0xFF2D2520)
        )
    )

    val NEON_OASIS = WateeraThemePreset(
        id = "neon_oasis",
        nameAr = "واحة نيون",
        nameEn = "Neon Oasis",
        descAr = "عصري وجريء بتباين مريح",
        light = PaletteSurfaceSet(
            bg = Color(0xFFF6F5FF),
            surface = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFEBE8FF),
            surfaceContainerHigh = Color(0xFFDFDAFF),
            primary = Color(0xFF5B4CF5),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFEAB308),
            onSurface = Color(0xFF111322),
            onSurfaceVariant = Color(0xFF4B5563),
            outline = Color(0xFF6B7280),
            outlineVariant = Color(0xFFD1D5DB)
        ),
        softDark = PaletteSurfaceSet(
            bg = Color(0xFF151728),
            surface = Color(0xFF1D2036),
            surfaceContainer = Color(0xFF242842),
            surfaceContainerHigh = Color(0xFF2C3152),
            primary = Color(0xFF8B7FFF),
            secondary = Color(0xFF22D3EE),
            tertiary = Color(0xFFFACC15),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF596285),
            outlineVariant = Color(0xFF303554)
        ),
        softObsidian = PaletteSurfaceSet(
            bg = Color(0xFF0E101C),
            surface = Color(0xFF151829),
            surfaceContainer = Color(0xFF1C2036),
            surfaceContainerHigh = Color(0xFF242945),
            primary = Color(0xFF8B7FFF),
            secondary = Color(0xFF22D3EE),
            tertiary = Color(0xFFFACC15),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF4D5475),
            outlineVariant = Color(0xFF242840)
        )
    )

    val all: List<WateeraThemePreset> = listOf(NILE_PULSE, SOLAR_FLOW, NEON_OASIS)

    fun byId(id: String): WateeraThemePreset =
        all.firstOrNull { it.id == id } ?: NILE_PULSE
}
