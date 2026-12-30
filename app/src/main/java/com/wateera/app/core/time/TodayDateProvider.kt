package com.wateera.app.core.time

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single shared reactive source of truth for the current epoch day.
 * Refreshed on Activity ON_RESUME so Habits, Worship, Today, and Prayer Times roll over cleanly at midnight.
 */
@Singleton
class TodayDateProvider @Inject constructor() {
    private val _todayEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())
    val todayEpochDay: StateFlow<Long> = _todayEpochDay.asStateFlow()

    fun refreshIfChanged(): Boolean {
        val current = LocalDate.now().toEpochDay()
        if (_todayEpochDay.value != current) {
            _todayEpochDay.value = current
            return true
        }
        return false
    }
}
