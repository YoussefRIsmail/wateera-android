package com.wateera.app.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Centralized updater keeping all 4 Jetpack Glance Home Screen widgets synced
 * with Room & DataStore changes without blocking the UI thread.
 */
object WateeraWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        runCatching { TodayTasksWidget().updateAll(appContext) }
        runCatching { PrayerCountdownWidget().updateAll(appContext) }
        runCatching { HabitMiniWidget().updateAll(appContext) }
        runCatching { CountdownFocusWidget().updateAll(appContext) }
    }

    fun enqueueRefresh(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            refreshAll(appContext)
        }
    }
}
