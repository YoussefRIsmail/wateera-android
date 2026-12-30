package com.wateera.app.core.alarms

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.wateera.app.MainActivity
import com.wateera.app.R
import com.wateera.app.core.prayer.DailyPrayerTimes
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: context.getString(R.string.app_name)
        val body = intent.getStringExtra(EXTRA_BODY) ?: ""
        val channelId = intent.getStringExtra(EXTRA_CHANNEL) ?: CHANNEL_TASKS
        val notifId = intent.getIntExtra(EXTRA_ID, System.currentTimeMillis().toInt())

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_tile_quick_add)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notif)
    }

    companion object {
        const val CHANNEL_TASKS = "wateera_tasks"
        const val CHANNEL_PRAYERS = "wateera_prayers"
        const val CHANNEL_POMODORO = "wateera_pomodoro"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_CHANNEL = "extra_channel"
        const val EXTRA_ID = "extra_id"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED
            )
        ) {
            val request = androidx.work.OneTimeWorkRequestBuilder<RescheduleAlarmsWorker>().build()
            androidx.work.WorkManager.getInstance(context).enqueueUniqueWork(
                "wateera_reschedule_alarms",
                androidx.work.ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}

@androidx.hilt.work.HiltWorker
class RescheduleAlarmsWorker @dagger.assisted.AssistedInject constructor(
    @dagger.assisted.Assisted appContext: Context,
    @dagger.assisted.Assisted params: androidx.work.WorkerParameters,
    private val preferencesRepository: com.wateera.app.core.preferences.PreferencesRepository,
    private val alarmScheduler: AlarmScheduler
) : androidx.work.CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val prefs = preferencesRepository.preferences.firstOrNull() ?: return Result.success()
            val today = LocalDate.now()
            val prayers = com.wateera.app.core.prayer.PrayerEngine.calculate(
                date = today,
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                timeZoneId = prefs.timeZoneId,
                method = prefs.calculationMethod,
                hanafiAsr = prefs.hanafiAsr
            )
            val tomorrowPrayers = com.wateera.app.core.prayer.PrayerEngine.calculate(
                date = today.plusDays(1),
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                timeZoneId = prefs.timeZoneId,
                method = prefs.calculationMethod,
                hanafiAsr = prefs.hanafiAsr
            )
            alarmScheduler.scheduleDailyPrayers(prayers, prefs.preAdhanMinutes, tomorrowPrayers)
            com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(applicationContext)
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else true

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun setBootReceiverEnabled(enabled: Boolean) {
        val component = ComponentName(context, BootReceiver::class.java)
        val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        context.packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
    }

    fun scheduleExact(id: Int, triggerAtMillis: Long, title: String, body: String, channelId: String) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ID, id)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_CHANNEL, channelId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
            setBootReceiverEnabled(true)
        }
    }

    fun cancelExact(id: Int) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        runCatching { alarmManager.cancel(pi) }
        runCatching { pi.cancel() }
    }

    private fun taskReminderId(taskId: String): Int = 8000 + (taskId.hashCode() and 0x7FFF)

    fun scheduleTaskReminder(task: com.wateera.app.core.database.TaskEntity) {
        if (task.isCompleted || task.deletedAt != null) {
            cancelTaskReminder(task.id)
            return
        }
        val startMins = task.startTimeMinutes ?: return
        val epochDay = task.scheduledEpochDay ?: return
        val zone = ZoneId.systemDefault()
        val triggerAt = LocalDate.ofEpochDay(epochDay).atStartOfDay(zone).toInstant().toEpochMilli() +
            startMins * 60_000L
        if (triggerAt <= System.currentTimeMillis()) return
        val body = task.notes.ifBlank {
            task.projectName.ifBlank { context.getString(R.string.app_name) }
        }
        scheduleExact(
            id = taskReminderId(task.id),
            triggerAtMillis = triggerAt,
            title = task.title,
            body = body,
            channelId = ReminderReceiver.CHANNEL_TASKS
        )
    }

    fun cancelTaskReminder(taskId: String) {
        cancelExact(taskReminderId(taskId))
    }

    private fun scheduleForDate(prayerTimes: DailyPrayerTimes, preAdhanMinutes: Int, baseId: Int, preBaseId: Int) {
        val zone = ZoneId.systemDefault()
        val startOfDay = prayerTimes.date.atStartOfDay(zone).toInstant().toEpochMilli()
        prayerTimes.asList().filter { it.first != "SUNRISE" }.forEachIndexed { idx, (_, nameAr, minutes) ->
            val atTime = startOfDay + minutes * 60_000L
            scheduleExact(
                baseId + idx,
                atTime,
                context.getString(R.string.prayer_notif_title, nameAr),
                context.getString(R.string.prayer_notif_body),
                ReminderReceiver.CHANNEL_PRAYERS
            )
            if (preAdhanMinutes > 0) {
                scheduleExact(
                    preBaseId + idx,
                    atTime - preAdhanMinutes * 60_000L,
                    context.getString(R.string.prayer_pre_notif_title, preAdhanMinutes, nameAr),
                    context.getString(R.string.prayer_pre_notif_body),
                    ReminderReceiver.CHANNEL_PRAYERS
                )
            }
        }
    }

    fun scheduleDailyPrayers(prayerTimes: DailyPrayerTimes, preAdhanMinutes: Int, tomorrowPrayers: DailyPrayerTimes? = null) {
        scheduleForDate(prayerTimes, preAdhanMinutes, baseId = 7000, preBaseId = 7100)
        if (tomorrowPrayers != null) {
            scheduleForDate(tomorrowPrayers, preAdhanMinutes, baseId = 7200, preBaseId = 7300)
        }
    }
}

