package com.wateera.app.core.templates

import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.database.TaskEntity
import java.time.LocalDate

enum class SmartTemplatePack(
    val id: String,
    val labelArEg: String,
    val labelAr: String,
    val labelEn: String
) {
    STUDENT("student", "طالب", "طالب", "Student"),
    WORK_DEV("work_dev", "شغل وبرمجة", "عمل وبرمجة", "Work & Dev"),
    DAILY_WORSHIP("daily_worship", "ورد وعبادة", "ورد وعبادة", "Daily Worship"),
    RAMADAN("ramadan", "رمضان", "رمضان", "Ramadan");

    fun tasks(todayEpochDay: Long = LocalDate.now().toEpochDay()): List<TaskEntity> = when (this) {
        STUDENT -> listOf(
            TaskEntity(title = "جلسة مذاكرة عميقة (45 د)", scheduledEpochDay = todayEpochDay, durationMinutes = 45, priority = 1, projectName = "دراسة"),
            TaskEntity(title = "مراجعة سريعة وحل أسئلة", scheduledEpochDay = todayEpochDay, durationMinutes = 30, priority = 2, projectName = "دراسة")
        )
        WORK_DEV -> listOf(
            TaskEntity(title = "سبرنت تركيز عميق (Deep Work)", scheduledEpochDay = todayEpochDay, durationMinutes = 90, priority = 1, projectName = "شغل"),
            TaskEntity(title = "ترتيب الإيميلات والرسائل (Inbox Zero)", scheduledEpochDay = todayEpochDay, durationMinutes = 20, priority = 2, projectName = "شغل"),
            TaskEntity(title = "استراحة حركة وتمدد 10 دقائق", scheduledEpochDay = todayEpochDay, durationMinutes = 10, priority = 3, projectName = "صحة")
        )
        DAILY_WORSHIP -> listOf(
            TaskEntity(title = "أذكار الصباح", scheduledEpochDay = todayEpochDay, durationMinutes = 10, prayerAnchor = PrayerAnchor.FAJR.name, prayerOffsetMinutes = 15, recurrenceRule = "DAILY"),
            TaskEntity(title = "ورد القرآن اليومي", scheduledEpochDay = todayEpochDay, durationMinutes = 20, prayerAnchor = PrayerAnchor.FAJR.name, prayerOffsetMinutes = 30, recurrenceRule = "DAILY"),
            TaskEntity(title = "صلاة الضحى", scheduledEpochDay = todayEpochDay, durationMinutes = 10, prayerAnchor = PrayerAnchor.SUNRISE.name, prayerOffsetMinutes = 30, recurrenceRule = "DAILY"),
            TaskEntity(title = "أذكار المساء والاستغفار", scheduledEpochDay = todayEpochDay, durationMinutes = 10, prayerAnchor = PrayerAnchor.ASR.name, prayerOffsetMinutes = 30, recurrenceRule = "DAILY")
        )
        RAMADAN -> listOf(
            TaskEntity(title = "السحور ونية الصيام", scheduledEpochDay = todayEpochDay, durationMinutes = 30, prayerAnchor = PrayerAnchor.FAJR.name, prayerOffsetMinutes = -45, recurrenceRule = "DAILY"),
            TaskEntity(title = "صلاة التراويح والقيام", scheduledEpochDay = todayEpochDay, durationMinutes = 60, prayerAnchor = PrayerAnchor.ISHA.name, prayerOffsetMinutes = 20, recurrenceRule = "DAILY"),
            TaskEntity(title = "صدقة يومية ولو يسيرة", scheduledEpochDay = todayEpochDay, durationMinutes = 5, recurrenceRule = "DAILY")
        )
    }

    fun habits(): List<HabitEntity> = when (this) {
        STUDENT -> listOf(HabitEntity(title = "مراجعة اليوم قبل النوم", colorHex = "#0D9488"))
        WORK_DEV -> listOf(HabitEntity(title = "أول ساعة بدون تشتت", colorHex = "#6366F1"))
        DAILY_WORSHIP -> listOf(HabitEntity(title = "ورد القرآن اليومي", colorHex = "#0D9488"))
        RAMADAN -> listOf(HabitEntity(title = "متابعة الختمة اليومية", colorHex = "#F59E0B"))
    }
}
