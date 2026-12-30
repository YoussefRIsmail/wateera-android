package com.wateera.app.ui.plans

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.core.audio.AmbientTrack
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import com.wateera.app.ui.PomodoroState
import com.wateera.app.ui.components.WateeraCard
import com.wateera.app.ui.components.WateeraTopTabBar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PlansScreen(
    flags: FeatureFlags,
    tasks: List<TaskEntity>,
    prayerTimes: DailyPrayerTimes,
    todayEpochDay: Long,
    pomodoro: PomodoroState,
    onReplan: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: (Int, Boolean) -> Unit,
    onAddFiveMinutes: () -> Unit,
    onAmbientTrack: (AmbientTrack) -> Unit,
    onAmbientVolume: (Float) -> Unit,
    onClearLinkedTask: () -> Unit = {},
    initialSubTab: String? = null,
    navNonce: Int = 0
) {
    val subTabs = buildList {
        if (flags.isEnabled(WateeraFeature.VISUAL_TIMELINE)) add("الخط الزمني")
        if (flags.isEnabled(WateeraFeature.WEEKLY_RECURRING_GRID)) add("الأسبوع")
        if (flags.isEnabled(WateeraFeature.EISENHOWER_MATRIX)) add("الأولويات")
        if (flags.isEnabled(WateeraFeature.POMODORO_AND_AMBIENT)) add("بومودورو")
    }.ifEmpty { listOf("الخط الزمني") }

    var selectedTab by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(initialSubTab, navNonce) {
        if (initialSubTab == "pomodoro") {
            val idx = subTabs.indexOf("بومودورو")
            if (idx >= 0) selectedTab = idx
        }
    }
    val safeTab = selectedTab.coerceIn(0, subTabs.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(subTabs.size) { idx ->
                val isSelected = safeTab == idx
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTab = idx },
                    label = {
                        Text(
                            subTabs[idx],
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        val isPlansRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        AnimatedContent(
            targetState = safeTab,
            transitionSpec = {
                com.wateera.app.ui.theme.WateeraTransitions.subTabTransform(
                    forward = targetState > initialState,
                    isRtl = isPlansRtl
                )
            },
            label = "plansTab"
        ) { activeTab ->
            when (subTabs[activeTab]) {
                "الخط الزمني" -> VisualTimelineTab(tasks, prayerTimes, todayEpochDay, onReplan, onToggleTask)
                "الأسبوع" -> WeeklyGridTab(tasks, todayEpochDay)
                "الأولويات" -> EisenhowerMatrixTab(tasks, onToggleTask)
                "بومودورو" -> PomodoroFocusTab(pomodoro, onTogglePomodoro, onResetPomodoro, onAddFiveMinutes, onAmbientTrack, onAmbientVolume, onClearLinkedTask)
            }
        }
    }
}

@Composable
private fun VisualTimelineTab(
    tasks: List<TaskEntity>,
    prayerTimes: DailyPrayerTimes,
    todayEpochDay: Long,
    onReplan: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit
) {
    val scheduled = remember(tasks, todayEpochDay) {
        tasks.filter { it.scheduledEpochDay == todayEpochDay && it.startTimeMinutes != null }
            .sortedBy { it.startTimeMinutes }
    }
    val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الخط الزمني ليومك", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                FilledTonalButton(onClick = onReplan) {
                    Text("رتّب اللي فاضل")
                }
            }
        }

        // Prayer markers strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(prayerTimes.asList().filter { it.first != "SUNRISE" }) { (_, nameAr, mins) ->
                    WateeraCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            "$nameAr ${DailyPrayerTimes.formatMinutes12h(mins)}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (scheduled.isEmpty()) {
            item {
                WateeraCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "مفيش مهام بوقت محدد النهاردة. أضف مهمة زي «مذاكرة الساعة ${com.wateera.app.core.locale.LocaleHelper.ltrIsolate("5 م ~45د")}» عشان تظهر هنا.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(scheduled.indices.toList(), key = { scheduled[it].id }) { idx ->
                val task = scheduled[idx]
                val start = task.startTimeMinutes ?: 0
                val end = start + task.durationMinutes

                if (idx > 0) {
                    val prevEnd = (scheduled[idx - 1].startTimeMinutes ?: 0) + scheduled[idx - 1].durationMinutes
                    val gap = start - prevEnd
                    if (gap >= 15) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "وقت فاضي ($gap دقيقة)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (nowMinutes in start..end) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
                        Box(Modifier.weight(1f).height(2.dp).background(MaterialTheme.colorScheme.error))
                    }
                }

                WateeraCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleTask(task) },
                    containerColor = if (task.isCompleted) MaterialTheme.colorScheme.surfaceVariant else null
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.width(82.dp)) {
                            Text(DailyPrayerTimes.formatMinutes12h(start), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("${task.durationMinutes} دقيقة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(Modifier.width(3.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (task.projectName.isNotBlank()) {
                                Text("#${task.projectName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyGridTab(tasks: List<TaskEntity>, todayEpochDay: Long) {
    val startOfWeek = remember(todayEpochDay) {
        LocalDate.ofEpochDay(todayEpochDay).with(DayOfWeek.SATURDAY).let {
            if (it.toEpochDay() > todayEpochDay) it.minusDays(7) else it
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items((0..6).toList()) { offset ->
            val day = startOfWeek.plusDays(offset.toLong())
            val dayTasks = tasks.filter { it.scheduledEpochDay == day.toEpochDay() || it.recurrenceRule == "DAILY" }
            val dayName = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("ar"))
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$dayName (${day.dayOfMonth}/${day.monthValue})", fontWeight = FontWeight.Bold)
                        Text("${dayTasks.size} مهام", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    dayTasks.take(4).forEach { t ->
                        Text("• ${t.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun EisenhowerMatrixTab(tasks: List<TaskEntity>, onToggleTask: (TaskEntity) -> Unit) {
    val semantics = LocalWateeraSemanticColors.current
    val active = tasks.filter { !it.isCompleted }
    val today = LocalDate.now().toEpochDay()
    val q1 = active.filter { it.priority <= 2 && (it.deadlineEpochDay != null && it.deadlineEpochDay <= today + 2) }
    val q2 = active.filter { it.priority <= 2 && it !in q1 }
    val q3 = active.filter { it.priority > 2 && (it.deadlineEpochDay != null && it.deadlineEpochDay <= today + 2) }
    val q4 = active.filter { it !in q1 && it !in q2 && it !in q3 }
    val errorColor = MaterialTheme.colorScheme.error
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("مصفوفة الأولويات (Eisenhower)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        items(
            listOf(
                Triple("مهم وعاجل (اعمله فوراً)", errorColor, q1),
                Triple("مهم وغير عاجل (خططله)", semantics.info, q2),
                Triple("عاجل وأقل أهمية (فوّضه)", semantics.warning, q3),
                Triple("غير مهم وغير عاجل (أجّله)", mutedColor, q4)
            )
        ) { (title, color, list) ->
            WateeraCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = color.copy(alpha = 0.08f)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$title (${list.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
                    if (list.isEmpty()) {
                        Text("فاضي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        list.forEach { t ->
                            Text(
                                "○ ${t.title}",
                                modifier = Modifier.fillMaxWidth().clickable { onToggleTask(t) }.padding(vertical = 3.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PomodoroFocusTab(
    pomodoro: PomodoroState,
    onToggle: () -> Unit,
    onReset: (Int, Boolean) -> Unit,
    onAddFive: () -> Unit,
    onAmbientTrack: (AmbientTrack) -> Unit,
    onAmbientVolume: (Float) -> Unit,
    onClearLinkedTask: () -> Unit = {}
) {
    val progress = if (pomodoro.totalSeconds == 0) 0f else pomodoro.remainingSeconds.toFloat() / pomodoro.totalSeconds.toFloat()
    val mins = pomodoro.remainingSeconds / 60
    val secs = pomodoro.remainingSeconds % 60

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                if (pomodoro.isBreak) "وقت البريك والراحة" else "جلسة تركيز عميق",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        if (pomodoro.linkedTaskTitle.isNotBlank()) {
            item(key = "linked_task_badge") {
                FilterChip(
                    selected = true,
                    onClick = onClearLinkedTask,
                    label = {
                        Text(
                            androidx.compose.ui.res.stringResource(
                                com.wateera.app.R.string.pomodoro_linked_task,
                                pomodoro.linkedTaskTitle
                            ),
                            maxLines = 1
                        )
                    }
                )
            }
        }
        item {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp
                )
                Text(
                    "%02d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onToggle) {
                    Icon(if (pomodoro.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (pomodoro.isRunning) "إيقاف" else "ابدأ")
                }
                OutlinedButton(onClick = onAddFive) { Text("+5 دقايق") }
                OutlinedButton(onClick = { onReset(25, false) }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !pomodoro.isBreak && pomodoro.totalSeconds == 1500, onClick = { onReset(25, false) }, label = { Text("25 د") })
                FilterChip(selected = !pomodoro.isBreak && pomodoro.totalSeconds == 3000, onClick = { onReset(50, false) }, label = { Text("50 د") })
                FilterChip(selected = pomodoro.isBreak, onClick = { onReset(5, true) }, label = { Text("بريك 5 د") })
            }
        }
        item {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("أصوات هادية أوفلاين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AmbientTrack.entries.forEach { track ->
                            FilterChip(
                                selected = pomodoro.ambientTrack == track,
                                onClick = { onAmbientTrack(track) },
                                label = { Text(androidx.compose.ui.res.stringResource(track.labelRes), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Slider(
                        value = pomodoro.ambientVolume,
                        onValueChange = onAmbientVolume,
                        valueRange = 0f..1f
                    )
                }
            }
        }
    }
}
