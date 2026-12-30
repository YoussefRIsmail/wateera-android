package com.wateera.app.feature.studio

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraScreenScaffold
import com.wateera.app.core.designsystem.WateeraSectionHeader
import com.wateera.app.core.designsystem.WateeraTonalCard
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.ui.components.WateeraSwitch

/**
 * Modular Appearance & Single-Source-of-Truth Language sub-screen.
 * Derives the active language chip directly from AppCompatDelegate.getApplicationLocales().
 */
@Composable
fun AppearanceSubScreen(
    prefs: UserPreferences,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAppLanguageTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val configLocaleTag = LocalConfiguration.current.locales.get(0)?.toLanguageTag().orEmpty()
    val activeTag = remember(prefs.appLanguageTag, prefs.useSystemLocale, configLocaleTag) {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        when {
            prefs.useSystemLocale -> ""
            !appLocales.isEmpty -> appLocales.toLanguageTags().substringBefore(",")
            prefs.appLanguageTag.isNotBlank() -> prefs.appLanguageTag
            else -> configLocaleTag
        }
    }

    WateeraScreenScaffold(modifier = modifier) {
        item(key = "theme_modes") {
            WateeraTonalCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WateeraSectionHeader(title = stringResource(R.string.studio_appearance_header))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                label = { Text(stringResource(mode.labelRes), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.studio_dynamic_color), style = MaterialTheme.typography.bodySmall)
                        WateeraSwitch(checked = prefs.dynamicColorEnabled, onCheckedChange = onSetDynamicColor)
                    }
                }
            }
        }

        item(key = "single_language_switcher") {
            WateeraTonalCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WateeraSectionHeader(title = stringResource(R.string.studio_language_title))
                    val langs = listOf(
                        "" to stringResource(R.string.studio_language_system),
                        "ar-EG" to stringResource(R.string.studio_language_egyptian),
                        "ar" to stringResource(R.string.studio_language_msa),
                        "en" to stringResource(R.string.studio_language_english),
                        "fr" to "Français",
                        "tr" to "Türkçe",
                        "id" to "Bahasa Indonesia",
                        "ur" to "اردو"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        langs.forEach { (tag, label) ->
                            val selected = if (tag.isEmpty()) activeTag.isEmpty() else activeTag.equals(tag, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onSetAppLanguageTag(tag) },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }
    }
}
