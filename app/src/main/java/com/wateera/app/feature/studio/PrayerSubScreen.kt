package com.wateera.app.feature.studio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.alarms.OemBatteryHelper
import com.wateera.app.core.designsystem.WateeraScreenScaffold
import com.wateera.app.core.designsystem.WateeraSectionHeader
import com.wateera.app.core.designsystem.WateeraTonalCard
import com.wateera.app.core.prayer.CityCatalog
import com.wateera.app.core.prayer.CityPreset
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.ui.components.WateeraSwitch

/**
 * Modular Prayer City, Hijri Offset & OEM Battery sub-screen (no duplicate language switcher).
 */
@Composable
fun PrayerSubScreen(
    prefs: UserPreferences,
    isRtl: Boolean,
    onSetHijriOffset: (Int) -> Unit,
    onSetHanafiAsr: (Boolean) -> Unit,
    onSelectCity: (CityPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val (oemTitleRes, oemAdviceRes) = remember { OemBatteryHelper.guidanceResForCurrentDevice() }

    WateeraScreenScaffold(modifier = modifier) {
        item(key = "prayer_calc") {
            WateeraTonalCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WateeraSectionHeader(title = stringResource(R.string.studio_hijri_offset, prefs.hijriOffsetDays))
                    Slider(
                        value = prefs.hijriOffsetDays.toFloat(),
                        onValueChange = { onSetHijriOffset(it.toInt()) },
                        valueRange = -2f..2f,
                        steps = 3
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.studio_hanafi_asr))
                        WateeraSwitch(checked = prefs.hanafiAsr, onCheckedChange = onSetHanafiAsr)
                    }
                }
            }
        }

        item(key = "oem_battery") {
            WateeraTonalCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WateeraSectionHeader(title = stringResource(oemTitleRes))
                    Text(stringResource(oemAdviceRes), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        items(CityCatalog.cities.take(10), key = { it.nameEn }) { city ->
            val selected = city.nameAr == prefs.cityName || city.nameEn.equals(prefs.cityName, ignoreCase = true)
            WateeraTonalCard(modifier = Modifier.clickable { onSelectCity(city) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRtl) city.nameAr else city.nameEn,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (selected) Text("✓", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