object OemBatteryHelper {
    fun guidanceResForCurrentDevice(): Pair<Int, Int> {
        val mfr = Build.MANUFACTURER.lowercase()
        return when {
            "xiaomi" in mfr || "redmi" in mfr || "poco" in mfr ->
                com.wateera.app.R.string.oem_xiaomi_title to com.wateera.app.R.string.oem_xiaomi_advice
            "samsung" in mfr ->
                com.wateera.app.R.string.oem_samsung_title to com.wateera.app.R.string.oem_samsung_advice
            "oppo" in mfr || "realme" in mfr || "oneplus" in mfr ->
                com.wateera.app.R.string.oem_oppo_title to com.wateera.app.R.string.oem_oppo_advice
            else ->
                com.wateera.app.R.string.oem_generic_title to com.wateera.app.R.string.oem_generic_advice
        }
    }

    fun guidanceForCurrentDevice(): Pair<String, String> {
        val mfr = Build.MANUFACTURER.lowercase()
        return when {
            "xiaomi" in mfr || "redmi" in mfr || "poco" in mfr ->
                "أجهزة Xiaomi / HyperOS" to "افتح إعدادات التطبيق ← توفير البطارية ← اختار (بدون قيود)، وفعّل (التشغيل التلقائي Autostart) عشان الأذان والتذكيرات تشتغل في معادها."
            "samsung" in mfr ->
                "أجهزة Samsung / One UI" to "افتح إعدادات التطبيق ← البطارية ← اختار (غير مقيّد / Unrestricted)، وشيل وتيرة من التطبيقات النائمة."
            "oppo" in mfr || "realme" in mfr || "oneplus" in mfr ->
                "أجهزة OPPO / Realme / OnePlus" to "افتح إدارة البطارية ← اسمح بالنشاط في الخلفية والتشغيل التلقائي لتطبيق وتيرة."
            else ->
                "إعدادات البطارية" to "يفضّل استثناء وتيرة من تحسين البطارية وتفعيل إذن المنبهات الدقيقة لضمان وصول الأذان والتذكيرات."
        }
    }
}
