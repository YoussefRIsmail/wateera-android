package com.wateera.app.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.nlp.ArabicTaskNlpParser
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.theme.LocalGentleMode
import com.wateera.app.core.theme.LocalIsDarkTheme
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import java.time.LocalDate

/**
 * Standardized elevated card matching Wateera's Light (crisp white) & Dark/AMOLED design system.
 */
@Composable
fun WateeraCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedContainer = containerColor
        ?: if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val resolvedContent = contentColor ?: MaterialTheme.colorScheme.onSurface
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = resolvedContainer,
            contentColor = resolvedContent
        ),
        border = if (isDark) {
            BorderStroke(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        } else null,
        content = content
    )
}

/**
 * Crisp, bold-bordered segmented top tab bar shared across Settings, Plans, and Worship.
 * Provides strong visual sharpness, high-contrast active state, and smooth animated transitions.
 */
@Composable
fun WateeraTopTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val barShape = RoundedCornerShape(16.dp)
    val itemShape = RoundedCornerShape(12.dp)
    val barBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.65f else 0.50f)
    val barContainerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = barShape,
        color = barContainerColor,
        border = BorderStroke(width = 1.6.dp, color = barBorderColor),
        tonalElevation = if (isDark) 2.dp else 0.dp,
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    label = "tabBg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    label = "tabBorder"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "tabText"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(itemShape)
                        .background(bgColor)
                        .border(width = 1.2.dp, color = borderColor, shape = itemShape)
                        .clickable {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(idx)
                            }
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Navigation item descriptor for the V3 floating 4-tab bottom pill.
 */
data class WateeraFloatingNavItem(
    val id: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

/**
 * V3 Material 3 Expressive floating bottom navigation pill (64.dp tall, 32.dp radius, 48x48dp touch targets).
 * Never uses Modifier.blur over scrolling content for rock-solid 120Hz performance.
 */
@Composable
fun WateeraFloatingNavBar(
    items: List<WateeraFloatingNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pillShape = com.wateera.app.core.theme.WateeraDesignTokens.FloatingPillShape
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f)
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        shape = pillShape,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val indicatorBg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    label = "pillIndicatorBg"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "pillContentTint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "pillLabelColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.id)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(indicatorBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = item.label,
                        color = labelColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Unified Material 3 Expressive Switch — clean checked thumb with check icon,
 * zero harsh `#000000` colors, and clear disabled/unchecked states.
 */
@Composable
fun WateeraSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            null
        },
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            disabledCheckedThumbColor = MaterialTheme.colorScheme.surface,
            disabledCheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
            disabledCheckedBorderColor = Color.Transparent,
            disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
            disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledUncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    )
}

/**
 * Calm Material 3 Expressive empty state card with icon, clear message, and optional CTA.
 */
