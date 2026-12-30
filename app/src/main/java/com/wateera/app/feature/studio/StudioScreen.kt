package com.wateera.app.feature.studio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraScreenScaffold
import com.wateera.app.core.designsystem.WateeraSectionHeader
import com.wateera.app.core.designsystem.WateeraTonalCard
import com.wateera.app.core.preferences.SettingsLayoutStyle
import com.wateera.app.ui.settings.SettingsSearchAndLayoutRow

/**
 * Modular Studio Hub shell built on the unified M3 Expressive Pro design system.
 * Uses the compact Hub / Accordion / Bento switcher next to the live search bar.
 */
@Composable
fun StudioScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    layoutStyle: SettingsLayoutStyle,
    onSelectLayoutStyle: (SettingsLayoutStyle) -> Unit,
    onOpenSection: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    WateeraScreenScaffold(modifier = modifier) {
        item(key = "studio_header_row") {
            SettingsSearchAndLayoutRow(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                selected = layoutStyle,
                onSelect = onSelectLayoutStyle
            )
        }
        item(key = "studio_sections_title") {
            WateeraSectionHeader(title = stringResource(R.string.nav_settings))
        }
        item(key = "studio_section_features") {
            StudioQuickNavCard(
                title = stringResource(R.string.studio_tab_features),
                subtitle = stringResource(R.string.settings_cat_features_desc),
                onClick = { onOpenSection(0) }
            )
        }
        item(key = "studio_section_appearance") {
            StudioQuickNavCard(
                title = stringResource(R.string.studio_tab_appearance),
                subtitle = stringResource(R.string.settings_cat_appearance_desc),
                onClick = { onOpenSection(1) }
            )
        }
        item(key = "studio_section_prayer") {
            StudioQuickNavCard(
                title = stringResource(R.string.studio_tab_prayer),
                subtitle = stringResource(R.string.settings_cat_prayer_desc),
                onClick = { onOpenSection(2) }
            )
        }
        item(key = "studio_section_security") {
            StudioQuickNavCard(
                title = stringResource(R.string.studio_tab_security),
                subtitle = stringResource(R.string.settings_cat_security_desc),
                onClick = { onOpenSection(3) }
            )
        }
    }
}

@Composable
private fun StudioQuickNavCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    WateeraTonalCard(
        modifier = Modifier.clickable(onClick = onClick),
        content = {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}
