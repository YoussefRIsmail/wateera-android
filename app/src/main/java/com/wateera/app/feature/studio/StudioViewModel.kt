package com.wateera.app.feature.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.locale.LocaleHelper
import com.wateera.app.core.prayer.CityPreset
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.preferences.SettingsLayoutStyle
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.theme.ArabicFontPreset
import com.wateera.app.core.theme.EnglishFontPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Focused ViewModel for Studio (Settings): feature flags, theme/typography/language,
 * prayer city & alerts preferences, and onboarding reset.
 */
@HiltViewModel
class StudioViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository
) : ViewModel() {

    val prefs: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val featureFlags: StateFlow<FeatureFlags> = featureFlagRepository.featureFlags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FeatureFlags())

    fun toggleFeature(feature: WateeraFeature, enabled: Boolean) = viewModelScope.launch {
        featureFlagRepository.setFeatureEnabled(feature, enabled)
    }

    fun applyPreset(preset: FeaturePreset) = viewModelScope.launch {
        featureFlagRepository.applyPreset(preset)
    }

    fun setThemePreset(id: String) = viewModelScope.launch { preferencesRepository.setThemePreset(id) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    fun setArabicFontPreset(preset: ArabicFontPreset) = viewModelScope.launch { preferencesRepository.setArabicFontPreset(preset) }
    fun setEnglishFontPreset(preset: EnglishFontPreset) = viewModelScope.launch { preferencesRepository.setEnglishFontPreset(preset) }
    fun setFontScalePercent(scale: Float) = viewModelScope.launch { preferencesRepository.setFontScalePercent(scale) }
    fun setSettingsLayoutStyle(style: SettingsLayoutStyle) = viewModelScope.launch { preferencesRepository.setSettingsLayoutStyle(style) }
    fun setCity(city: CityPreset) = viewModelScope.launch {
        preferencesRepository.setCity(city.nameAr, city.lat, city.lon, city.timeZoneId)
    }
    fun setHijriOffset(offset: Int) = viewModelScope.launch { preferencesRepository.setHijriOffset(offset) }
    fun setHanafiAsr(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setHanafiAsr(enabled) }
    fun reopenOnboarding() = viewModelScope.launch { preferencesRepository.resetOnboarding() }

    fun setAppLanguageTag(tag: String) = viewModelScope.launch {
        preferencesRepository.setUseSystemLocale(tag.isBlank())
        if (tag.isNotBlank()) preferencesRepository.setAppLanguageTag(tag)
        LocaleHelper.applyAppLocale(tag)
    }
}
