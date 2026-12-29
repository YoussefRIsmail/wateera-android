package com.wateera.app.core.nlp

import com.wateera.app.core.database.EnergyLevel
import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.database.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class ParsedTaskDraft(
    val title: String,
    val scheduledEpochDay: Long? = null,
    val startTimeMinutes: Int? = null,
    val durationMinutes: Int = 30,
    val priority: Int = 2,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val prayerAnchor: PrayerAnchor = PrayerAnchor.NONE,
    val prayerOffsetMinutes: Int = 0,
    val recurrenceRule: String = "",
    val projectName: String = "",
    val tags: List<String> = emptyList()
) {
    fun toEntity(fallbackEpochDay: Long = LocalDate.now().toEpochDay()): TaskEntity = TaskEntity(
        title = title.ifBlank { "مهمة جديدة" },
        scheduledEpochDay = scheduledEpochDay ?: fallbackEpochDay,
        startTimeMinutes = startTimeMinutes,
        durationMinutes = durationMinutes,
        priority = priority,
        energyLevel = energyLevel.name,
        prayerAnchor = prayerAnchor.name,
        prayerOffsetMinutes = prayerOffsetMinutes,
        recurrenceRule = recurrenceRule,
        projectName = projectName,
        tagsCsv = tags.joinToString(",")
    )
}

/**
 * Smart on-device NLP parser for Egyptian Arabic (ar-EG), MSA (ar), and English (en).
 * Supports dates, times, prayer anchors, recurrence, #project, @tag, !1-!4 priority, ~30د duration.
 */
