package com.wateera.app.core.templates

import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.preferences.AppLocaleMode
import java.time.LocalDate

data class LocalizedTemplateTask(
    val titleEn: String,
    val titleAr: String,
    val titleArEg: String,
    val durationMinutes: Int,
    val priority: Int = 2,
    val projectEn: String = "",
    val projectAr: String = "",
    val projectArEg: String = "",
    val prayerAnchor: PrayerAnchor = PrayerAnchor.NONE,
    val prayerOffsetMinutes: Int = 0,
    val recurrenceRule: String = ""
) {
    fun titleFor(mode: AppLocaleMode): String = when (mode) {
        AppLocaleMode.ENGLISH -> titleEn
        AppLocaleMode.MSA -> titleAr
        AppLocaleMode.EGYPTIAN -> titleArEg
    }

    fun projectFor(mode: AppLocaleMode): String = when (mode) {
        AppLocaleMode.ENGLISH -> projectEn
        AppLocaleMode.MSA -> projectAr
        AppLocaleMode.EGYPTIAN -> projectArEg
    }

    fun allTitlesLower(): Set<String> =
        setOf(titleEn, titleAr, titleArEg).map { it.trim().lowercase() }.toSet()
}

data class LocalizedTemplateHabit(
    val titleEn: String,
    val titleAr: String,
    val titleArEg: String,
    val colorHex: String
) {
    fun titleFor(mode: AppLocaleMode): String = when (mode) {
        AppLocaleMode.ENGLISH -> titleEn
        AppLocaleMode.MSA -> titleAr
        AppLocaleMode.EGYPTIAN -> titleArEg
    }

    fun allTitlesLower(): Set<String> =
        setOf(titleEn, titleAr, titleArEg).map { it.trim().lowercase() }.toSet()
}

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

    fun labelFor(mode: AppLocaleMode): String = when (mode) {
        AppLocaleMode.ENGLISH -> labelEn
        AppLocaleMode.MSA -> labelAr
        AppLocaleMode.EGYPTIAN -> labelArEg
    }

    fun taskDefs(): List<LocalizedTemplateTask> = when (this) {
        STUDENT -> listOf(
            LocalizedTemplateTask(
                titleEn = "Deep study session (45m)",
                titleAr = "جلسة مذاكرة عميقة (45 دقيقة)",
                titleArEg = "جلسة مذاكرة عميقة (45 د)",
                durationMinutes = 45,
                priority = 1,
                projectEn = "Study",
                projectAr = "دراسة",
                projectArEg = "دراسة"
            ),
            LocalizedTemplateTask(
                titleEn = "Quick revision & practice questions",
                titleAr = "مراجعة سريعة وحل أسئلة",
                titleArEg = "مراجعة سريعة وحل أسئلة",
                durationMinutes = 30,
                priority = 2,
                projectEn = "Study",
                projectAr = "دراسة",
                projectArEg = "دراسة"
            )
        )
        WORK_DEV -> listOf(
            LocalizedTemplateTask(
                titleEn = "Deep work sprint (90m)",
                titleAr = "جلسة عمل عميق (90 دقيقة)",
                titleArEg = "سبرنت تركيز عميق (Deep Work)",
                durationMinutes = 90,
                priority = 1,
                projectEn = "Work",
                projectAr = "عمل",
                projectArEg = "شغل"
            ),
            LocalizedTemplateTask(
                titleEn = "Inbox Zero triage",
                titleAr = "تنظيم الرسائل والبريد الإلكتروني",
                titleArEg = "ترتيب الإيميلات والرسائل (Inbox Zero)",
                durationMinutes = 20,
                priority = 2,
                projectEn = "Work",
                projectAr = "عمل",
                projectArEg = "شغل"
            ),
            LocalizedTemplateTask(
                titleEn = "10m stretch & movement break",
                titleAr = "استراحة حركة وتمدد (10 دقائق)",
                titleArEg = "استراحة حركة وتمدد 10 دقائق",
                durationMinutes = 10,
                priority = 3,
                projectEn = "Health",
                projectAr = "صحة",
                projectArEg = "صحة"
            )
        )
        DAILY_WORSHIP -> listOf(
            LocalizedTemplateTask(
                titleEn = "Morning Adhkar (أذكار الصباح)",
                titleAr = "أذكار الصباح",
                titleArEg = "أذكار الصباح",
                durationMinutes = 10,
                prayerAnchor = PrayerAnchor.FAJR,
                prayerOffsetMinutes = 15,
                recurrenceRule = "DAILY"
            ),
            LocalizedTemplateTask(
                titleEn = "Daily Quran Wird (ورد القرآن)",
                titleAr = "ورد القرآن اليومي",
                titleArEg = "ورد القرآن اليومي",
                durationMinutes = 20,
                prayerAnchor = PrayerAnchor.FAJR,
                prayerOffsetMinutes = 30,
                recurrenceRule = "DAILY"
            ),
            LocalizedTemplateTask(
                titleEn = "Duha Prayer (صلاة الضحى)",
                titleAr = "صلاة الضحى",
                titleArEg = "صلاة الضحى",
                durationMinutes = 10,
                prayerAnchor = PrayerAnchor.SUNRISE,
                prayerOffsetMinutes = 30,
                recurrenceRule = "DAILY"
            ),
            LocalizedTemplateTask(
                titleEn = "Evening Adhkar & Istighfar (أذكار المساء)",
                titleAr = "أذكار المساء والاستغفار",
                titleArEg = "أذكار المساء والاستغفار",
                durationMinutes = 10,
                prayerAnchor = PrayerAnchor.ASR,
                prayerOffsetMinutes = 30,
                recurrenceRule = "DAILY"
            )
        )
        RAMADAN -> listOf(
            LocalizedTemplateTask(
                titleEn = "Suhoor & fasting intention (السحور)",
                titleAr = "السحور ونية الصيام",
                titleArEg = "السحور ونية الصيام",
                durationMinutes = 30,
                prayerAnchor = PrayerAnchor.FAJR,
                prayerOffsetMinutes = -45,
                recurrenceRule = "DAILY"
            ),
            LocalizedTemplateTask(
                titleEn = "Taraweeh & night prayer (التراويح)",
                titleAr = "صلاة التراويح والقيام",
                titleArEg = "صلاة التراويح والقيام",
                durationMinutes = 60,
                prayerAnchor = PrayerAnchor.ISHA,
                prayerOffsetMinutes = 20,
                recurrenceRule = "DAILY"
            ),
            LocalizedTemplateTask(
                titleEn = "Daily charity act (صدقة يومية)",
                titleAr = "صدقة يومية ولو يسيرة",
                titleArEg = "صدقة يومية ولو يسيرة",
                durationMinutes = 5,
                recurrenceRule = "DAILY"
            )
        )
    }

    fun habitDefs(): List<LocalizedTemplateHabit> = when (this) {
        STUDENT -> listOf(
            LocalizedTemplateHabit(
                titleEn = "Evening review before sleep",
                titleAr = "مراجعة اليوم قبل النوم",
                titleArEg = "مراجعة اليوم قبل النوم",
                colorHex = "#0D9488"
            )
        )
        WORK_DEV -> listOf(
            LocalizedTemplateHabit(
                titleEn = "First hour distraction-free",
                titleAr = "الساعة الأولى بدون تشتت",
                titleArEg = "أول ساعة بدون تشتت",
                colorHex = "#6366F1"
            )
        )
        DAILY_WORSHIP -> listOf(
            LocalizedTemplateHabit(
                titleEn = "Daily Quran Wird (ورد القرآن)",
                titleAr = "ورد القرآن اليومي",
                titleArEg = "ورد القرآن اليومي",
                colorHex = "#0D9488"
            )
        )
        RAMADAN -> listOf(
            LocalizedTemplateHabit(
                titleEn = "Daily Khatmah progress (متابعة الختمة)",
                titleAr = "متابعة الختمة اليومية",
                titleArEg = "متابعة الختمة اليومية",
                colorHex = "#F59E0B"
            )
        )
    }

    fun tasks(
        mode: AppLocaleMode = AppLocaleMode.EGYPTIAN,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): List<TaskEntity> = taskDefs().map { def ->
        TaskEntity(
            title = def.titleFor(mode),
            scheduledEpochDay = todayEpochDay,
            durationMinutes = def.durationMinutes,
            priority = def.priority,
            projectName = def.projectFor(mode),
            prayerAnchor = def.prayerAnchor.name,
            prayerOffsetMinutes = def.prayerOffsetMinutes,
            recurrenceRule = def.recurrenceRule
        )
    }

    fun habits(mode: AppLocaleMode = AppLocaleMode.EGYPTIAN): List<HabitEntity> =
        habitDefs().map { def ->
            HabitEntity(title = def.titleFor(mode), colorHex = def.colorHex)
        }
}
