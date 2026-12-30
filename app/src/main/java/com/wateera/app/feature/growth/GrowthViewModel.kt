package com.wateera.app.feature.growth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.R
import com.wateera.app.core.audio.AmbientAudioPlayer
import com.wateera.app.core.audio.AmbientTrack
import com.wateera.app.core.common.UiFeedbackBus
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.NoteLinkEntity
import com.wateera.app.core.database.PomodoroSessionEntity
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.export.NoteExporter
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.repository.WateeraRepository
import com.wateera.app.core.time.TodayDateProvider
import com.wateera.app.ui.PomodoroState
import com.wateera.app.widgets.WateeraWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Authoritative state & action owner for all Growth features:
 * Monotonic Pomodoro Focus Timer + Ambient Audio, Smart Notebook + Backlinks,
 * Goal Roadmaps + duplicate-safe Milestone -> Today promotion, and Learning Resources.
 */
@HiltViewModel
class GrowthViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: WateeraRepository,
    private val preferencesRepository: PreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val ambientAudioPlayer: AmbientAudioPlayer,
    private val todayDateProvider: TodayDateProvider,
    private val feedbackBus: UiFeedbackBus
) : ViewModel() {

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roadmaps: StateFlow<List<RoadmapEntity>> = repository.roadmaps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestones: StateFlow<List<MilestoneEntity>> = repository.milestones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resources: StateFlow<List<LearningResourceEntity>> = repository.resources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pomodoro = MutableStateFlow(PomodoroState())
    val pomodoro: StateFlow<PomodoroState> = _pomodoro.asStateFlow()
    private var pomodoroJob: Job? = null
    private var pomodoroEndElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            val p = preferencesRepository.preferences.first()
            _pomodoro.value = _pomodoro.value.copy(
                totalSeconds = p.pomodoroWorkMinutes * 60,
                remainingSeconds = p.pomodoroWorkMinutes * 60
            )
        }
    }

    // Notebook & Backlinks
    fun parseBlocks(json: String): List<NoteBlock> = repository.parseBlocks(json)

    fun observeBacklinks(title: String, noteId: String): Flow<List<NoteLinkEntity>> =
        repository.observeBacklinks(title, noteId)

    fun saveNote(note: NoteEntity, blocks: List<NoteBlock>) = viewModelScope.launch {
        repository.saveNote(note, blocks)
    }

    fun deleteNote(id: String) = viewModelScope.launch {
        repository.deleteNote(id)
        feedbackBus.emit(appContext.getString(R.string.toast_moved_to_trash))
    }

    suspend fun getOrCreateDailyNote(epochDay: Long = todayDateProvider.todayEpochDay.value): NoteEntity =
        repository.getOrCreateDailyNote(epochDay)

    fun exportNoteAndShare(context: Context, note: NoteEntity, asPdf: Boolean) {
        viewModelScope.launch {
            val blocks = repository.parseBlocks(note.blocksJson)
            val file = withContext(Dispatchers.IO) {
                if (asPdf) NoteExporter.exportPdfFile(context, note, blocks)
                else NoteExporter.exportMarkdownFile(context, note, blocks)
            }
            shareFile(context, file, if (asPdf) "application/pdf" else "text/markdown")
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.app_name))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // Roadmaps, Milestones & Learning Resources
    fun saveRoadmap(roadmap: RoadmapEntity) = viewModelScope.launch {
        repository.saveRoadmap(roadmap)
    }

    fun deleteRoadmap(id: String) = viewModelScope.launch {
        repository.deleteRoadmap(id)
    }

    fun saveMilestone(milestone: MilestoneEntity) = viewModelScope.launch {
        repository.saveMilestone(milestone)
    }

    fun scheduleMilestoneToday(roadmap: RoadmapEntity, milestone: MilestoneEntity) = viewModelScope.launch {
        val added = repository.promoteMilestoneToToday(
            roadmap = roadmap,
            milestone = milestone,
            todayEpochDay = todayDateProvider.todayEpochDay.value
        )
        if (added) {
            WateeraWidgetUpdater.enqueueRefresh(appContext)
        }
        feedbackBus.emit(appContext.getString(R.string.toast_milestone_added_today, milestone.title))
    }

    fun saveResource(resource: LearningResourceEntity) = viewModelScope.launch {
        repository.saveResource(resource)
    }

    fun deleteResource(id: String) = viewModelScope.launch {
        repository.deleteResource(id)
    }

    // Monotonic Pomodoro Timer + Offline Ambient Audio
    fun togglePomodoro() {
        val current = _pomodoro.value
        if (current.isRunning) {
            pomodoroJob?.cancel()
            _pomodoro.value = current.copy(isRunning = false)
            ambientAudioPlayer.stop()
        } else {
            pomodoroEndElapsedMs = SystemClock.elapsedRealtime() + current.remainingSeconds * 1000L
            _pomodoro.value = current.copy(isRunning = true)
            if (current.ambientTrack != AmbientTrack.NONE) {
                ambientAudioPlayer.play(current.ambientTrack)
            }
            pomodoroJob?.cancel()
            pomodoroJob = viewModelScope.launch {
                while (_pomodoro.value.isRunning) {
                    val remMs = (pomodoroEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    val remSec = ((remMs + 999L) / 1000L).toInt()
                    _pomodoro.value = _pomodoro.value.copy(remainingSeconds = remSec)
                    if (remSec <= 0) break
                    delay(250)
                }
                if (_pomodoro.value.remainingSeconds == 0) {
                    _pomodoro.value = _pomodoro.value.copy(isRunning = false)
                    ambientAudioPlayer.stop()
                    ambientAudioPlayer.playCompletionChime()
                    repository.recordPomodoro(
                        PomodoroSessionEntity(
                            taskId = _pomodoro.value.linkedTaskId,
                            taskTitle = _pomodoro.value.linkedTaskTitle,
                            durationSeconds = _pomodoro.value.totalSeconds,
                            ambientTrack = _pomodoro.value.ambientTrack.name
                        )
                    )
                    val flags = featureFlagRepository.featureFlags.first()
                    if (flags.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
                        preferencesRepository.addXp(30)
                    }
                    feedbackBus.emit(appContext.getString(R.string.toast_pomodoro_done))
                }
            }
        }
    }

    fun resetPomodoro(minutes: Int? = null, isBreak: Boolean = false) {
        pomodoroJob?.cancel()
        ambientAudioPlayer.stop()
        viewModelScope.launch {
            val resolvedMin = minutes ?: preferencesRepository.preferences.first().pomodoroWorkMinutes
            val secs = resolvedMin * 60
            _pomodoro.value = _pomodoro.value.copy(
                totalSeconds = secs,
                remainingSeconds = secs,
                isRunning = false,
                isBreak = isBreak
            )
        }
    }

    fun addFiveMinutesPomodoro() {
        if (_pomodoro.value.isRunning) {
            pomodoroEndElapsedMs += 300_000L
        }
        _pomodoro.value = _pomodoro.value.copy(
            totalSeconds = _pomodoro.value.totalSeconds + 300,
            remainingSeconds = _pomodoro.value.remainingSeconds + 300
        )
    }

    fun setAmbientTrack(track: AmbientTrack) {
        _pomodoro.value = _pomodoro.value.copy(ambientTrack = track)
        if (_pomodoro.value.isRunning) {
            ambientAudioPlayer.play(track)
        }
    }

    fun setAmbientVolume(volume: Float) {
        _pomodoro.value = _pomodoro.value.copy(ambientVolume = volume)
        ambientAudioPlayer.setVolume(volume)
    }

    fun startPomodoroForTask(task: TaskEntity) {
        val durationMin = task.durationMinutes.coerceIn(5, 120)
        val totalSec = durationMin * 60
        pomodoroJob?.cancel()
        _pomodoro.value = _pomodoro.value.copy(
            totalSeconds = totalSec,
            remainingSeconds = totalSec,
            isRunning = false,
            isBreak = false,
            linkedTaskId = task.id,
            linkedTaskTitle = task.title
        )
        togglePomodoro()
    }

    fun clearPomodoroTaskLink() {
        _pomodoro.value = _pomodoro.value.copy(linkedTaskId = null, linkedTaskTitle = "")
    }

    override fun onCleared() {
        super.onCleared()
        ambientAudioPlayer.stop()
    }
}
