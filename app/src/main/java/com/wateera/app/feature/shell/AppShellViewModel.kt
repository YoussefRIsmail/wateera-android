package com.wateera.app.feature.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.time.TodayDateProvider
import com.wateera.app.core.updater.GitHubUpdateChecker
import com.wateera.app.core.updater.UpdateCheckResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Focused ViewModel for app shell state: preferences, feature flags, biometric lock,
 * update checks, toast events, and midnight date refresh.
 */
@HiltViewModel
class AppShellViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val todayDateProvider: TodayDateProvider
) : ViewModel() {

    val prefs: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val featureFlags: StateFlow<FeatureFlags> = featureFlagRepository.featureFlags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FeatureFlags())

    val todayEpochDay: StateFlow<Long> = todayDateProvider.todayEpochDay

    private val _appUnlocked = MutableStateFlow(false)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckResult?>(null)
    val updateState: StateFlow<UpdateCheckResult?> = _updateState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    fun refreshTodayIfChanged() {
        todayDateProvider.refreshIfChanged()
    }

    fun unlockApp() {
        _appUnlocked.value = true
    }

    fun notify(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _updateState.value = GitHubUpdateChecker.checkForUpdate(com.wateera.app.BuildConfig.VERSION_NAME)
        }
    }

    fun clearUpdateDialog() {
        _updateState.value = null
    }
}