object ArabicTaskNlpParser {
    private val projectRegex = Regex("""#([\p{L}\p{N}_-]+)""")
    private val tagRegex = Regex("""@([\p{L}\p{N}_-]+)""")
    private val priorityRegex = Regex("""!([1-4])""")
    private val durationRegex = Regex("""(?:~)?\b(\d{1,3})\s*(دقيقة|دقايق|د|min|mins|m|ساعة|ساعات|س|hr|hrs|h)\b""", RegexOption.IGNORE_CASE)
    private val timeRegex = Regex("""(?:الساعة\s*|at\s*)?(\d{1,2})(?::(\d{2}))?\s*(الصبح|صباحاً|صباحا|ص|بالليل|مساءً|مساءا|م|الظهر|العصر|am|pm)?""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String, today: LocalDate = LocalDate.now()): ParsedTaskDraft {
        var text = rawInput.trim()

        val project = projectRegex.find(text)?.groupValues?.get(1).orEmpty()
        text = projectRegex.replace(text, "")

        val tags = tagRegex.findAll(text).map { it.groupValues[1] }.toList()
        text = tagRegex.replace(text, "")

        val priority = priorityRegex.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 2
        text = priorityRegex.replace(text, "")

        var duration = 30
        val durMatch = durationRegex.find(text)
        if (durMatch != null) {
            val value = durMatch.groupValues[1].toIntOrNull() ?: 30
            val unit = durMatch.groupValues[2].lowercase()
            duration = if (unit in listOf("س", "ساعة", "ساعات", "h", "hr", "hrs")) value * 60 else value
            text = durationRegex.replace(text, "")
        } else {
            when {
                "ساعتين" in text -> { duration = 120; text = text.replace("ساعتين", "") }
                "نص ساعة" in text || "نصف ساعة" in text -> { duration = 30; text = text.replace("نص ساعة", "").replace("نصف ساعة", "") }
                "ربع ساعة" in text -> { duration = 15; text = text.replace("ربع ساعة", "") }
                "ساعة" in text && "الساعة" !in text -> { duration = 60; text = text.replace("ساعة", "") }
            }
        }

        val lower = text.lowercase()

        // Recurrence
        val recurrence = when {
            "كل يوم" in lower || "يومياً" in lower || "يوميا" in lower || "daily" in lower || "every day" in lower -> "DAILY"
            "كل أسبوع" in lower || "كل اسبوع" in lower || "weekly" in lower -> "WEEKLY"
            "كل شهر" in lower || "monthly" in lower -> "MONTHLY"
            else -> ""
        }

        // Date
        var epochDay: Long? = when {
            "بعد بكرة" in lower || "بعد غد" in lower || "day after tomorrow" in lower -> today.plusDays(2).toEpochDay()
            "بكرة" in lower || "بكرا" in lower || "غداً" in lower || "غدا" in lower || "tomorrow" in lower -> today.plusDays(1).toEpochDay()
            "النهاردة" in lower || "النهارده" in lower || "اليوم" in lower || "today" in lower -> today.toEpochDay()
            else -> parseWeekday(lower, today)?.toEpochDay()
        }

        // Prayer Anchor
        var prayerAnchor = PrayerAnchor.NONE
        var prayerOffset = 0
        when {
            "الفجر" in lower || "fajr" in lower -> prayerAnchor = PrayerAnchor.FAJR
            "الظهر" in lower || "dhuhr" in lower -> prayerAnchor = PrayerAnchor.DHUHR
            "العصر" in lower || "asr" in lower -> prayerAnchor = PrayerAnchor.ASR
            "المغرب" in lower || "maghrib" in lower -> prayerAnchor = PrayerAnchor.MAGHRIB
            "العشاء" in lower || "العشا" in lower || "isha" in lower -> prayerAnchor = PrayerAnchor.ISHA
        }
        if (prayerAnchor != PrayerAnchor.NONE) {
            prayerOffset = if ("قبل" in lower || "before" in lower) -15 else 15
            if (epochDay == null) epochDay = today.toEpochDay()
        }

        // Clock Time (only if explicitly marked with الساعة/at or am/pm/بالليل/الصبح)
        var startMinutes: Int? = null
        val tMatch = timeRegex.find(text)
        if (tMatch != null) {
            val rawHour = tMatch.groupValues[1].toIntOrNull()
            val rawMin = tMatch.groupValues[2].toIntOrNull() ?: 0
            val suffix = tMatch.groupValues[3].lowercase()
            val hasExplicitMarker = suffix.isNotEmpty() || tMatch.value.contains("الساعة") || tMatch.value.contains("at ", ignoreCase = true) || tMatch.value.contains(":")
            if (rawHour != null && rawHour in 0..23 && rawMin in 0..59 && hasExplicitMarker) {
                var h = rawHour
                if (suffix in listOf("م", "بالليل", "مساءً", "مساءا", "pm", "العصر") && h in 1..11) {
                    h += 12
                } else if (suffix in listOf("ص", "الصبح", "صباحاً", "صباحا", "am") && h == 12) {
                    h = 0
                }
                startMinutes = h * 60 + rawMin
                if (epochDay == null) epochDay = today.toEpochDay()
            }
        }

        // Energy detection
        val energy = when {
            "تركيز" in lower || "عميق" in lower || "مذاكرة" in lower || "كود" in lower || "deep" in lower -> EnergyLevel.HIGH
            "خفيف" in lower || "مكالمة" in lower || "شراء" in lower || "مشوار" in lower || "easy" in lower -> EnergyLevel.LOW
            else -> EnergyLevel.MEDIUM
        }

        // Clean title gently
        val cleanTitle = text
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .ifBlank { rawInput.trim() }

        return ParsedTaskDraft(
            title = cleanTitle,
            scheduledEpochDay = epochDay,
            startTimeMinutes = startMinutes,
            durationMinutes = duration.coerceIn(5, 480),
            priority = priority.coerceIn(1, 4),
            energyLevel = energy,
            prayerAnchor = prayerAnchor,
            prayerOffsetMinutes = prayerOffset,
            recurrenceRule = recurrence,
            projectName = project,
            tags = tags
        )
    }

    /**
     * Splits a Voice Ramble brain-dump paragraph into multiple structured task drafts.
     */
    fun splitVoiceRamble(transcript: String, today: LocalDate = LocalDate.now()): List<ParsedTaskDraft> {
        val separators = Regex("""(?:\n+|،|,|\.|;|؛|\s+وكمان\s+|\s+وبعدين\s+|\s+وبعد\s+كده\s+|\s+وبرضو\s+|\s+and\s+then\s+|\s+also\s+)""", RegexOption.IGNORE_CASE)
        return transcript
            .split(separators)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .map { parse(it, today) }
    }

    private fun parseWeekday(lower: String, today: LocalDate): LocalDate? {
        val target = when {
            "السبت" in lower || "saturday" in lower -> DayOfWeek.SATURDAY
            "الأحد" in lower || "الاحد" in lower || "sunday" in lower -> DayOfWeek.SUNDAY
            "الإثنين" in lower || "الاتنين" in lower || "الاثنين" in lower || "monday" in lower -> DayOfWeek.MONDAY
            "الثلاثاء" in lower || "التلات" in lower || "tuesday" in lower -> DayOfWeek.TUESDAY
            "الأربعاء" in lower || "الاربع" in lower || "wednesday" in lower -> DayOfWeek.WEDNESDAY
            "الخميس" in lower || "thursday" in lower -> DayOfWeek.THURSDAY
            "الجمعة" in lower || "الجمعه" in lower || "friday" in lower -> DayOfWeek.FRIDAY
            else -> return null
        }
        return today.with(TemporalAdjusters.next(target))
    }
}
