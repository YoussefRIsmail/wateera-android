package com.wateera.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.prayer.CityCatalog
import com.wateera.app.core.preferences.AppLocaleMode
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.theme.ThemePresets
import com.wateera.app.ui.WateeraViewModel

@Composable
fun OnboardingWizard(
    viewModel: WateeraViewModel,
    prefs: UserPreferences
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var nickname by rememberSaveable { mutableStateOf(if (prefs.nickname == "بطل") "" else prefs.nickname) }
    var selectedPreset by remember { mutableStateOf(FeaturePreset.FULL_POWER) }
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val activeAppTag = remember(config) {
        val locales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        when {
            !locales.isEmpty -> locales[0]?.toLanguageTag().orEmpty()
            config.locales.size() > 0 -> config.locales[0].toLanguageTag()
            else -> prefs.appLanguageTag
        }
    }
    val selectedTag = when {
        prefs.useSystemLocale -> ""
        activeAppTag.isNotBlank() -> activeAppTag
        else -> prefs.appLanguageTag
    }
    val selectedLocale = when {
        selectedTag.equals("ar-EG", ignoreCase = true) -> AppLocaleMode.EGYPTIAN
        selectedTag.startsWith("ar", ignoreCase = true) || selectedTag.startsWith("ur", ignoreCase = true) -> AppLocaleMode.MSA
        else -> AppLocaleMode.ENGLISH
    }
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                TextButton(onClick = { viewModel.completeOnboarding(nickname, selectedLocale) }) {
                    Text(stringResource(R.string.onb_skip), maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))

            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        com.wateera.app.ui.theme.WateeraTransitions.subTabTransform(
                            forward = targetState > initialState,
                            isRtl = isRtl
                        )
                    },
                    label = "onboarding_step"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> StepLanguageAndName(
                            selectedTag = selectedTag,
                            nickname = nickname,
                            onLanguageSelect = { tag ->
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                viewModel.setAppLanguageTag(tag)
                            },
                            onNicknameChange = { nickname = it }
                        )
                        1 -> StepPresets(
                            selectedPreset = selectedPreset,
                            onPresetSelect = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                selectedPreset = it
                                viewModel.applyPreset(it)
                            }
                        )
                        2 -> StepThemeStudio(
                            prefs = prefs,
                            isRtl = isRtl,
                            onSelectPreset = { viewModel.setThemePreset(it) },
                            onSelectMode = { viewModel.setThemeMode(it) },
                            onFontScale = { viewModel.setFontScaleStep(it) }
                        )
                        else -> StepPrayerCity(
                            selectedCityName = prefs.cityName,
                            isRtl = isRtl,
                            onSelectCity = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                viewModel.setCity(it)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.onb_back), maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        if (step < 3) step++ else viewModel.completeOnboarding(nickname, selectedLocale)
                    },
                    modifier = Modifier.weight(if (step > 0) 1.6f else 1f)
                ) {
                    Text(
                        stringResource(if (step < 3) R.string.onb_next else R.string.onb_start),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun StepLanguageAndName(
    selectedTag: String,
    nickname: String,
    onLanguageSelect: (String) -> Unit,
    onNicknameChange: (String) -> Unit
) {
    val autoLabel = stringResource(R.string.studio_language_system)
    val languages = remember(autoLabel) {
        listOf(
            "" to autoLabel,
            "ar-EG" to "العربية (مصر)",
            "ar" to "العربية (الفصحى)",
            "en" to "English",
            "fr" to "Français",
            "tr" to "Türkçe",
            "id" to "Bahasa Indonesia",
            "ur" to "اردو"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.onb_welcome_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            stringResource(R.string.onb_welcome_sub),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.onb_pick_lang),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        languages.forEach { (tag, label) ->
            val selected = if (tag.isEmpty()) selectedTag.isBlank() else selectedTag.equals(tag, ignoreCase = true)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { onLanguageSelect(tag) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        OutlinedTextField(
            value = nickname,
            onValueChange = onNicknameChange,
            label = { Text(stringResource(R.string.onb_nickname_label)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )
    }
}

@Composable
private fun StepPresets(
    selectedPreset: FeaturePreset,
    onPresetSelect: (FeaturePreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.onb_preset_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.onb_preset_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val presets = listOf(
            Triple(FeaturePreset.CALM_MINIMALIST, R.string.onb_preset_calm_title, R.string.onb_preset_calm_desc),
            Triple(FeaturePreset.FULL_POWER, R.string.onb_preset_full_title, R.string.onb_preset_full_desc),
            Triple(FeaturePreset.STUDENT_LEARNER, R.string.onb_preset_student_title, R.string.onb_preset_student_desc)
        )
        presets.forEach { (preset, titleRes, descRes) ->
            val selected = preset == selectedPreset
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable { onPresetSelect(preset) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(descRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun StepThemeStudio(
    prefs: UserPreferences,
    isRtl: Boolean,
    onSelectPreset: (String) -> Unit,
    onSelectMode: (ThemeMode) -> Unit,
    onFontScale: (Int) -> Unit
) {
    val sizeLabels = listOf(
        stringResource(R.string.onb_size_small),
        stringResource(R.string.onb_size_normal),
        stringResource(R.string.onb_size_large),
        stringResource(R.string.onb_size_xlarge)
    )
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.onb_theme_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.onb_theme_mode), style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThemeMode.entries) { mode ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(if (isRtl) mode.labelAr else mode.labelEn) }
                )
            }
        }
        Text(stringResource(R.string.onb_theme_palettes), style = MaterialTheme.typography.titleMedium)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(ThemePresets.all, key = { it.id }) { theme ->
                val selected = theme.id == prefs.themePresetId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectPreset(theme.id) }
                        .padding(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(theme.primary))
                        Box(Modifier.size(22.dp).clip(CircleShape).background(theme.secondary))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(if (isRtl) theme.nameAr else theme.nameEn, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Text(
            stringResource(R.string.onb_font_size, sizeLabels[prefs.fontScaleStep.coerceIn(0, 3)]),
            style = MaterialTheme.typography.titleMedium
        )
        Slider(
            value = prefs.fontScaleStep.toFloat(),
            onValueChange = { onFontScale(it.toInt()) },
            valueRange = 0f..3f,
            steps = 2
        )
    }
}

@Composable
private fun StepPrayerCity(
    selectedCityName: String,
    isRtl: Boolean,
    onSelectCity: (com.wateera.app.core.prayer.CityPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.onb_prayer_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.onb_prayer_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CityCatalog.cities, key = { it.nameEn }) { city ->
                val selected = city.nameAr == selectedCityName
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectCity(city) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (isRtl) city.nameAr else city.nameEn, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (isRtl) city.defaultMethod.labelAr else city.defaultMethod.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
