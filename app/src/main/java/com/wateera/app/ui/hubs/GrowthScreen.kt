package com.wateera.app.ui.hubs

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.wateera.app.core.audio.AmbientTrack
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.ui.PomodoroState
import com.wateera.app.ui.components.WateeraTopTabBar
import com.wateera.app.ui.notebook.NotebookScreen
import com.wateera.app.ui.plans.PlansScreen
import com.wateera.app.ui.roadmaps.RoadmapsScreen

/**
 * V3 Growth Hub (`النمو`): unifies Plans/Focus Timer, Smart Notebook, and Roadmaps/Goals.
 */
@Composable
fun GrowthScreen(
    flags: FeatureFlags,
    tasks: List<TaskEntity>,
    prayerTimes: DailyPrayerTimes,
    todayEpochDay: Long,
    pomodoro: PomodoroState,
    notes: List<NoteEntity>,
    roadmaps: List<RoadmapEntity>,
    milestones: List<MilestoneEntity>,
    resources: List<LearningResourceEntity>,
    parseBlocks: (String) -> List<NoteBlock>,
    onReplan: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: (Int, Boolean) -> Unit,
    onAddFiveMinutes: () -> Unit,
    onAmbientTrack: (AmbientTrack) -> Unit,
    onAmbientVolume: (Float) -> Unit,
    onSaveNote: (NoteEntity, List<NoteBlock>) -> Unit,
    onDeleteNote: (String) -> Unit,
    onGetOrCreateDailyNote: suspend () -> NoteEntity,
    onExportNote: (Context, NoteEntity, Boolean) -> Unit,
    onSaveRoadmap: (RoadmapEntity) -> Unit,
    onDeleteRoadmap: (String) -> Unit,
    onSaveMilestone: (MilestoneEntity) -> Unit,
    onSaveResource: (LearningResourceEntity) -> Unit,
    onDeleteResource: (String) -> Unit,
    onClearLinkedTask: () -> Unit = {},
    onScheduleMilestoneToday: (RoadmapEntity, MilestoneEntity) -> Unit = { _, _ -> },
    onNoteEditingChanged: (Boolean) -> Unit = {},
    initialSubTab: String? = null,
    navNonce: Int = 0
) {
    val plansLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.nav_plans)
    val notebookLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.nav_notebook)
    val roadmapsLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.nav_roadmaps)
    val subTabs = buildList {
        if (flags.isEnabled(WateeraFeature.VISUAL_TIMELINE) ||
            flags.isEnabled(WateeraFeature.WEEKLY_RECURRING_GRID) ||
            flags.isEnabled(WateeraFeature.EISENHOWER_MATRIX) ||
            flags.isEnabled(WateeraFeature.POMODORO_AND_AMBIENT)
        ) add("plans" to plansLabel)
        if (flags.isEnabled(WateeraFeature.RICH_BLOCK_NOTEBOOK)) add("notebook" to notebookLabel)
        if (flags.isEnabled(WateeraFeature.GOAL_ROADMAPS_KANBAN) ||
            flags.isEnabled(WateeraFeature.LEARNING_RESOURCES_HUB)
        ) add("roadmaps" to roadmapsLabel)
    }.ifEmpty { listOf("plans" to plansLabel) }

    var selectedIndex by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(initialSubTab, navNonce) {
        val target = when (initialSubTab) {
            "pomodoro", "plans" -> "plans"
            "notebook" -> "notebook"
            "roadmaps", "resources" -> "roadmaps"
            else -> null
        }
        if (target != null) {
            val idx = subTabs.indexOfFirst { it.first == target }
            if (idx >= 0) selectedIndex = idx
        }
    }
    val safeIndex = selectedIndex.coerceIn(0, subTabs.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (subTabs.size > 1) {
            WateeraTopTabBar(
                tabs = subTabs.map { it.second },
                selectedIndex = safeIndex,
                onSelectTab = { selectedIndex = it }
            )
        }

        val isGrowthRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        AnimatedContent(
            targetState = safeIndex,
            transitionSpec = {
                com.wateera.app.ui.theme.WateeraTransitions.subTabTransform(
                    forward = targetState > initialState,
                    isRtl = isGrowthRtl
                )
            },
            label = "growthHubTab"
        ) { activeIdx ->
            when (subTabs[activeIdx].first) {
                "plans" -> PlansScreen(
                    flags = flags,
                    tasks = tasks,
                    prayerTimes = prayerTimes,
                    todayEpochDay = todayEpochDay,
                    pomodoro = pomodoro,
                    onReplan = onReplan,
                    onToggleTask = onToggleTask,
                    onTogglePomodoro = onTogglePomodoro,
                    onResetPomodoro = onResetPomodoro,
                    onAddFiveMinutes = onAddFiveMinutes,
                    onAmbientTrack = onAmbientTrack,
                    onAmbientVolume = onAmbientVolume,
                    onClearLinkedTask = onClearLinkedTask,
                    initialSubTab = if (initialSubTab == "pomodoro") "pomodoro" else null,
                    navNonce = navNonce
                )
                "notebook" -> NotebookScreen(
                    flags = flags,
                    notes = notes,
                    parseBlocks = parseBlocks,
                    onSaveNote = onSaveNote,
                    onDeleteNote = onDeleteNote,
                    onGetOrCreateDailyNote = onGetOrCreateDailyNote,
                    onExportNote = onExportNote,
                    onEditingChanged = onNoteEditingChanged
                )
                else -> RoadmapsScreen(
                    roadmaps = roadmaps,
                    milestones = milestones,
                    resources = resources,
                    onSaveRoadmap = onSaveRoadmap,
                    onDeleteRoadmap = onDeleteRoadmap,
                    onSaveMilestone = onSaveMilestone,
                    onSaveResource = onSaveResource,
                    onDeleteResource = onDeleteResource,
                    onScheduleMilestoneToday = onScheduleMilestoneToday
                )
            }
        }
    }
}
