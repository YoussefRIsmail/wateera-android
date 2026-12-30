package com.wateera.app.core.feature

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class FeatureGroup(
    val titleArEg: String,
    val titleAr: String,
    val titleEn: String,
    @androidx.annotation.StringRes val titleRes: Int
) {
    TASKS_TIME("المهام والوقت", "المهام والوقت", "Tasks & Time", com.wateera.app.R.string.fg_tasks_time),
    HABITS("العادات والتحفيز", "العادات والتحفيز", "Habits & Motivation", com.wateera.app.R.string.fg_habits),
    WORSHIP("العبادة والبركة", "العبادة والبركة", "Worship & Barakah", com.wateera.app.R.string.fg_worship),
    GOALS_LEARNING("الأهداف والتعلم", "الأهداف والتعلم", "Roadmaps & Learning", com.wateera.app.R.string.fg_goals_learning),
    NOTEBOOK("الدفتر والبحث", "الدفتر والبحث", "Notebook & Search", com.wateera.app.R.string.fg_notebook),
    ANDROID_UX("قوة أندرويد", "مميزات أندرويد", "Android Superpowers", com.wateera.app.R.string.fg_android_ux),
    PRIVACY_SYNC("الخصوصية والمزامنة", "الخصوصية والمزامنة", "Privacy & Sync", com.wateera.app.R.string.fg_privacy_sync)
}

