package com.wateera.app.domain.usecase

import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.prayer.PrayerEngine
import com.wateera.app.core.preferences.CalculationMethod
import com.wateera.app.core.preferences.UserPreferences
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure domain rule calculating the next scheduled epoch day for recurring tasks
 * across daily, weekday-set, and month-end/leap-year boundaries.
 */
object ComputeNextRecurrenceUseCase {
    operator fun invoke(baseEpochDay: Long, rawRule: String): Long? {
        val rule = rawRule.trim().uppercase()
        if (rule.isEmpty()) return null
        val baseDate = LocalDate.ofEpochDay(baseEpochDay)
        return when {
            rule == "DAILY" -> baseDate.plusDays(1).toEpochDay()
            rule.startsWith("WEEKLY:") -> {
                val days = rule.removePrefix("WEEKLY:")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 1..7 }
                    .toSet()
                if (days.isEmpty()) {
                    baseDate.plusWeeks(1).toEpochDay()
                } else {
                    var candidate = baseDate.plusDays(1)
                    repeat(7) {
                        if (candidate.dayOfWeek.value in days) return candidate.toEpochDay()
                        candidate = candidate.plusDays(1)
                    }
                    baseDate.plusWeeks(1).toEpochDay()
                }
            }
            rule == "WEEKLY" -> baseDate.plusWeeks(1).toEpochDay()
            rule.startsWith("MONTHLY:") -> {
                val dayOfMonth = rule.removePrefix("MONTHLY:").trim().toIntOrNull() ?: baseDate.dayOfMonth
                val nextMonth = baseDate.plusMonths(1)
                nextMonth.withDayOfMonth(dayOfMonth.coerceIn(1, nextMonth.lengthOfMonth())).toEpochDay()
            }
            rule == "MONTHLY" -> baseDate.plusMonths(1).toEpochDay()
            else -> null
        }
    }
}

/**
 * Pure domain rule sanitizing user search input into a safe SQLite FTS4 prefix query.
 * Strips FTS4 syntax operators and reserved boolean keywords so arbitrary input never throws SQLiteException.
 */
object SanitizeSearchQueryUseCase {
    private val ftsSpecialRegex = Regex("""["'*:()\-\^+]""")
    private val ftsReserved = setOf("AND", "OR", "NOT", "NEAR")

    operator fun invoke(rawQuery: String): String {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed
            .replace(ftsSpecialRegex, " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() && it.uppercase() !in ftsReserved }
            .joinToString(" ") { "$it*" }
    }
}

/**
 * Pure domain rule building an idempotent Today task from a Roadmap Milestone,
 * returning null if an active uncompleted task for the same milestone is already scheduled today.
 */
object PromoteMilestoneToTaskUseCase {
    operator fun invoke(
        roadmap: RoadmapEntity,
        milestone: MilestoneEntity,
        todayEpochDay: Long,
        existingActiveTasks: List<TaskEntity>
    ): TaskEntity? {
        val duplicateExists = existingActiveTasks.any { task ->
            task.deletedAt == null &&
                !task.isCompleted &&
                task.scheduledEpochDay == todayEpochDay &&
                (task.roadmapMilestoneId == milestone.id ||
                    (task.title.equals(milestone.title, ignoreCase = true) &&
                        task.projectName.equals(roadmap.title, ignoreCase = true)))
        }
        if (duplicateExists) return null
        return TaskEntity(
            title = milestone.title,
            scheduledEpochDay = todayEpochDay,
            projectName = roadmap.title,
            roadmapMilestoneId = milestone.id,
            durationMinutes = 30,
            priority = 2
        )
    }
}

/**
 * Cached astronomical prayer-time calculator keyed by date, coordinates, time zone, method, and Asr juristic setting.
 * Avoids redundant trigonometric recalculations across Today, Worship, Alarms, and Widgets.
 */
@Singleton
class GetPrayerTimesUseCase @Inject constructor() {
    private data class CacheKey(
        val epochDay: Long,
        val latE4: Long,
        val lonE4: Long,
        val timeZoneId: String,
        val method: CalculationMethod,
        val hanafiAsr: Boolean
    )

    private val cache = ConcurrentHashMap<CacheKey, DailyPrayerTimes>()

    operator fun invoke(prefs: UserPreferences, date: LocalDate): DailyPrayerTimes {
        val key = CacheKey(
            epochDay = date.toEpochDay(),
            latE4 = (prefs.latitude * 10_000.0).toLong(),
            lonE4 = (prefs.longitude * 10_000.0).toLong(),
            timeZoneId = prefs.timeZoneId,
            method = prefs.calculationMethod,
            hanafiAsr = prefs.hanafiAsr
        )
        cache[key]?.let { return it }
        if (cache.size > 32) cache.clear()
        val computed = PrayerEngine.calculate(
            date = date,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            timeZoneId = prefs.timeZoneId,
            method = prefs.calculationMethod,
            hanafiAsr = prefs.hanafiAsr
        )
        cache[key] = computed
        return computed
    }
}