@Composable
fun WateeraEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    WateeraCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun WateeraTaskCard(
    task: TaskEntity,
    onToggleComplete: () -> Unit,
    onSnooze: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onStartFocus: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val gentleMode = LocalGentleMode.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalWateeraSemanticColors.current
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * 0.35f }
    )

    // Cleanly trigger actions & reset without racing M3's settle animation
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onToggleComplete()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                onSnooze()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> semantics.success
                    SwipeToDismissBoxValue.EndToStart -> semantics.warning
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipe_bg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
            ) {
                if (dir != SwipeToDismissBoxValue.Settled) {
                    Icon(
                        imageVector = if (dir == SwipeToDismissBoxValue.StartToEnd) {
                            Icons.Default.Check
                        } else {
                            Icons.Default.Snooze
                        },
                        contentDescription = null,
                        tint = if (dir == SwipeToDismissBoxValue.StartToEnd) semantics.onSuccess else semantics.onWarning
                    )
                }
            }
        }
    ) {
        val priorityColor = when {
            gentleMode -> MaterialTheme.colorScheme.primary
            task.priority == 1 -> MaterialTheme.colorScheme.error
            task.priority == 2 -> semantics.warning
            task.priority == 3 -> semantics.info
            else -> MaterialTheme.colorScheme.outline
        }
        val today = LocalDate.now().toEpochDay()
        val isOverdue = !gentleMode && !task.isCompleted && task.deadlineEpochDay != null && task.deadlineEpochDay < today
        val cardBg = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = if (isOverdue) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
            } else null
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Soft 3.dp side priority bar
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(if (task.isCompleted) semantics.success.copy(alpha = 0.5f) else priorityColor)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 13.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Checkbox,
                                onClickLabel = task.title
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onToggleComplete()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                            contentDescription = if (task.isCompleted) task.title else null,
                            tint = if (task.isCompleted) semantics.success else priorityColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (task.isTopThree && !task.isCompleted) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            task.startTimeMinutes?.let { mins ->
                                val timeStr = com.wateera.app.core.locale.LocaleHelper.ltrIsolate(
                                    DailyPrayerTimes.formatMinutes12h(mins)
                                )
                                val durStr = androidx.compose.ui.res.stringResource(
                                    com.wateera.app.R.string.duration_min_short,
                                    task.durationMinutes
                                )
                                MiniMetaChip(
                                    icon = Icons.Default.Schedule,
                                    text = "$timeStr • $durStr"
                                )
                            }
                            if (task.prayerAnchor != PrayerAnchor.NONE.name) {
                                val anchorName = when (task.prayerAnchor.uppercase(java.util.Locale.ROOT)) {
                                    "FAJR" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_fajr)
                                    "DHUHR" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_dhuhr)
                                    "ASR" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_asr)
                                    "MAGHRIB" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_maghrib)
                                    "ISHA" -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.prayer_isha)
                                    else -> task.prayerAnchor
                                }
                                val label = androidx.compose.ui.res.stringResource(
                                    if (task.prayerOffsetMinutes < 0) com.wateera.app.R.string.prayer_before_anchor
                                    else com.wateera.app.R.string.prayer_after_anchor,
                                    anchorName
                                )
                                MiniMetaChip(icon = Icons.Default.Flag, text = label)
                            }
                            if (task.projectName.isNotBlank()) {
                                MiniMetaChip(icon = Icons.Default.Bolt, text = "#${task.projectName}")
                            }
                            if (isOverdue) {
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.task_overdue_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    if (!task.isCompleted && onStartFocus != null) {
                        IconButton(
                            onClick = onStartFocus,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.task_start_focus),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.toast_moved_to_trash),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetaChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(3.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddTaskSheet(
    onDismiss: () -> Unit,
    onAddNlp: (String) -> Unit,
    onOpenVoiceRamble: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val preview = remember(input) {
        if (input.isBlank()) null else ArabicTaskNlpParser.parse(input)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                "إضافة مهمة ذكية",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "اكتب بالعامية مثلاً: \"مذاكرة كود بكرة الساعة 7 بالليل ~45د !1 #تطوير\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("عايز تعمل إيه؟") },
                trailingIcon = {
                    IconButton(onClick = onOpenVoiceRamble) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice Ramble")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = false,
                maxLines = 3
            )
            if (preview != null) {
                Spacer(Modifier.height(10.dp))
                WateeraCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("المدة: ${preview.durationMinutes}د", style = MaterialTheme.typography.labelMedium)
                        Text("الأولوية: !${preview.priority}", style = MaterialTheme.typography.labelMedium)
                        if (preview.prayerAnchor != PrayerAnchor.NONE) {
                            Text("صلاة: ${preview.prayerAnchor.labelArEg}", style = MaterialTheme.typography.labelMedium)
                        }
                        if (preview.startTimeMinutes != null) {
                            Text("الساعة: ${DailyPrayerTimes.formatMinutes12h(preview.startTimeMinutes)}", style = MaterialTheme.typography.labelMedium)
                        }
                        if (preview.projectName.isNotBlank()) {
                            Text("#${preview.projectName}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenVoiceRamble,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فضفض بصوتك")
                }
                Button(
                    onClick = {
                        if (input.isNotBlank()) {
                            onAddNlp(input)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = input.isNotBlank()
                ) {
                    Text("إضافة")
                }
            }
        }
    }
}

@Composable
fun VoiceRambleSheet(
    onDismiss: () -> Unit,
    onConfirmBatch: (List<TaskEntity>) -> Unit
) {
    var transcript by remember { mutableStateOf("") }
    val drafts = remember(transcript) {
        if (transcript.isBlank()) emptyList() else ArabicTaskNlpParser.splitVoiceRamble(transcript)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                transcript = if (transcript.isBlank()) spoken else "$transcript، $spoken"
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("فضفض بمهامك", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "احكي اللي في دماغك وهنقطّعه لمهام جاهزة في ثانية",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "احكي اللي وراك النهاردة...")
                    }
                    runCatching { speechLauncher.launch(intent) }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("ابدأ الكلام (عربي مصري / فصحى / English)")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = transcript,
                onValueChange = { transcript = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                label = { Text("النص (أو اكتب كذا مهمة مفصولين بفاصلة أو 'وكمان')") },
                shape = RoundedCornerShape(16.dp)
            )
            if (drafts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("المهام اللي استخرجناها (${drafts.size}):", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                drafts.take(6).forEach { draft ->
                    AssistChip(
                        onClick = {},
                        label = { Text(draft.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("إلغاء") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = drafts.isNotEmpty(),
                    onClick = {
                        onConfirmBatch(drafts.map { it.toEntity() })
                        onDismiss()
                    }
                ) {
                    Text("إضافة الكل (${drafts.size})")
                }
            }
        }
    }
}

@Composable
fun MorningEveningRitualSheet(
    isMorning: Boolean,
    pendingTasks: List<TaskEntity>,
    completedCount: Int,
    dailyCapacityMinutes: Int,
    onDismiss: () -> Unit,
    onRollToTomorrow: () -> Unit,
    onSaveReflection: (String) -> Unit
) {
    val semantics = LocalWateeraSemanticColors.current
    var reflection by remember { mutableStateOf("") }
    val totalMinutes = pendingTasks.sumOf { it.durationMinutes }
    val overbooked = totalMinutes > dailyCapacityMinutes

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                if (isMorning) "تخطيط الصبح (30 ثانية)" else "قفل اليوم بسلام",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            if (isMorning) {
                WateeraCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (overbooked) semantics.warningContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    contentColor = if (overbooked) semantics.onWarningContainer else MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("إجمالي المخطط النهاردة: $totalMinutes دقيقة / $dailyCapacityMinutes دقيقة", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (overbooked) "خلي بالك، اليوم مزحوم شوية.. تحب نرحّل حاجة لبكرة؟"
                            else "توازن ممتاز! يومك في حدود طاقتك.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("تمام، يلا نبدأ!")
                }
            } else {
                WateeraCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("أنجزت النهاردة $completedCount مهام!", fontWeight = FontWeight.Bold)
                        Text("متبقي ${pendingTasks.size} مهام غير مكتملة", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { reflection = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("جملة محاسبة أو امتنان عن النهاردة (اختياري)") },
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (pendingTasks.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onRollToTomorrow()
                                if (reflection.isNotBlank()) onSaveReflection(reflection)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ترحيل الباقي لبكرة")
                        }
                    }
                    Button(
                        onClick = {
                            if (reflection.isNotBlank()) onSaveReflection(reflection)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("قفل اليوم")
                    }
                }
            }
        }
    }
}
