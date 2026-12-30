package com.wateera.app.feature.today

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.R
import com.wateera.app.core.alarms.AlarmScheduler
import com.wateera.app.core.common.UiFeedbackBus
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.database.WorshipLogEntity
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.nlp.ArabicTaskNlpParser
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.repository.WateeraRepository
import com.wateera.app.core.time.TodayDateProvider
import com.wateera.app.domain.usecase.GetPrayerTimesUseCase
import com.wateera.app.widgets.WateeraWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/**
 * Authoritative state & action owner for the Today destination.
 */
@HiltViewModel
class TodayViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: WateeraRepository,
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val alarmScheduler: AlarmScheduler,
    private val todayDateProvider: TodayDateProvider,
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    private val feedbackBus: UiFeedbackBus
) : ViewModel() {

    val todayEpochDay: StateFlow<Long> = todayDateProvider.todayEpochDay

    val prefs: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun addTaskFromNlpAndAwait(raw: String, scheduledDay: Long = todayEpochDay.value) {
        if (raw.isBlank()) return
        val draft = ArabicTaskNlpParser.parse(raw, LocalDate.ofEpochDay(scheduledDay))
        val entity = draft.toEntity(scheduledDay)
        repository.saveTask(entity)
        if (entity.prayerAnchor != "NONE") {
            val p = preferencesRepository.preferences.first()
            repository.resolvePrayerAnchoredTasks(getPrayerTimesUseCase(p, LocalDate.ofEpochDay(scheduledDay)))
        } else {
            alarmScheduler.scheduleTaskReminder(entity)
        }
        WateeraWidgetUpdater.enqueueRefresh(appContext)
        feedbackBus.emit(appContext.getString(R.string.toast_task_added))
    }

    fun addTaskFromNlp(raw: String, scheduledDay: Long = todayEpochDay.value) {
        if (raw.isBlank()) return
        viewModelScope.launch { addTaskFromNlpAndAwait(raw, scheduledDay) }
    }

    fun addTasksBatch(batch: List<TaskEntity>) {
        viewModelScope.launch {
            batch.forEach { repository.saveTask(it) }
            WateeraWidgetUpdater.enqueueRefresh(appContext)
            feedbackBus.emit(appContext.getString(R.string.toast_tasks_batch_added, batch.size))
        }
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
                feedbackBus.emit(appContext.getString(R.string.toast_task_completed))
            }
        }
    }

    fun snoozeTask(task: TaskEntity) = viewModelScope.launch {
        repository.snoozeTaskToTomorrow(task)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
        feedbackBus.emit(appContext.getString(R.string.toast_task_snoozed))
    }

    fun deleteTask(id: String) = viewModelScope.launch {
        repository.deleteTask(id)
        alarmScheduler.cancelTaskReminder(id)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
        feedbackBus.emit(appContext.getString(R.string.toast_moved_to_trash))
    }

    fun setGroupByPrayer(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setGroupByPrayer(enabled)
    }

    fun saveEveningReflection(note: String) = viewModelScope.launch {
        val day = todayEpochDay.value
        val current = repository.observeWorshipDay(day).first() ?: WorshipLogEntity(epochDay = day)
        repository.saveWorshipLog(current.copy(muhasabahNote = note))
    }

    fun applyQuickTemplate(name: String) {
        viewModelScope.launch {
            val day = todayEpochDay.value
            val worshipProj = appContext.getString(R.string.tpl_project_worship)
            val (labelRes, entity) = when (name) {
                "prayers", "صلوات" -> R.string.tpl_prayers to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_prayers),
                    scheduledEpochDay = day,
                    prayerAnchor = "FAJR",
                    prayerOffsetMinutes = 5,
                    durationMinutes = 15,
                    projectName = worshipProj
                )
                "athkar", "أذكار" -> R.string.tpl_athkar to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_athkar),
                    scheduledEpochDay = day,
                    prayerAnchor = "ASR",
                    prayerOffsetMinutes = 15,
                    durationMinutes = 10,
                    projectName = worshipProj
                )
                "quran", "قرآن" -> R.string.tpl_quran to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_quran),
                    scheduledEpochDay = day,
                    prayerAnchor = "FAJR",
                    prayerOffsetMinutes = 20,
                    durationMinutes = 20,
                    projectName = worshipProj
                )
                "workout", "رياضة" -> R.string.tpl_workout to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_workout),
                    scheduledEpochDay = day,
                    startTimeMinutes = 1050,
                    durationMinutes = 30,
                    energyLevel = "HIGH"
                )
                "reading", "قراءة" -> R.string.tpl_reading to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_reading),
                    scheduledEpochDay = day,
                    startTimeMinutes = 1260,
                    durationMinutes = 25,
                    energyLevel = "LOW"
                )
                else -> R.string.tpl_water to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_water),
                    scheduledEpochDay = day,
                    durationMinutes = 5,
                    energyLevel = "LOW"
                )
            }
            repository.saveTask(entity)
            val p = preferencesRepository.preferences.first()
            repository.resolvePrayerAnchoredTasks(getPrayerTimesUseCase(p, LocalDate.ofEpochDay(day)))
            WateeraWidgetUpdater.enqueueRefresh(appContext)
            feedbackBus.emit(appContext.getString(R.string.toast_template_added, appContext.getString(labelRes)))
        }
    }

    fun replanRemaining() = viewModelScope.launch {
        val now = LocalTime.now()
        val moved = repository.replanRemaining(todayEpochDay.value, now.hour * 60 + now.minute)
        feedbackBus.emit(
            if (moved > 0) appContext.getString(R.string.toast_replan_moved, moved)
            else appContext.getString(R.string.toast_replan_none)
        )
    }

    fun rollIncompleteToTomorrow() = viewModelScope.launch {
        val count = repository.rollIncompleteToTomorrow(todayEpochDay.value)
        WateeraWidgetUpdater.enqueueRefresh(appContext)
        feedbackBus.emit(
            if (count > 0) appContext.getString(R.string.toast_rollover_moved, count)
            else appContext.getString(R.string.toast_rollover_none)
        )
    }
}
