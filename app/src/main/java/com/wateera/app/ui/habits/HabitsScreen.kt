package com.wateera.app.ui.habits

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.CountdownEntity
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.HabitLogEntity
import com.wateera.app.core.database.HabitLogStatus
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.theme.LocalGentleMode
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import com.wateera.app.ui.components.WateeraCard

@Composable
fun HabitsScreen(
    prefs: UserPreferences,
    flags: FeatureFlags,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    countdowns: List<CountdownEntity>,
    todayEpochDay: Long,
    onToggleHabit: (HabitEntity, Long, Int) -> Unit,
    onFreezeHabit: (HabitEntity) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onSaveCountdown: (CountdownEntity) -> Unit,
    onDeleteCountdown: (String) -> Unit
) {
    val gentleMode = LocalGentleMode.current
    val semantics = LocalWateeraSemanticColors.current
    val haptic = LocalHapticFeedback.current
    var showAddHabit by remember { mutableStateOf(false) }
    var showAddCountdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("العادات والالتزام", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { showAddHabit = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("عادة جديدة")
                }
            }
        }

        // Optional Light XP Gamification Card
        if (flags.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
            item(key = "xp") {
                val xpInLevel = prefs.xpPoints % 150
                WateeraCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = semantics.warning)
                            Spacer(Modifier.width(8.dp))
                            Text("المستوى ${prefs.level}: ${prefs.rankTitleArEg}", fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(progress = { xpInLevel / 150f }, modifier = Modifier.fillMaxWidth())
                        Text("${prefs.xpPoints} نقطة XP • فاضل ${150 - xpInLevel} للمستوى الجاي", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        items(habits, key = { it.id }) { habit ->
            val todayLog = logs.firstOrNull { it.habitId == habit.id && it.epochDay == todayEpochDay }
            val currentVal = todayLog?.value ?: 0
            val isFrozen = todayLog?.status == HabitLogStatus.FROZEN.name
            val isDone = isFrozen || currentVal >= habit.targetValue
            val habitColor = runCatching { Color(android.graphics.Color.parseColor(habit.colorHex)) }.getOrDefault(MaterialTheme.colorScheme.primary)

            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onToggleHabit(habit, todayEpochDay, 1)
                        }) {
                            Icon(
                                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = null,
                                tint = if (isDone) semantics.success else habitColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(habit.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val subtitle = when {
                                isFrozen -> "السلسلة في الأمان النهاردة — يوم راحة ❄️"
                                habit.type == "QUANTITATIVE" -> "$currentVal / ${habit.targetValue} ${habit.unit}"
                                gentleMode -> if (isDone) "تم بحمد الله اليوم" else "خد وقتك النهاردة"
                                else -> "سلسلة: ${habit.currentStreak} يوم • أعلى: ${habit.bestStreak}"
                            }
                            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (flags.isEnabled(WateeraFeature.STREAK_FREEZE_REST_DAYS) && !isDone && habit.freezeBalance > 0) {
                            IconButton(onClick = { onFreezeHabit(habit) }) {
                                Icon(Icons.Default.AcUnit, contentDescription = "تجميد", tint = semantics.info)
                            }
                        }
                        var confirmDelete by remember(habit.id) { mutableStateOf(false) }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف العادة", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
                        }
                        if (confirmDelete) {
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = { confirmDelete = false },
                                shape = RoundedCornerShape(28.dp),
                                title = { Text("حذف العادة؟") },
                                text = { Text("سيتم حذف «${habit.title}» وسجلها نهائياً.") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        confirmDelete = false
                                        onDeleteHabit(habit.id)
                                    }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") }
                                }
                            )
                        }
                    }

                    // 21-day mini heatmap strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (d in 20 downTo 0) {
                            val day = todayEpochDay - d
                            val dayLog = logs.firstOrNull { it.habitId == habit.id && it.epochDay == day }
                            val cellColor = when {
                                dayLog?.status == HabitLogStatus.FROZEN.name -> semantics.info
                                dayLog != null && dayLog.value >= habit.targetValue -> habitColor
                                dayLog != null && dayLog.value > 0 -> habitColor.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cellColor)
                                    .clickable { onToggleHabit(habit, day, 1) }
                            )
                        }
                    }
                }
            }
        }

        // Event Countdowns
        if (flags.isEnabled(WateeraFeature.EVENT_COUNTDOWNS)) {
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("العد التنازلي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showAddCountdown = true }) { Text("+ مناسبة") }
                }
            }
            items(countdowns, key = { it.id }) { cd ->
                val daysLeft = cd.targetEpochDay - todayEpochDay
                WateeraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(cd.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (daysLeft >= 0) "فاضل $daysLeft يوم" else "عدّى عليه ${-daysLeft} يوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteCountdown(cd.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddHabit) {
        AddHabitDialog(
            onDismiss = { showAddHabit = false },
            onSave = {
                onSaveHabit(it)
                showAddHabit = false
            }
        )
    }

    if (showAddCountdown) {
        AddCountdownDialog(
            todayEpochDay = todayEpochDay,
            onDismiss = { showAddCountdown = false },
            onSave = {
                onSaveCountdown(it)
                showAddCountdown = false
            }
        )
    }
}

@Composable
private fun AddHabitDialog(onDismiss: () -> Unit, onSave: (HabitEntity) -> Unit) {
    var title by remember { mutableStateOf("") }
    var isQuant by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عادة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم العادة") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isQuant, onClick = { isQuant = false }, label = { Text("تم / لم يتم") })
                    FilterChip(selected = isQuant, onClick = { isQuant = true }, label = { Text("كمية (عدد)") })
                }
                if (isQuant) {
                    OutlinedTextField(value = target, onValueChange = { target = it.filter { c -> c.isDigit() } }, label = { Text("الهدف اليومي") }, singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("الوحدة (كوب / صفحة / دقيقة)") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        HabitEntity(
                            title = title.trim(),
                            type = if (isQuant) "QUANTITATIVE" else "BOOLEAN",
                            targetValue = if (isQuant) target.toIntOrNull()?.coerceAtLeast(1) ?: 1 else 1,
                            unit = if (isQuant) unit.trim() else ""
                        )
                    )
                }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AddCountdownDialog(todayEpochDay: Long, onDismiss: () -> Unit, onSave: (CountdownEntity) -> Unit) {
    var title by remember { mutableStateOf("") }
    var daysAhead by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عد تنازلي") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم المناسبة") }, singleLine = true)
                OutlinedTextField(value = daysAhead, onValueChange = { daysAhead = it.filter { c -> c.isDigit() } }, label = { Text("بعد كام يوم؟") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val d = daysAhead.toLongOrNull() ?: 30L
                    onSave(CountdownEntity(title = title.trim(), targetEpochDay = todayEpochDay + d))
                }
            ) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
