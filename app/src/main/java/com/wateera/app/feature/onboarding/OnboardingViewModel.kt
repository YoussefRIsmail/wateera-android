package com.wateera.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.locale.LocaleHelper
import com.wateera.app.core.prayer.CityPreset
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Focused ViewModel for the 4-step Onboarding Wizard with live locale switching.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository
) : ViewModel() {

    val prefs: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setNickname(name: String) = viewModelScope.launch { preferencesRepository.setNickname(name) }
    fun applyPreset(preset: FeaturePreset) = viewModelScope.launch { featureFlagRepository.applyPreset(preset) }
    fun setThemePreset(id: String) = viewModelScope.launch { preferencesRepository.setThemePreset(id) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    fun setFontScalePercent(scale: Float) = viewModelScope.launch { preferencesRepository.setFontScalePercent(scale) }
    fun setCity(city: CityPreset) = viewModelScope.launch {
        preferencesRepository.setCity(city.nameAr, city.lat, city.lon, city.timeZoneId)
    }
    fun completeOnboarding(nickname: String, locale: com.wateera.app.core.preferences.AppLocaleMode) = viewModelScope.launch {
        preferencesRepository.completeOnboarding(nickname, locale)
    }

    fun setAppLanguageTag(tag: String) = viewModelScope.launch {
        preferencesRepository.setUseSystemLocale(tag.isBlank())
        if (tag.isNotBlank()) preferencesRepository.setAppLanguageTag(tag)
        LocaleHelper.applyAppLocale(tag)
    }
}
