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

    val hour = LocalTime.now().hour
    val greeting = when (prefs.localeMode) {
        AppLocaleMode.EGYPTIAN -> when (hour) {
            in 4..11 -> "صباح الفل يا ${prefs.nickname}، يومك رايق النهاردة"
            in 12..16 -> "نهارك سعيد يا ${prefs.nickname}، كمّل على وتيرتك"
            in 17..21 -> "مساء الفل يا ${prefs.nickname}، قرّبنا نخلص اليوم"
            else -> "تصبح على خير يا ${prefs.nickname}، ريّح بالك"
        }
        AppLocaleMode.MSA -> when (hour) {
            in 4..11 -> "صباح الخير ${prefs.nickname}، نتمنى لك يوماً مثمراً"
            in 12..17 -> "مساء الخير ${prefs.nickname}، استمر بوتيرة هادئة"
            else -> "ليلة هادئة ${prefs.nickname}، استرح جيداً"
        }
        AppLocaleMode.ENGLISH -> when (hour) {
            in 4..11 -> "Good morning ${prefs.nickname}, ready for a calm day"
            in 12..17 -> "Good afternoon ${prefs.nickname}, keep a steady pace"
            else -> "Good evening ${prefs.nickname}, wrap up gently"
        }
    }

    val isArabic = prefs.localeMode != AppLocaleMode.ENGLISH
    val gregDate = today.format(DateTimeFormatter.ofPattern("EEEE، d MMMM", if (isArabic) Locale("ar") else Locale.ENGLISH))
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (flags.isEnabled(WateeraFeature.GLOBAL_FTS_SEARCH_TRASH)) {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                }
            }
        }

        // Expressive V3.1.2 Hero Card (Localized Prayer Name + Harmonized Gradient + Round Completion Ring)
        item(key = "progress") {
            val heroBrush = androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.secondaryContainer
                )
            )
            val heroFg = MaterialTheme.colorScheme.onPrimaryContainer
            val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
            val nextPrayerInfo = prayerTimes?.nextPrayer(nowMin)
            val localizedPrayerName = nextPrayerInfo?.let { (key, arName, _) ->
                if (isArabic) arName else when (key.uppercase(Locale.ROOT)) {
                    "FAJR" -> "Fajr"
                    "SUNRISE" -> "Sunrise"
                    "DHUHR" -> "Dhuhr"
                    "ASR" -> "Asr"
                    "MAGHRIB" -> "Maghrib"
                    "ISHA" -> "Isha"
                    else -> arName
                }
            }
            val minutesLeft = nextPrayerInfo?.let { (it.third - nowMin).coerceAtLeast(0) } ?: 0
            val hoursLeft = minutesLeft / 60
            val minsRem = minutesLeft % 60
            val countdownLabel = if (isArabic) {
                if (hoursLeft > 0) "${hoursLeft} س ${minsRem} د" else "${minsRem} د"
            } else {
                if (hoursLeft > 0) "${hoursLeft}h ${minsRem}m" else "${minsRem}m"
            }
            val pct = (progress * 100).toInt()

            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = com.wateera.app.core.theme.WateeraDesignTokens.HeroCardShape,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                )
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
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                if (todayTasks.isNotEmpty() && completedCount == todayTasks.size) {
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.all_tasks_done)
                                } else {
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_progress_label, completedCount, todayTasks.size)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = heroFg
                            )
                            if (localizedPrayerName != null) {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.today_next_prayer, localizedPrayerName, countdownLabel),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Medium,
                                    color = heroFg.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                if (isArabic) "${prefs.cityName}  •  المستوى ${prefs.level} (${prefs.xpPoints} XP)"
                                else "${prefs.cityName}  •  Lv.${prefs.level} (${prefs.xpPoints} XP)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = heroFg.copy(alpha = 0.78f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                strokeWidth = 6.dp,
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                            Text(
                                "$pct%",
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
                        "اليوم مزحوم شوية ($totalPlannedMin د)",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantics.onWarningContainer
                    )
                    TextButton(onClick = onReplan) {
                        Text("رتّب اللي فاضل", color = semantics.onWarningContainer)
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
                            Text("تخطيط الصبح", style = MaterialTheme.typography.labelLarge)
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
                            Text("قفل اليوم", style = MaterialTheme.typography.labelLarge)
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
                            Text("أهم 3 حاجات النهاردة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                                Text(task.title, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // Quick Templates Drawer
        item(key = "templates") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("صلوات", "أذكار", "قرآن", "رياضة", "قراءة", "شرب مياه")) { tpl ->
                    AssistChip(onClick = { onApplyTemplate(tpl) }, label = { Text("+ $tpl") })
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
                            label = { Text("الكل") }
                        )
                    }
                    items(EnergyLevel.entries) { level ->
                        FilterChip(
                            selected = energyFilter == level,
                            onClick = { energyFilter = if (energyFilter == level) null else level },
                            label = { Text(level.labelArEg) }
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
                    Text("مهام يومك", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = prefs.groupByPrayerIntervals,
                        onClick = { onToggleGroupByPrayer(!prefs.groupByPrayerIntervals) },
                        label = { Text("تقسيم بالصلوات") }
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
                        "مفيش وراك حاجة دلوقتي.. خدلك نفس وروق! 🌿",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(
                items = filteredTasks,
                key = { it.id },
                contentType = { "task" }
            ) { task ->
                Column(modifier = Modifier.animateItem()) {
                    WateeraTaskCard(
                        task = task,
                        onToggleComplete = { onToggleTask(task) },
                        onSnooze = { onSnoozeTask(task) },
                        onDelete = { onDeleteTask(task.id) },
                        onClick = { onToggleTask(task) }
                    )
                    if (!task.isCompleted && flags.isEnabled(WateeraFeature.POMODORO_AND_AMBIENT)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onStartFocus(task) }) {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.task_start_focus),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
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
