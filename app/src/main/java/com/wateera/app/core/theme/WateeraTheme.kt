package com.wateera.app.core.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsGlassTheme = staticCompositionLocalOf { false }
val LocalGentleMode = staticCompositionLocalOf { false }
val LocalExpressiveMotion = staticCompositionLocalOf { true }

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
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
    }
    val useAmoled = prefs.themeMode == ThemeMode.AMOLED
    val preset = ThemePresets.byId(prefs.themePresetId)

    val colorScheme = when {
        prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useAmoled) base.copy(background = Color.Black, surface = Color(0xFF0A0A0C)) else base
        }
        else -> preset.toColorScheme(dark = useDark, amoled = useAmoled)
    }

    // Keep system status bar & navigation bar icon contrast synced with Wateera's active theme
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

    CompositionLocalProvider(
        LocalIsDarkTheme provides useDark,
        LocalIsGlassTheme provides preset.isGlassStyle,
        LocalGentleMode provides gentleMode,
        LocalExpressiveMotion provides prefs.expressiveMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = wateeraTypography(prefs.fontFamily, prefs.fontScaleMultiplier),
            content = content
        )
    }
}
