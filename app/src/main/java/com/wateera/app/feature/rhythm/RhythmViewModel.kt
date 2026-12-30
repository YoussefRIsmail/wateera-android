package com.wateera.app.feature.rhythm

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.R
import com.wateera.app.core.common.UiFeedbackBus
import com.wateera.app.core.database.CountdownEntity
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.HabitLogEntity
import com.wateera.app.core.database.WorshipLogEntity
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.repository.WateeraRepository
import com.wateera.app.core.time.TodayDateProvider
import com.wateera.app.widgets.WateeraWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Authoritative state & action owner for the Rhythm destination (Habits, Worship, Tasbeeh, Countdowns).
 */
@HiltViewModel
class RhythmViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: WateeraRepository,
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val todayDateProvider: TodayDateProvider,
    private val feedbackBus: UiFeedbackBus
) : ViewModel() {

    val todayEpochDay: StateFlow<Long> = todayDateProvider.todayEpochDay

    val habits: StateFlow<List<HabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitLogs: StateFlow<List<HabitLogEntity>> = todayEpochDay
        .flatMapLatest { day -> repository.observeHabitLogs(day - 365) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayWorship: StateFlow<WorshipLogEntity?> = todayEpochDay
        .flatMapLatest { day -> repository.observeWorshipDay(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val countdowns: StateFlow<List<CountdownEntity>> = repository.countdowns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleHabit(habit: HabitEntity, epochDay: Long = todayEpochDay.value, increment: Int = 1) {
        viewModelScope.launch {
            val newlyCompleted = repository.toggleHabitLog(habit, epochDay, increment)
            WateeraWidgetUpdater.enqueueRefresh(appContext)
            if (newlyCompleted) {
                val flags = featureFlagRepository.featureFlags.first()
                if (flags.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
                    preferencesRepository.addXp(15)
                }
            }
        }
    }

    fun freezeHabit(habit: HabitEntity, epochDay: Long = todayEpochDay.value) {
        viewModelScope.launch {
            if (habit.freezeBalance > 0) {
                repository.freezeHabitDay(habit, epochDay)
                WateeraWidgetUpdater.enqueueRefresh(appContext)
                feedbackBus.emit(appContext.getString(R.string.toast_habit_frozen))
            }
        }
    }

    fun saveHabit(habit: HabitEntity) = viewModelScope.launch {
        repository.saveHabit(habit)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun deleteHabit(id: String) = viewModelScope.launch {
        repository.deleteHabit(id)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun saveCountdown(cd: CountdownEntity) = viewModelScope.launch {
        repository.saveCountdown(cd)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun deleteCountdown(id: String) = viewModelScope.launch {
        repository.deleteCountdown(id)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun updateWorship(transform: (WorshipLogEntity) -> WorshipLogEntity) {
        viewModelScope.launch {
            val day = todayEpochDay.value
            val current = todayWorship.value ?: repository.observeWorshipDay(day).first() ?: WorshipLogEntity(epochDay = day)
            repository.saveWorshipLog(transform(current))
        }
    }

    fun setExcusedPause(active: Boolean) = viewModelScope.launch {
        preferencesRepository.setExcusedPauseActive(active)
    }

    fun setKhatmahTargetDays(days: Int) = viewModelScope.launch {
        preferencesRepository.setKhatmahTargetDays(days)
    }

    fun setQadaFastingTotal(days: Int) = viewModelScope.launch {
        preferencesRepository.setQadaFastingTotal(days)
    }

    fun setRamadanMode(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setRamadanMode(enabled)
    }
}
