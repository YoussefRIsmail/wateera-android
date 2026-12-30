package com.wateera.app.ui.today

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.EnergyLevel
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.PrayerEngine
import com.wateera.app.core.preferences.AppLocaleMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.theme.LocalGentleMode
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import com.wateera.app.ui.components.MorningEveningRitualSheet
import com.wateera.app.ui.components.WateeraCard
import com.wateera.app.ui.components.WateeraTaskCard
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    prefs: UserPreferences,
    flags: FeatureFlags,
    tasks: List<TaskEntity>,
    todayEpochDay: Long,
    onToggleTask: (TaskEntity) -> Unit,
    onSnoozeTask: (TaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onApplyTemplate: (String) -> Unit,
    onToggleGroupByPrayer: (Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onRollToTomorrow: () -> Unit,
    onSaveReflection: (String) -> Unit,
    onReplan: () -> Unit,
    prayerTimes: com.wateera.app.core.prayer.DailyPrayerTimes? = null,
    onStartFocus: (TaskEntity) -> Unit = {}
) {
    val gentleMode = LocalGentleMode.current
    val semantics = LocalWateeraSemanticColors.current
    val today = remember { LocalDate.now() }
    val todayTasks = remember(tasks, todayEpochDay) {
        tasks.filter { it.scheduledEpochDay == todayEpochDay || (it.scheduledEpochDay == null && !it.isCompleted) }
    }
    val pendingTasks = remember(todayTasks) { todayTasks.filter { !it.isCompleted } }
    val completedCount = todayTasks.count { it.isCompleted }
    val progress = if (todayTasks.isEmpty()) 0f else completedCount.toFloat() / todayTasks.size.toFloat()
    val topThree = remember(todayTasks) { todayTasks.filter { it.isTopThree }.take(3) }

    var showMorningSheet by remember { mutableStateOf(false) }
    var showEveningSheet by remember { mutableStateOf(false) }
    var energyFilter by remember { mutableStateOf<EnergyLevel?>(null) }

    val activeLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val isArabic = activeLocale.language.startsWith("ar", ignoreCase = true)
    val defaultNick = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.default_nickname)
    val displayNickname = if (prefs.nickname.isBlank() || prefs.nickname == "بطل") defaultNick else prefs.nickname

    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 4..11 -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.greeting_morning, displayNickname)
        in 12..16 -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.greeting_afternoon, displayNickname)
        in 17..21 -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.greeting_evening, displayNickname)
        else -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.greeting_night, displayNickname)
    }

    val gregDate = today.format(
        DateTimeFormatter.ofPattern(
            if (isArabic) "EEEE، d MMMM" else "EEEE, d MMMM",
            activeLocale
        )
    )
    val hijriDate = PrayerEngine.formatHijriDate(today, prefs.hijriOffsetDays, isArabic)
    val totalPlannedMin = pendingTasks.sumOf { it.durationMinutes }
    val overbooked = !gentleMode && totalPlannedMin > prefs.dailyCapacityMinutes

    val filteredTasks = remember(todayTasks, energyFilter) {
        if (energyFilter == null) todayTasks
        else todayTasks.filter { it.energyLevel == energyFilter?.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Search
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(greeting, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$gregDate  •  $hijriDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                if (flags.isEnabled(WateeraFeature.GLOBAL_FTS_SEARCH_TRASH)) {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.search_tab_instant)
                        )
                    }
                }
            }
        }

        // Expressive Pro Hero Card (Canvas Progress Ring + Countdown Row + Lv/XP Pill)
        item(key = "progress") {
            val heroBrush = androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                )
            )
            val heroFg = MaterialTheme.colorScheme.onSurface
            val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
            val nextPrayerInfo = prayerTimes?.nextPrayer(nowMin)
            val localizedPrayerName = nextPrayerInfo?.let { (key, arName, _) ->
                when (key.uppercase(Locale.ROOT)) {
                    "FAJR" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_fajr)
                    "SUNRISE" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_sunrise)
                    "DHUHR" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_dhuhr)
                    "ASR" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_asr)
                    "MAGHRIB" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_maghrib)
                    "ISHA" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_isha)
                    else -> arName
                }
            }
            val minutesLeft = nextPrayerInfo?.let { (it.third - nowMin).coerceAtLeast(0) } ?: 0
            val hoursLeft = minutesLeft / 60
            val minsRem = minutesLeft % 60
            val countdownLabel = if (hoursLeft > 0) {
                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_duration_hm, hoursLeft, minsRem)
            } else {
                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_duration_m, minsRem)
            }
            val pct = (progress * 100).toInt()
            val ringPrimary = MaterialTheme.colorScheme.primary
            val ringTrack = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            val cityDisplay = com.wateera.app.core.prayer.CityCatalog.cities
                .firstOrNull { it.nameAr == prefs.cityName || it.nameEn.equals(prefs.cityName, ignoreCase = true) }
                ?.let { if (isArabic) it.nameAr else it.nameEn } ?: prefs.cityName

            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                if (todayTasks.isNotEmpty() && completedCount == todayTasks.size) {
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.all_tasks_done)
                                } else {
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_progress_label, completedCount, todayTasks.size)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = heroFg,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            if (localizedPrayerName != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WbSunny,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_next_prayer, localizedPrayerName, countdownLabel),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Medium,
                                        color = heroFg.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    androidx.compose.ui.res.stringResource(
                                        com.wateera.app.R.string.today_hero_meta,
                                        cityDisplay,
                                        prefs.level,
                                        prefs.xpPoints
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.size(72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 7.dp.toPx(),
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                                drawArc(
                                    color = ringTrack,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    color = ringPrimary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Text(
                                com.wateera.app.core.locale.LocaleHelper.ltrIsolate("$pct%"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = heroFg
                            )
                        }
                    }
                }
            }
        }

        if (overbooked) {
            item(key = "overbooked_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(semantics.warningContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_overbooked, totalPlannedMin),
                        style = MaterialTheme.typography.labelMedium,
                        color = semantics.onWarningContainer,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    TextButton(onClick = onReplan) {
                        Text(
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_replan_btn),
                            color = semantics.onWarningContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Morning / Evening Rituals strip
        if (flags.isEnabled(WateeraFeature.MORNING_EVENING_RITUALS)) {
            item(key = "rituals") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WateeraCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showMorningSheet = true },
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_ritual_morning),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                    WateeraCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEveningSheet = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_ritual_evening),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Top 3 Focus Card
        if (topThree.isNotEmpty()) {
            item(key = "top3") {
                WateeraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = semantics.warning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_top_three),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        topThree.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleTask(task) }
                                    .padding(vertical = 4.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (task.isCompleted) semantics.success else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Templates Drawer
        item(key = "templates") {
            val templates = listOf(
                "prayers" to com.wateera.app.R.string.tpl_prayers,
                "athkar" to com.wateera.app.R.string.tpl_athkar,
                "quran" to com.wateera.app.R.string.tpl_quran,
                "workout" to com.wateera.app.R.string.tpl_workout,
                "reading" to com.wateera.app.R.string.tpl_reading,
                "water" to com.wateera.app.R.string.tpl_water
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(templates, key = { it.first }) { (tplKey, labelRes) ->
                    AssistChip(
                        onClick = { onApplyTemplate(tplKey) },
                        label = { Text("+ ${androidx.compose.ui.res.stringResource(labelRes)}", maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        // Optional Energy Monitor filter
        if (flags.isEnabled(WateeraFeature.ENERGY_MONITOR)) {
            item(key = "energy") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = energyFilter == null,
                            onClick = { energyFilter = null },
                            label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_filter_all)) }
                        )
                    }
                    items(EnergyLevel.entries, key = { it.name }) { level ->
                        val labelRes = when (level) {
                            EnergyLevel.LOW -> com.wateera.app.R.string.energy_low
                            EnergyLevel.MEDIUM -> com.wateera.app.R.string.energy_medium
                            EnergyLevel.HIGH -> com.wateera.app.R.string.energy_high
                        }
                        FilterChip(
                            selected = energyFilter == level,
                            onClick = { energyFilter = if (energyFilter == level) null else level },
                            label = { Text(androidx.compose.ui.res.stringResource(labelRes), maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }

        // Optional Prayer Interval grouping switch chip
        if (flags.isEnabled(WateeraFeature.PRAYER_ANCHORED_TASKS)) {
            item(key = "group_toggle") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_tasks_heading),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FilterChip(
                        selected = prefs.groupByPrayerIntervals,
                        onClick = { onToggleGroupByPrayer(!prefs.groupByPrayerIntervals) },
                        label = {
                            Text(
                                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_group_by_prayer),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }
        }

        // Empty state or task list
        if (filteredTasks.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_empty_calm),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val showFocusBtn = flags.isEnabled(WateeraFeature.POMODORO_AND_AMBIENT)
            items(
                items = filteredTasks,
                key = { it.id },
                contentType = { "task" }
            ) { task ->
                WateeraTaskCard(
                    task = task,
                    onToggleComplete = { onToggleTask(task) },
                    onSnooze = { onSnoozeTask(task) },
                    onDelete = { onDeleteTask(task.id) },
                    onClick = { onToggleTask(task) },
                    onStartFocus = if (!task.isCompleted && showFocusBtn) {
                        { onStartFocus(task) }
                    } else null,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    if (showMorningSheet) {
        MorningEveningRitualSheet(
            isMorning = true,
            pendingTasks = pendingTasks,
            completedCount = completedCount,
            dailyCapacityMinutes = prefs.dailyCapacityMinutes,
            onDismiss = { showMorningSheet = false },
            onRollToTomorrow = onRollToTomorrow,
            onSaveReflection = onSaveReflection
        )
    }

    if (showEveningSheet) {
        MorningEveningRitualSheet(
            isMorning = false,
            pendingTasks = pendingTasks,
            completedCount = completedCount,
            dailyCapacityMinutes = prefs.dailyCapacityMinutes,
            onDismiss = { showEveningSheet = false },
            onRollToTomorrow = onRollToTomorrow,
            onSaveReflection = onSaveReflection
        )
    }
}
