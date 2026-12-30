package com.wateera.app.ui.hubs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.CountdownEntity
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.HabitLogEntity
import com.wateera.app.core.database.WorshipLogEntity
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.theme.WateeraDesignTokens
import com.wateera.app.core.theme.withTabularNumbers
import com.wateera.app.ui.components.WateeraCard
import com.wateera.app.ui.components.WateeraTopTabBar
import com.wateera.app.ui.habits.HabitsScreen
import com.wateera.app.ui.worship.WorshipScreen

/**
 * V3 Rhythm Hub (`الإيقاع`): unifies Habits, Worship, and a clean digital Tasbeeh counter.
 */
@Composable
fun RhythmScreen(
    prefs: UserPreferences,
    flags: FeatureFlags,
    prayerTimes: DailyPrayerTimes,
    worshipLog: WorshipLogEntity?,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    countdowns: List<CountdownEntity>,
    todayEpochDay: Long,
    onToggleHabit: (HabitEntity, Long, Int) -> Unit,
    onFreezeHabit: (HabitEntity) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onSaveCountdown: (CountdownEntity) -> Unit,
    onDeleteCountdown: (String) -> Unit,
    onUpdateWorship: ((WorshipLogEntity) -> WorshipLogEntity) -> Unit,
    onSetExcusedPause: (Boolean) -> Unit,
    onSetKhatmahDays: (Int) -> Unit,
    onSetQadaTotal: (Int) -> Unit,
    onSetRamadanMode: (Boolean) -> Unit,
    initialSubTab: String? = null,
    navNonce: Int = 0
) {
    val habitsLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.nav_habits)
    val worshipLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.nav_worship)
    val tasbeehLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.rhythm_tab_tasbeeh)
    val subTabs = buildList {
        if (flags.isEnabled(WateeraFeature.HABIT_TRACKER_HEATMAP)) add("habits" to habitsLabel)
        if (flags.isEnabled(WateeraFeature.PRAYER_TIMES_QIBLA) ||
            flags.isEnabled(WateeraFeature.SALAH_QADA_EXCUSED_TRACKER) ||
            flags.isEnabled(WateeraFeature.ATHKAR_AND_KHATMAH)
        ) add("worship" to worshipLabel)
        add("tasbeeh" to tasbeehLabel)
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(initialSubTab, navNonce) {
        if (!initialSubTab.isNullOrBlank()) {
            val idx = subTabs.indexOfFirst { it.first == initialSubTab }
            if (idx >= 0) selectedIndex = idx
        }
    }
    val safeIndex = selectedIndex.coerceIn(0, subTabs.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        WateeraTopTabBar(
            tabs = subTabs.map { it.second },
            selectedIndex = safeIndex,
            onSelectTab = { selectedIndex = it }
        )

        val isRhythmRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        AnimatedContent(
            targetState = safeIndex,
            transitionSpec = {
                com.wateera.app.ui.theme.WateeraTransitions.subTabTransform(
                    forward = targetState > initialState,
                    isRtl = isRhythmRtl
                )
            },
            label = "rhythmHubTab"
        ) { activeIdx ->
            when (subTabs[activeIdx].first) {
                "habits" -> HabitsScreen(
                    prefs = prefs,
                    flags = flags,
                    habits = habits,
                    logs = logs,
                    countdowns = countdowns,
                    todayEpochDay = todayEpochDay,
                    onToggleHabit = onToggleHabit,
                    onFreezeHabit = onFreezeHabit,
                    onSaveHabit = onSaveHabit,
                    onDeleteHabit = onDeleteHabit,
                    onSaveCountdown = onSaveCountdown,
                    onDeleteCountdown = onDeleteCountdown
                )
                "worship" -> WorshipScreen(
                    prefs = prefs,
                    flags = flags,
                    prayerTimes = prayerTimes,
                    worshipLog = worshipLog,
                    onUpdateWorship = onUpdateWorship,
                    onSetExcusedPause = onSetExcusedPause,
                    onSetKhatmahDays = onSetKhatmahDays,
                    onSetQadaTotal = onSetQadaTotal,
                    onSetRamadanMode = onSetRamadanMode
                )
                else -> DigitalTasbeehPane()
            }
        }
    }
}

@Composable
private fun DigitalTasbeehPane() {
    val haptic = LocalHapticFeedback.current
    val phrases = listOf(
        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_phrase_1),
        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_phrase_2),
        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_phrase_3),
        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_phrase_4),
        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_phrase_5)
    )
    var selectedPhraseIdx by remember { mutableIntStateOf(0) }
    val selectedPhrase = phrases.getOrElse(selectedPhraseIdx) { phrases.first() }
    var count by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(33) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "tasbeeh_phrases") {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        listOf(33, 99, 100).forEach { goal ->
                            FilterChip(
                                selected = target == goal,
                                onClick = { target = goal },
                                label = {
                                    Text(
                                        "$goal",
                                        style = MaterialTheme.typography.labelLarge.withTabularNumbers()
                                    )
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        phrases.take(3).forEachIndexed { idx, p ->
                            FilterChip(
                                selected = selectedPhraseIdx == idx,
                                onClick = { selectedPhraseIdx = idx; count = 0 },
                                label = { Text(p, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        phrases.drop(3).forEachIndexed { offset, p ->
                            val idx = 3 + offset
                            FilterChip(
                                selected = selectedPhraseIdx == idx,
                                onClick = { selectedPhraseIdx = idx; count = 0 },
                                label = { Text(p, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "tasbeeh_counter") {
            val gradient = Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
            )
            Surface(
                modifier = Modifier
                    .size(210.dp)
                    .clip(CircleShape)
                    .clickable {
                        count++
                        haptic.performHapticFeedback(
                            if (count % target == 0) HapticFeedbackType.LongPress
                            else HapticFeedbackType.TextHandleMove
                        )
                    },
                shape = CircleShape,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(gradient),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$count",
                            style = MaterialTheme.typography.displaySmall.withTabularNumbers(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            selectedPhrase,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_target, target),
                            style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f)
                        )
                    }
                }
            }
        }

        item(key = "tasbeeh_reset") {
            OutlinedButton(
                onClick = { count = 0 },
                shape = WateeraDesignTokens.ChipPillShape
            ) {
                Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.tasbeeh_reset))
            }
        }
    }
}