enum class WateeraFeature(
    val group: FeatureGroup,
    val defaultEnabled: Boolean,
    val canDisable: Boolean = true,
    val labelArEg: String,
    val descArEg: String,
    val labelEn: String
) {
    // Group A: Tasks & Time
    TODAY_HUB(FeatureGroup.TASKS_TIME, true, false, "شاشة النهاردة", "المركز الأساسي لمهام يومك وأهم 3 حاجات", "Today Hub"),
    VISUAL_TIMELINE(FeatureGroup.TASKS_TIME, true, true, "الخط الزمني اليومي", "جدول 24 ساعة مع الأوقات الفاضية وإعادة الترتيب", "Visual Timeline"),
    WEEKLY_RECURRING_GRID(FeatureGroup.TASKS_TIME, true, true, "جدول الأسبوع الثابت", "توزيع المهام المتكررة على أيام الأسبوع", "Weekly Recurring Grid"),
    DUAL_DATES_DEADLINE(FeatureGroup.TASKS_TIME, true, true, "معاد تنفيذ وآخر ميعاد", "فرق بين يوم الشغل والديدلاين النهائي", "Do Date vs Deadline"),
    NLP_AND_VOICE_RAMBLE(FeatureGroup.TASKS_TIME, true, true, "الإضافة الذكية والصوتية", "اكتب أو احكي بالعامية وهيترتب لمهام", "Smart NLP & Voice Ramble"),
    EISENHOWER_MATRIX(FeatureGroup.TASKS_TIME, false, true, "مصفوفة الأولويات", "تقسيم المهام حسب الأهمية والاستعجال", "Eisenhower Matrix"),
    MORNING_EVENING_RITUALS(FeatureGroup.TASKS_TIME, true, true, "طقوس الصبح والليل", "تخطيط 30 ثانية الصبح وقفل اليوم بالليل", "Morning & Evening Rituals"),
    ENERGY_MONITOR(FeatureGroup.TASKS_TIME, false, true, "مؤشر الطاقة", "قسّم مهامك حسب طاقتك العالية أو الهادية", "Energy Monitor"),
    POMODORO_AND_AMBIENT(FeatureGroup.TASKS_TIME, true, true, "مؤقت بومودورو وأصوات هادية", "تركيز مع صوت المطر والكافيه والضوضاء البنية", "Pomodoro & Ambient Sounds"),

    // Group B: Habits & Motivation
    HABIT_TRACKER_HEATMAP(FeatureGroup.HABITS, true, true, "متابعة العادات والخريطة", "عادات يومية وكمية مع خريطة 12 شهر", "Habit Tracker & Heatmap"),
    STREAK_FREEZE_REST_DAYS(FeatureGroup.HABITS, true, true, "تجميد السلسلة وأيام الراحة", "أيام راحة مجدولة من غير ما سلسلتك تتكسر", "Streak Freeze & Rest Days"),
    GENTLE_LOW_PRESSURE_MODE(FeatureGroup.HABITS, false, true, "الوضع الهادي", "يخفي اللون الأحمر وضغط السلاسل", "Gentle Low-Pressure Mode"),
    LIGHT_GAMIFICATION_XP(FeatureGroup.HABITS, false, true, "نظام النقاط والترقيات", "نقاط XP وألقاب مصرية خفيفة تحفزك", "Light XP Gamification"),
    EVENT_COUNTDOWNS(FeatureGroup.HABITS, false, true, "العد التنازلي للمناسبات", "فاضل كام يوم على الامتحان أو رمضان أو السفر", "Event Countdowns"),

    // Group C: Worship & Barakah
    PRAYER_TIMES_QIBLA(FeatureGroup.WORSHIP, true, true, "مواقيت الصلاة والقبلة", "حساب فلكي أوفلاين 100% وبوصلة قبلة", "Prayer Times & Qibla"),
    PRAYER_ANCHORED_TASKS(FeatureGroup.WORSHIP, true, true, "جدولة المهام بالصلوات", "مهام مرتبطة بالفجر أو بعد العصر تلقائياً", "Prayer-Anchored Tasks"),
    SALAH_QADA_EXCUSED_TRACKER(FeatureGroup.WORSHIP, true, true, "تتبع الصلوات وقضاء الصيام", "تسجيل الفروض والسنن وإيقاف العذر الشرعي", "Salah, Excused & Qada"),
    ATHKAR_AND_KHATMAH(FeatureGroup.WORSHIP, true, true, "الأذكار وحاسبة الختمة", "عداد باهتزاز خفيف وتقسيم ورد القرآن", "Athkar & Khatmah"),
    NIYYAH_MUHASABAH_RAMADAN(FeatureGroup.WORSHIP, false, true, "النية والمحاسبة ووضع رمضان", "تذكير بالنية ومساء هادي ووضع رمضان", "Niyyah, Muhasabah & Ramadan"),

    // Group D: Roadmaps & Learning
    GOAL_ROADMAPS_KANBAN(FeatureGroup.GOALS_LEARNING, true, true, "الأهداف وخرائط الطريق", "مسارات ومراحل بعرض قائمة أو كانبان", "Goal Roadmaps & Kanban"),
    LEARNING_RESOURCES_HUB(FeatureGroup.GOALS_LEARNING, true, true, "مكتبة مصادر التعلم", "كتب وكورسات وفيديوهات مع نسبة التقدم", "Learning Resources Hub"),
    SHARE_SHEET_CLIPPER(FeatureGroup.GOALS_LEARNING, true, true, "الحفظ من زر المشاركة", "ابعت أي رابط لوتيرة مباشرة", "Share Sheet Clipper"),

    // Group E: Notebook & Search
    RICH_BLOCK_NOTEBOOK(FeatureGroup.NOTEBOOK, true, true, "الدفتر الذكي بالبلوكات", "عناوين وقوائم وجداول وكود وملاحظات صوتية", "Rich Block Notebook"),
    PER_BLOCK_RTL_LTR(FeatureGroup.NOTEBOOK, true, true, "اتجاه مستقل لكل فقرة", "عربي وإنجليزي جنب بعض من غير لخبطة", "Per-Block RTL/LTR"),
    DAILY_NOTES_BACKLINKS(FeatureGroup.NOTEBOOK, true, true, "ملاحظات يومية وروابط", "ربط الملاحظات والمهام بـ [[اسم]]", "Daily Notes & Backlinks"),
    GLOBAL_FTS_SEARCH_TRASH(FeatureGroup.NOTEBOOK, true, true, "البحث الفوري وسلة المحذوفات", "بحث سريع جداً واسترجاع المحذوف خلال 30 يوم", "Instant Search & Trash"),

    // Group G: Android Superpowers
    GLANCE_WIDGETS(FeatureGroup.ANDROID_UX, true, true, "ويدجت الشاشة الرئيسية", "4 ويدجت تفاعلية للصلاة والمهام والعادات", "Glance Home Widgets"),
    QUICK_SETTINGS_TILE(FeatureGroup.ANDROID_UX, true, true, "زر الإضافة السريعة", "أضف مهمة من شريط الإشعارات في أي وقت", "Quick Settings Tile"),

    // Group H: Privacy & Sync
    BIOMETRIC_LOCK(FeatureGroup.PRIVACY_SYNC, false, true, "قفل البصمة", "اقفل التطبيق كله أو الدفتر بس بالبصمة", "Biometric Lock"),
    ENCRYPTED_LOCAL_BACKUP(FeatureGroup.PRIVACY_SYNC, true, true, "نسخ احتياطي مشفّر", "ملف .wateera مشفّر بـ AES-256 أوفلاين", "Encrypted Local Backup"),
    GOOGLE_DRIVE_SYNC(FeatureGroup.PRIVACY_SYNC, false, true, "مزامنة Google Drive", "حفظ اختياري في مجلد Wateera Backups", "Google Drive Sync"),
    GOOGLE_CALENDAR_SYNC(FeatureGroup.PRIVACY_SYNC, false, true, "ربط التقويم", "استيراد مواعيد تقويم الهاتف", "Calendar Sync"),
    LEARNING_COMMUNITY_CARDS(FeatureGroup.PRIVACY_SYNC, false, true, "مجتمع التعلم", "مشاركة كروت مصادر التعلم بشكل اختياري", "Learning Community")
}

