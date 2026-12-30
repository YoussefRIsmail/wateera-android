package com.wateera.app.feature.studio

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraScreenScaffold
import com.wateera.app.core.designsystem.WateeraSectionHeader
import com.wateera.app.core.designsystem.WateeraTonalCard
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.FeatureGroup
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.ui.components.WateeraSwitch

/**
 * Modular Feature Studio sub-screen managing all 8 modular feature groups and starter presets.
 */
@Composable
fun FeaturesSubScreen(
    flags: FeatureFlags,
    onApplyPreset: (FeaturePreset) -> Unit,
    onToggleFeature: (WateeraFeature, Boolean) -> Unit,
    isRtl: Boolean,
    modifier: Modifier = Modifier
) {
    WateeraScreenScaffold(modifier = modifier) {
        item(key = "presets_card") {
            WateeraTonalCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WateeraSectionHeader(title = stringResource(R.string.studio_features_header))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            FeaturePreset.CALM_MINIMALIST,
                            FeaturePreset.FULL_POWER,
                            FeaturePreset.STUDENT_LEARNER
                        ).forEach { preset ->
                            FilterChip(
                                selected = flags.activePreset == preset,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(stringResource(preset.titleRes), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }

        FeatureGroup.entries.forEach { group ->
            val itemsInGroup = WateeraFeature.entries.filter { it.group == group }
            item(key = group.name) {
                WateeraTonalCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(group.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        itemsInGroup.forEach { feature ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isRtl) feature.labelArEg else feature.labelEn,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                WateeraSwitch(
                                    checked = flags.isEnabled(feature),
                                    enabled = feature.canDisable,
                                    onCheckedChange = { onToggleFeature(feature, it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
