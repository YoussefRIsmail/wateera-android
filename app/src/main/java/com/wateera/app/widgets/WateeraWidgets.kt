package com.wateera.app.widgets

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.wateera.app.MainActivity
import com.wateera.app.R
import com.wateera.app.core.database.HabitLogStatus
import com.wateera.app.core.database.WateeraDatabase
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.prayer.PrayerEngine
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.system.QuickAddActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.LocalTime

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WateeraWidgetEntryPoint {
    fun database(): WateeraDatabase
    fun preferencesRepository(): PreferencesRepository
}

private fun widgetEntryPoint(context: Context): WateeraWidgetEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, WateeraWidgetEntryPoint::class.java)

class TodayTasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now().toEpochDay()
        val ep = runCatching { widgetEntryPoint(context) }.getOrNull()
        val allToday = runCatching {
            ep?.database()?.taskDao()?.getAllActive()
                ?.filter { it.scheduledEpochDay == today || (it.scheduledEpochDay == null && !it.isCompleted) }
                .orEmpty()
        }.getOrDefault(emptyList())
        val doneCount = allToday.count { it.isCompleted }
        val totalCount = allToday.size
        val topPending = allToday
            .filter { !it.isCompleted }
            .sortedWith(compareBy({ !it.isTopThree }, { it.priority }, { it.startTimeMinutes ?: 9999 }))
            .take(3)

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .padding(14.dp)
                        .clickable(actionStartActivity<MainActivity>())
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.getString(R.string.widget_today_header, doneCount, totalCount),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = context.getString(R.string.widget_quick_add_btn),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                            modifier = GlanceModifier.clickable(actionStartActivity<QuickAddActivity>())
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    if (topPending.isEmpty()) {
                        Text(
                            text = context.getString(R.string.widget_today_empty),
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp)
                        )
                    } else {
                        topPending.forEach { task ->
                            val timeStr = task.startTimeMinutes?.let { " • ${DailyPrayerTimes.formatMinutes12h(it)}" }.orEmpty()
                            Text(
                                text = "• ${task.title}$timeStr",
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                                maxLines = 1
                            )
                            Spacer(GlanceModifier.height(2.dp))
                        }
                    }
                }
            }
        }
    }
}

class TodayTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTasksWidget()
}

class PrayerCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val ep = runCatching { widgetEntryPoint(context) }.getOrNull()
        val prefs = runCatching { ep?.preferencesRepository()?.preferences?.firstOrNull() }.getOrNull()
        val lat = prefs?.latitude ?: 30.0444
        val lon = prefs?.longitude ?: 31.2357
        val tz = prefs?.timeZoneId ?: "Africa/Cairo"
        val method = prefs?.calculationMethod ?: com.wateera.app.core.preferences.CalculationMethod.EGYPT
        val hanafi = prefs?.hanafiAsr ?: false
        val hijriOffset = prefs?.hijriOffsetDays ?: 0

        val prayers = PrayerEngine.calculate(today, lat, lon, tz, method, hanafi)
        val nowMins = LocalTime.now().let { it.hour * 60 + it.minute }
        val next = prayers.nextPrayer(nowMins)
        val hijri = PrayerEngine.formatHijriDate(today, hijriOffset, true)

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.primaryContainer)
                        .padding(12.dp)
                        .clickable(actionStartActivity<MainActivity>())
                ) {
                    Text(
                        text = context.getString(R.string.widget_next_prayer_label, next.second),
                        style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${DailyPrayerTimes.formatMinutes12h(next.third)}  •  $hijri",
                        style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 12.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class PrayerCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerCountdownWidget()
}

class HabitMiniWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now().toEpochDay()
        val ep = runCatching { widgetEntryPoint(context) }.getOrNull()
        val habits = runCatching { ep?.database()?.habitDao()?.getAllActive().orEmpty() }.getOrDefault(emptyList())
        val logs = runCatching { ep?.database()?.habitDao()?.getAllLogs().orEmpty() }.getOrDefault(emptyList())
        val doneToday = logs.count { it.epochDay == today && it.status == HabitLogStatus.DONE.name }
        val topStreak = habits.maxOfOrNull { it.currentStreak } ?: 0

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .padding(14.dp)
                        .clickable(actionStartActivity<MainActivity>())
                ) {
                    Text(
                        text = context.getString(R.string.widget_habits_header, doneToday, habits.size),
                        style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = if (topStreak > 0) {
                            context.getString(R.string.widget_habits_streak, topStreak)
                        } else {
                            context.getString(R.string.widget_habits_prompt)
                        },
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class HabitMiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitMiniWidget()
}

class CountdownFocusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now().toEpochDay()
        val ep = runCatching { widgetEntryPoint(context) }.getOrNull()
        val nearest = runCatching {
            ep?.database()?.countdownDao()?.getAllActive()
                ?.filter { it.targetEpochDay >= today }
                ?.minByOrNull { it.targetEpochDay }
        }.getOrNull()

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.secondaryContainer)
                        .padding(14.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (nearest != null) {
                        val daysLeft = (nearest.targetEpochDay - today).coerceAtLeast(0L)
                        Text(
                            text = context.getString(R.string.widget_countdown_days, daysLeft.toInt()),
                            style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = nearest.title,
                            style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 12.sp),
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = context.getString(R.string.app_name),
                            style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        )
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = context.getString(R.string.widget_start_pomodoro),
                            style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 12.sp)
                        )
                    }
                }
            }
        }
    }
}

class CountdownFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownFocusWidget()
}