enum class FeaturePreset(
    val titleArEg: String,
    val descArEg: String,
    val titleEn: String,
    @androidx.annotation.StringRes val titleRes: Int
) {
    CALM_MINIMALIST(
        "الوضع الرايق",
        "النهاردة + العادات + مواقيت الصلاة + الدفتر بس",
        "Calm Minimalist",
        com.wateera.app.R.string.onb_preset_calm_title
    ),
    FULL_POWER(
        "الوضع المتكامل",
        "كل الميزات شغالة لتنظيم شامل",
        "Full Power Suite",
        com.wateera.app.R.string.onb_preset_full_title
    ),
    STUDENT_LEARNER(
        "وضع الطالب والمتعلم",
        "الخط الزمني + بومودورو + الأهداف + مصادر التعلم + الدفتر",
        "Student & Self-Learner",
        com.wateera.app.R.string.onb_preset_student_title
    ),
    CUSTOM(
        "تخصيص يدوي",
        "اختار كل ميزة على مزاجك",
        "Custom",
        com.wateera.app.R.string.preset_custom_title
    );

    fun enabledSet(): Set<WateeraFeature> = when (this) {
        CALM_MINIMALIST -> setOf(
            WateeraFeature.TODAY_HUB,
            WateeraFeature.HABIT_TRACKER_HEATMAP,
            WateeraFeature.STREAK_FREEZE_REST_DAYS,
            WateeraFeature.GENTLE_LOW_PRESSURE_MODE,
            WateeraFeature.PRAYER_TIMES_QIBLA,
            WateeraFeature.ATHKAR_AND_KHATMAH,
            WateeraFeature.RICH_BLOCK_NOTEBOOK,
            WateeraFeature.PER_BLOCK_RTL_LTR,
            WateeraFeature.GLOBAL_FTS_SEARCH_TRASH,
            WateeraFeature.ENCRYPTED_LOCAL_BACKUP
        )
        FULL_POWER -> WateeraFeature.entries.filter {
            it != WateeraFeature.LEARNING_COMMUNITY_CARDS &&
                it != WateeraFeature.GOOGLE_DRIVE_SYNC &&
                it != WateeraFeature.GOOGLE_CALENDAR_SYNC &&
                it != WateeraFeature.BIOMETRIC_LOCK
        }.toSet()
        STUDENT_LEARNER -> setOf(
            WateeraFeature.TODAY_HUB,
            WateeraFeature.VISUAL_TIMELINE,
            WateeraFeature.WEEKLY_RECURRING_GRID,
            WateeraFeature.DUAL_DATES_DEADLINE,
            WateeraFeature.NLP_AND_VOICE_RAMBLE,
            WateeraFeature.POMODORO_AND_AMBIENT,
            WateeraFeature.HABIT_TRACKER_HEATMAP,
            WateeraFeature.EVENT_COUNTDOWNS,
            WateeraFeature.PRAYER_TIMES_QIBLA,
            WateeraFeature.GOAL_ROADMAPS_KANBAN,
            WateeraFeature.LEARNING_RESOURCES_HUB,
            WateeraFeature.SHARE_SHEET_CLIPPER,
            WateeraFeature.RICH_BLOCK_NOTEBOOK,
            WateeraFeature.PER_BLOCK_RTL_LTR,
            WateeraFeature.DAILY_NOTES_BACKLINKS,
            WateeraFeature.GLOBAL_FTS_SEARCH_TRASH,
            WateeraFeature.GLANCE_WIDGETS,
            WateeraFeature.QUICK_SETTINGS_TILE,
            WateeraFeature.ENCRYPTED_LOCAL_BACKUP
        )
        CUSTOM -> WateeraFeature.entries.filter { it.defaultEnabled }.toSet()
    }
}

data class FeatureFlags(
    val enabledFeatures: Set<WateeraFeature> = WateeraFeature.entries.filter { it.defaultEnabled }.toSet(),
    val activePreset: FeaturePreset = FeaturePreset.CUSTOM
) {
    fun isEnabled(feature: WateeraFeature): Boolean =
        !feature.canDisable || enabledFeatures.contains(feature)
}

@Singleton
class FeatureFlagRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val presetKey = stringPreferencesKey("feature_preset")

    private fun featureKey(feature: WateeraFeature) =
        booleanPreferencesKey("ff_${feature.name.lowercase()}")

    val featureFlags: Flow<FeatureFlags> = dataStore.data.map { prefs ->
        val enabled = WateeraFeature.entries.filter { feature ->
            if (!feature.canDisable) true
            else prefs[featureKey(feature)] ?: feature.defaultEnabled
        }.toSet()
        val presetName = prefs[presetKey]
        val preset = FeaturePreset.entries.firstOrNull { it.name == presetName } ?: FeaturePreset.CUSTOM
        FeatureFlags(enabledFeatures = enabled, activePreset = preset)
    }

    suspend fun setFeatureEnabled(feature: WateeraFeature, enabled: Boolean) {
        if (!feature.canDisable) return
        dataStore.edit { prefs ->
            prefs[featureKey(feature)] = enabled
            prefs[presetKey] = FeaturePreset.CUSTOM.name
        }
    }

    suspend fun applyPreset(preset: FeaturePreset) {
        val enabledSet = preset.enabledSet()
        dataStore.edit { prefs ->
            WateeraFeature.entries.forEach { feature ->
                prefs[featureKey(feature)] = !feature.canDisable || enabledSet.contains(feature)
            }
            prefs[presetKey] = preset.name
        }
    }
}
