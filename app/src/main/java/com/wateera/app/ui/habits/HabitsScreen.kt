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
        item(key = "habits_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = { showAddHabit = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_new_btn),
                        maxLines = 1,
                        softWrap = false
                    )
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
                            Text(
                                androidx.compose.ui.res.stringResource(
                                    com.wateera.app.R.string.habits_xp_title,
                                    prefs.level,
                                    prefs.rankTitleArEg
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (xpInLevel / 150f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            androidx.compose.ui.res.stringResource(
                                com.wateera.app.R.string.habits_xp_sub,
                                prefs.xpPoints,
                                150 - xpInLevel
                            ),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        items(habits, key = { it.id }, contentType = { "habit" }) { habit ->
            val todayLog = logs.firstOrNull { it.habitId == habit.id && it.epochDay == todayEpochDay }
            val currentVal = todayLog?.value ?: 0
            val targetVal = habit.targetValue.coerceAtLeast(1)
            val isFrozen = todayLog?.status == HabitLogStatus.FROZEN.name
            val isDone = isFrozen || currentVal >= targetVal
            val progressFraction = if (isFrozen) 1f else (currentVal.toFloat() / targetVal.toFloat()).coerceIn(0f, 1f)
            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = progressFraction,
                label = "habitProgress"
            )
            val habitColor = runCatching { Color(android.graphics.Color.parseColor(habit.colorHex)) }
                .getOrDefault(MaterialTheme.colorScheme.primary)
            val checkBg by androidx.compose.animation.animateColorAsState(
                targetValue = if (isDone) semantics.success else habitColor.copy(alpha = 0.14f),
                label = "habitCheckBg"
            )
            val checkTint by androidx.compose.animation.animateColorAsState(
                targetValue = if (isDone) semantics.onSuccess else habitColor,
                label = "habitCheckTint"
            )

            WateeraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (habit.type == "QUANTITATIVE") {
                            // Clear 48dp -/+ controls for quantitative habits
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                androidx.compose.material3.Surface(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .clickable(
                                            enabled = currentVal > 0 && !isFrozen,
                                            role = androidx.compose.ui.semantics.Role.Button
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleHabit(habit, todayEpochDay, -1)
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "−",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentVal > 0 && !isFrozen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                                androidx.compose.material3.Surface(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = checkBg,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onToggleHabit(habit, todayEpochDay, 1)
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.Add,
                                            contentDescription = habit.title,
                                            tint = checkTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // Animated filled circular 48dp check button for boolean habits
                            androidx.compose.material3.Surface(
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = checkBg,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .clickable(role = androidx.compose.ui.semantics.Role.Checkbox) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onToggleHabit(habit, todayEpochDay, 1)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = habit.title,
                                        tint = checkTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    habit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                if (!gentleMode && habit.currentStreak > 0) {
                                    androidx.compose.material3.Surface(
                                        shape = RoundedCornerShape(50),
                                        color = semantics.warningContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            androidx.compose.ui.res.stringResource(
                                                com.wateera.app.R.string.habits_streak_badge,
                                                habit.currentStreak
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = semantics.onWarningContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            val subtitle = when {
                                isFrozen -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_frozen_sub)
                                habit.type == "QUANTITATIVE" -> "${com.wateera.app.core.locale.LocaleHelper.ltrIsolate("$currentVal / $targetVal")} ${habit.unit}"
                                gentleMode -> androidx.compose.ui.res.stringResource(
                                    if (isDone) com.wateera.app.R.string.habits_gentle_done else com.wateera.app.R.string.habits_gentle_pending
                                )
                                else -> androidx.compose.ui.res.stringResource(
                                    com.wateera.app.R.string.habits_streak_sub,
                                    habit.currentStreak,
                                    habit.bestStreak
                                )
                            }
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        if (flags.isEnabled(WateeraFeature.STREAK_FREEZE_REST_DAYS) && !isDone && habit.freezeBalance > 0) {
                            IconButton(onClick = { onFreezeHabit(habit) }) {
                                Icon(
                                    Icons.Default.AcUnit,
                                    contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_freeze_desc),
                                    tint = semantics.info
                                )
                            }
                        }
                        var confirmDelete by remember(habit.id) { mutableStateOf(false) }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_delete_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (confirmDelete) {
                            AlertDialog(
                                onDismissRequest = { confirmDelete = false },
                                shape = RoundedCornerShape(28.dp),
                                title = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_delete_title)) },
                                text = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_delete_msg, habit.title)) },
                                confirmButton = {
                                    TextButton(onClick = {
                                        confirmDelete = false
                                        onDeleteHabit(habit.id)
                                    }) {
                                        Text(
                                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_delete_confirm),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmDelete = false }) {
                                        Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.common_cancel))
                                    }
                                }
                            )
                        }
                    }

                    // Visual progress bar beneath habit title
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (isDone) semantics.success else habitColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )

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
                                dayLog != null && dayLog.value >= targetVal -> habitColor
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
            item(key = "countdowns_header") {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_countdowns_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showAddCountdown = true }) {
                        Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_add_event))
                    }
                }
            }
            items(countdowns, key = { it.id }, contentType = { "countdown" }) { cd ->
                val daysLeft = cd.targetEpochDay - todayEpochDay
                WateeraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(cd.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (daysLeft >= 0) {
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_days_left, daysLeft)
                                } else {
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_days_ago, -daysLeft)
                                },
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
        title = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_dialog_name)) },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isQuant,
                        onClick = { isQuant = false },
                        label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_dialog_bool)) }
                    )
                    FilterChip(
                        selected = isQuant,
                        onClick = { isQuant = true },
                        label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_dialog_quant)) }
                    )
                }
                if (isQuant) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it.filter { c -> c.isDigit() } },
                        label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_dialog_target)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_dialog_unit)) },
                        singleLine = true
                    )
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
            ) { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.common_cancel))
            }
        }
    )
}

@Composable
private fun AddCountdownDialog(todayEpochDay: Long, onDismiss: () -> Unit, onSave: (CountdownEntity) -> Unit) {
    var title by remember { mutableStateOf("") }
    var daysAhead by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_cd_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_cd_name)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = daysAhead,
                    onValueChange = { daysAhead = it.filter { c -> c.isDigit() } },
                    label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.habits_cd_days)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val d = daysAhead.toLongOrNull() ?: 30L
                    onSave(CountdownEntity(title = title.trim(), targetEpochDay = todayEpochDay + d))
                }
            ) { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.common_cancel))
            }
        }
    )
}
