package com.wateera.app

import com.wateera.app.core.theme.ThemePresets
import com.wateera.app.core.theme.contrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    @Test
    fun allPresets_passWcagContrastInLightDarkAndAmoled() {
        ThemePresets.all.forEach { preset ->
            val modes = listOf(
                "light" to preset.toColorScheme(dark = false, amoled = false),
                "dark" to preset.toColorScheme(dark = true, amoled = false),
                "amoled" to preset.toColorScheme(dark = true, amoled = true)
            )
            modes.forEach { (mode, scheme) ->
                val bgRatio = contrastRatio(scheme.onBackground, scheme.background)
                assertTrue("${preset.id} [$mode] onBackground/background = $bgRatio", bgRatio >= 4.5f)

                val surfRatio = contrastRatio(scheme.onSurface, scheme.surface)
                assertTrue("${preset.id} [$mode] onSurface/surface = $surfRatio", surfRatio >= 4.5f)

                val surfVarRatio = contrastRatio(scheme.onSurfaceVariant, scheme.surface)
                assertTrue("${preset.id} [$mode] onSurfaceVariant/surface = $surfVarRatio", surfVarRatio >= 4.5f)

                val priRatio = contrastRatio(scheme.onPrimary, scheme.primary)
                assertTrue("${preset.id} [$mode] onPrimary/primary = $priRatio", priRatio >= 3.0f)

                val priContRatio = contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer)
                assertTrue("${preset.id} [$mode] onPrimaryContainer/primaryContainer = $priContRatio", priContRatio >= 4.5f)
            }
        }
    }
}
