package com.wateera.app.core.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.wateera.app.core.preferences.AppLocaleMode
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences

val WateeraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class WateeraSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color
)

private val LightSemanticColors = WateeraSemanticColors(
    success = Color(0xFF15803D),
    onSuccess = Color.White,
    successContainer = Color(0xFFDCFCE7),
    onSuccessContainer = Color(0xFF14532D),
    warning = Color(0xFFD97706),
    onWarning = Color.White,
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF92400E),
    info = Color(0xFF0284C7),
    onInfo = Color.White,
    infoContainer = Color(0xFFE0F2FE),
    onInfoContainer = Color(0xFF0C4A6E)
)

private val DarkSemanticColors = WateeraSemanticColors(
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF052E16),
    successContainer = Color(0xFF14532D),
    onSuccessContainer = Color(0xFFDCFCE7),
    warning = Color(0xFFFBBF24),
    onWarning = Color(0xFF451A03),
    warningContainer = Color(0xFF451A03),
    onWarningContainer = Color(0xFFFEF3C7),
    info = Color(0xFF38BDF8),
    onInfo = Color(0xFF082F49),
    infoContainer = Color(0xFF0C4A6E),
    onInfoContainer = Color(0xFFE0F2FE)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsGlassTheme = staticCompositionLocalOf { false }
val LocalGentleMode = staticCompositionLocalOf { false }
val LocalExpressiveMotion = staticCompositionLocalOf { true }
val LocalWateeraSemanticColors = staticCompositionLocalOf { LightSemanticColors }

@Composable
fun WateeraTheme(
    prefs: UserPreferences,
    gentleMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.SOFT_DARK -> true
        ThemeMode.SOFT_OBSIDIAN -> true
    }
    val useObsidian = prefs.themeMode == ThemeMode.SOFT_OBSIDIAN
    val preset = remember(prefs.themePresetId) { ThemePresets.byId(prefs.themePresetId) }

    val colorScheme = remember(prefs.dynamicColorEnabled, prefs.themePresetId, useDark, useObsidian, context) {
        when {
            prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val base = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                if (useObsidian) {
                    val obs = preset.softObsidian
                    base.copy(
                        background = obs.bg,
                        surface = obs.surface,
                        surfaceContainerLowest = obs.bg,
                        surfaceContainerLow = obs.surface,
                        surfaceContainer = obs.surfaceContainer,
                        surfaceContainerHigh = obs.surfaceContainerHigh,
                        surfaceContainerHighest = obs.surfaceContainerHigh
                    )
                } else {
                    base
                }
            }
            else -> preset.toColorScheme(dark = useDark, amoled = useObsidian)
        }
    }

    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors

    // Sync system status bar & navigation bar icon contrast with active theme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val activeLocaleTag = remember(configuration) {
        val appLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            appLocales.toLanguageTags()
        } else if (configuration.locales.size() > 0) {
            configuration.locales[0].toLanguageTag()
        } else {
            java.util.Locale.getDefault().toLanguageTag()
        }
    }
    val activeLang = activeLocaleTag.lowercase().substringBefore('-').substringBefore('_')
    val useRtl = activeLang in setOf("ar", "ur", "fa", "he")
    val isLatinTypography = !useRtl
    val layoutDirection = if (useRtl) {
        androidx.compose.ui.unit.LayoutDirection.Rtl
    } else {
        androidx.compose.ui.unit.LayoutDirection.Ltr
    }

    val typography = remember(prefs.arabicFontPreset, prefs.englishFontPreset, isLatinTypography, prefs.fontScaleMultiplier) {
        wateeraTypography(
            arabicFont = prefs.arabicFontPreset,
            englishFont = prefs.englishFontPreset,
            isEnglish = isLatinTypography,
            scale = prefs.fontScaleMultiplier
        )
    }

    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection,
        LocalIsDarkTheme provides useDark,
        LocalIsGlassTheme provides preset.isGlassStyle,
        LocalGentleMode provides gentleMode,
        LocalExpressiveMotion provides prefs.expressiveMotion,
        LocalWateeraSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = WateeraShapes,
            typography = typography,
            content = content
        )
    }
}
