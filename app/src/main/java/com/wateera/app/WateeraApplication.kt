package com.wateera.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.wateera.app.core.alarms.ReminderReceiver
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class WateeraApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        applyFirstRunDefaultLocale()
        createNotificationChannels()
        com.wateera.app.core.push.DeveloperPushManager.ensureAnnouncementChannel(this)
        com.wateera.app.core.push.AnnouncementCheckWorker.schedulePeriodic(this)
        runCatching {
            if (com.google.firebase.FirebaseApp.getApps(this).isNotEmpty()) {
                com.google.firebase.messaging.FirebaseMessaging.getInstance()
                    .subscribeToTopic("wateera_announcements")
            }
        }
    }

    private fun applyFirstRunDefaultLocale() {
        val sp = getSharedPreferences("wateera_locale_init", MODE_PRIVATE)
        val initialized = sp.getBoolean("default_locale_initialized", false)
        if (!initialized) {
            if (androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().isEmpty) {
                com.wateera.app.core.locale.LocaleHelper.applyAppLocale(
                    com.wateera.app.core.locale.LocaleHelper.TAG_EGYPTIAN
                )
            }
            sp.edit().putBoolean("default_locale_initialized", true).apply()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannels(
                listOf(
                    NotificationChannel(
                        ReminderReceiver.CHANNEL_TASKS,
                        getString(R.string.notif_channel_tasks),
                        NotificationManager.IMPORTANCE_HIGH
                    ),
                    NotificationChannel(
                        ReminderReceiver.CHANNEL_PRAYERS,
                        getString(R.string.notif_channel_prayers),
                        NotificationManager.IMPORTANCE_HIGH
                    ),
                    NotificationChannel(
                        ReminderReceiver.CHANNEL_POMODORO,
                        getString(R.string.notif_channel_pomodoro),
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                )
            )
        }
    }
}
