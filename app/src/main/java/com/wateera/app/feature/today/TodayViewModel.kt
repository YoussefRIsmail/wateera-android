package com.wateera.app.feature.today

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.R
import com.wateera.app.core.alarms.AlarmScheduler
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.nlp.ArabicTaskNlpParser
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.repository.WateeraRepository
import com.wateera.app.core.time.TodayDateProvider
import com.wateera.app.widgets.WateeraWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

/**
 * Focused ViewModel for Today screen: tasks, quick NLP add, completion + XP,
 * snooze, replanning, and rolling incomplete tasks to tomorrow.
 */
@HiltViewModel
class TodayViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: WateeraRepository,
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val alarmScheduler: AlarmScheduler,
    private val todayDateProvider: TodayDateProvider
) : ViewModel() {

    val todayEpochDay: StateFlow<Long> = todayDateProvider.todayEpochDay

    val prefs: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun addTaskFromNlpAndAwait(raw: String, scheduledDay: Long = todayEpochDay.value) {
        if (raw.isBlank()) return
        val draft = ArabicTaskNlpParser.parse(raw, java.time.LocalDate.ofEpochDay(scheduledDay))
        val entity = draft.toEntity(scheduledDay)
        repository.saveTask(entity)
        alarmScheduler.scheduleTaskReminder(entity)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun addTaskFromNlp(raw: String, scheduledDay: Long = todayEpochDay.value) {
        if (raw.isBlank()) return
        viewModelScope.launch { addTaskFromNlpAndAwait(raw, scheduledDay) }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            val done = repository.toggleTaskComplete(task)
            if (done) alarmScheduler.cancelTaskReminder(task.id)
            else alarmScheduler.scheduleTaskReminder(task.copy(isCompleted = false))
            WateeraWidgetUpdater.enqueueRefresh(appContext)
            if (done) {
                val flags = featureFlagRepository.featureFlags.first()
                if (flags.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
                    preferencesRepository.addXp(25)
                }
            }
        }
    }

    fun snoozeTask(task: TaskEntity) = viewModelScope.launch {
        repository.snoozeTaskToTomorrow(task)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun deleteTask(id: String) = viewModelScope.launch {
        repository.deleteTask(id)
        alarmScheduler.cancelTaskReminder(id)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun replanRemaining(onMessage: (String) -> Unit = {}) = viewModelScope.launch {
        val now = LocalTime.now()
        val moved = repository.replanRemaining(todayEpochDay.value, now.hour * 60 + now.minute)
        onMessage(
            if (moved > 0) appContext.getString(R.string.toast_replan_moved, moved)
            else appContext.getString(R.string.toast_replan_none)
        )
    }

    fun rollIncompleteToTomorrow(onMessage: (String) -> Unit = {}) = viewModelScope.launch {
        val count = repository.rollIncompleteToTomorrow(todayEpochDay.value)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
        onMessage(
            if (count > 0) appContext.getString(R.string.toast_rollover_moved, count)
            else appContext.getString(R.string.toast_rollover_none)
        )
    }
}
