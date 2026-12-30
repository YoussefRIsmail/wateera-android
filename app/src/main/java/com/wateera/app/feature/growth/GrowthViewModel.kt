package com.wateera.app.feature.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.audio.AmbientAudioPlayer
import com.wateera.app.core.audio.AmbientTrack
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.repository.WateeraRepository
import com.wateera.app.core.time.TodayDateProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Focused ViewModel for Growth hub: Smart Notebook, Roadmaps, Milestones -> Today promotion,
 * Learning Resources, and Ambient Audio focus playback.
 */
@HiltViewModel
class GrowthViewModel @Inject constructor(
    private val repository: WateeraRepository,
    private val ambientAudioPlayer: AmbientAudioPlayer,
    private val todayDateProvider: TodayDateProvider
) : ViewModel() {

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roadmaps: StateFlow<List<RoadmapEntity>> = repository.roadmaps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestones: StateFlow<List<MilestoneEntity>> = repository.milestones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resources: StateFlow<List<LearningResourceEntity>> = repository.resources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun parseBlocks(json: String): List<NoteBlock> = repository.parseBlocks(json)

    fun saveNote(note: NoteEntity, blocks: List<NoteBlock>) = viewModelScope.launch {
        repository.saveNote(note, blocks)
    }

    fun deleteNote(id: String) = viewModelScope.launch {
        repository.deleteNote(id)
    }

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
        repository.saveTask(
            TaskEntity(
                title = milestone.title,
                scheduledEpochDay = todayDateProvider.todayEpochDay.value,
                projectName = roadmap.title,
                durationMinutes = 30
            )
        )
    }

    fun saveResource(resource: LearningResourceEntity) = viewModelScope.launch {
        repository.saveResource(resource)
    }

    fun deleteResource(id: String) = viewModelScope.launch {
        repository.deleteResource(id)
    }

    fun setAmbientTrack(track: AmbientTrack) = ambientAudioPlayer.play(track)
    fun setAmbientVolume(volume: Float) = ambientAudioPlayer.setVolume(volume)

    override fun onCleared() {
        super.onCleared()
        ambientAudioPlayer.stop()
    }
}
