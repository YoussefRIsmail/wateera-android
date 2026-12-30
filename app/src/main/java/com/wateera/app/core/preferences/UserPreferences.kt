package com.wateera.app.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class AppLocaleMode(val tag: String, val label: String) {
    EGYPTIAN("ar-EG", "مصري لذيذ"),
    MSA("ar", "عربي فصحى"),
    ENGLISH("en", "English")
}

enum class ThemeMode(
    val labelAr: String,
    val labelEn: String,
    @androidx.annotation.StringRes val labelRes: Int
) {
    SYSTEM("تلقائي", "Auto", com.wateera.app.R.string.theme_mode_system),
    LIGHT("فاتح", "Light", com.wateera.app.R.string.theme_mode_light),
    SOFT_DARK("داكن هادئ", "Soft Dark", com.wateera.app.R.string.theme_mode_soft_dark),
    SOFT_OBSIDIAN("أوبسيديان داكن", "Soft Obsidian", com.wateera.app.R.string.theme_mode_soft_obsidian);

    companion object {
        fun fromStored(raw: String?): ThemeMode = when (raw) {
            "LIGHT" -> LIGHT
            "DARK", "SOFT_DARK" -> SOFT_DARK
            "AMOLED", "SOFT_OBSIDIAN" -> SOFT_OBSIDIAN
            "SYSTEM" -> SYSTEM
            else -> SYSTEM
        }
    }
}

enum class WateeraFont(val label: String) {
    CAIRO("Cairo"),
    TAJAWAL("Tajawal"),
    IBM_PLEX("IBM Plex Sans Arabic")
}

enum class LockScope(val labelAr: String, val labelEn: String) {
    NONE("بدون قفل", "Off"),
    NOTEBOOK_ONLY("الدفتر فقط", "Notebook only"),
    ENTIRE_APP("التطبيق بالكامل", "Entire app")
}

enum class SettingsLayoutStyle {
    HUB,       // M3 Expressive Category Hub + drill-down sub-pages (default)
    ACCORDION, // Single-screen expandable smart accordions
    BENTO      // Visual Bento dashboard tiles + grouped list
}

enum class CalculationMethod(val labelAr: String, val labelEn: String, val fajrAngle: Double, val ishaAngle: Double, val ishaIntervalMinutes: Int? = null) {
    EGYPT("الهيئة المصرية للمساحة", "Egyptian General Authority", 19.5, 17.5),
    UMM_AL_QURA("أم القرى", "Umm al-Qura", 18.5, 0.0, 90),
    MWL("رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0),
    ISNA("ISNA", "ISNA", 15.0, 15.0),
    KARACHI("كراتشي", "Karachi", 18.0, 18.0),
    GULF("الخليج", "Gulf", 19.5, 0.0, 90)
}

data class UserPreferences(
    val settingsLayoutStyle: SettingsLayoutStyle = SettingsLayoutStyle.HUB,
    val onboardingCompleted: Boolean = false,
    val nickname: String = "بطل",
    val localeMode: AppLocaleMode = AppLocaleMode.EGYPTIAN,
    val useSystemLocale: Boolean = false,
    val appLanguageTag: String = "ar-EG",
    val themePresetId: String = "nile_pulse",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val fontFamily: WateeraFont = WateeraFont.IBM_PLEX,
    val arabicFontPreset: com.wateera.app.core.theme.ArabicFontPreset = com.wateera.app.core.theme.ArabicFontPreset.IBM_PLEX_ARABIC,
    val englishFontPreset: com.wateera.app.core.theme.EnglishFontPreset = com.wateera.app.core.theme.EnglishFontPreset.PLUS_JAKARTA_SANS,
    val fontScaleStep: Int = 1, // legacy 0..3
    val fontScalePercent: Float = 1.0f, // 0.85f..1.25f slider
    val expressiveMotion: Boolean = true,
    val groupByPrayerIntervals: Boolean = false,
    val dailyCapacityMinutes: Int = 360,
    val xpPoints: Int = 120,
    val streakFreezesAvailable: Int = 2,
    val cityName: String = "القاهرة",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val timeZoneId: String = "Africa/Cairo",
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPT,
    val hanafiAsr: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val preAdhanMinutes: Int = 10,
    val ramadanMode: Boolean = false,
    val trashRetentionDays: Int = 30,
    val lockScope: LockScope = LockScope.NONE,
    val privacyBlurEnabled: Boolean = false,
    val pomodoroWorkMinutes: Int = 25,
    val pomodoroShortBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val khatmahTargetDays: Int = 30,
    val qadaFastingTotal: Int = 0,
    val excusedPauseActive: Boolean = false,
    val deviceId: String = "",
    val googleAccountEmail: String = "",
    val googleDriveToken: String = "",
    val autoCheckUpdates: Boolean = true,
    val announcementsEnabled: Boolean = true,
    val seenAnnouncementIds: Set<String> = emptySet(),
    val announcementsEtag: String = "",
    val lastAnnouncementCheckAt: Long = 0L
) {
    val fontScaleMultiplier: Float
        get() = fontScalePercent.coerceIn(0.85f, 1.25f)

    val level: Int
        get() = (xpPoints / 150) + 1

    val rankTitleArEg: String
        get() = when {
            level <= 1 -> "بداية موفقة"
            level == 2 -> "ماشي على الوتيرة"
            level == 3 -> "مظبّط يومه"
            level == 4 -> "برنس التنظيم"
            level == 5 -> "أسطورة الاستمرارية"
            else -> "وحش الإنجاز"
        }
}

@Singleton
class PreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val NICKNAME = stringPreferencesKey("nickname")
        val LOCALE = stringPreferencesKey("locale_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_SCALE = intPreferencesKey("font_scale_step")
        val EXPRESSIVE_MOTION = booleanPreferencesKey("expressive_motion")
        val GROUP_BY_PRAYER = booleanPreferencesKey("group_by_prayer")
        val DAILY_CAPACITY = intPreferencesKey("daily_capacity_minutes")
        val XP_POINTS = intPreferencesKey("xp_points")
        val FREEZES = intPreferencesKey("streak_freezes")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LAT = doublePreferencesKey("city_lat")
        val LON = doublePreferencesKey("city_lon")
        val TZ = stringPreferencesKey("city_tz")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val HANAFI_ASR = booleanPreferencesKey("hanafi_asr")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val PRE_ADHAN = intPreferencesKey("pre_adhan_min")
        val RAMADAN_MODE = booleanPreferencesKey("ramadan_mode")
        val TRASH_DAYS = intPreferencesKey("trash_retention_days")
        val LOCK_SCOPE = stringPreferencesKey("lock_scope")
        val PRIVACY_BLUR = booleanPreferencesKey("privacy_blur")
        val POMO_WORK = intPreferencesKey("pomo_work_min")
        val POMO_SHORT = intPreferencesKey("pomo_short_min")
        val POMO_LONG = intPreferencesKey("pomo_long_min")
        val KHATMAH_DAYS = intPreferencesKey("khatmah_target_days")
        val QADA_TOTAL = intPreferencesKey("qada_fasting_total")
        val EXCUSED_PAUSE = booleanPreferencesKey("excused_pause_active")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val GOOGLE_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_TOKEN = stringPreferencesKey("google_drive_token")
        val AUTO_UPDATE = booleanPreferencesKey("auto_check_updates")
        val ANNOUNCEMENTS_ENABLED = booleanPreferencesKey("announcements_enabled")
        val SEEN_ANNOUNCEMENTS = stringSetPreferencesKey("seen_announcement_ids")
        val ANNOUNCEMENTS_ETAG = stringPreferencesKey("announcements_etag")
        val LAST_ANNOUNCEMENT_CHECK = longPreferencesKey("last_announcement_check_at")
        val ARABIC_FONT = stringPreferencesKey("arabic_font_preset")
        val ENGLISH_FONT = stringPreferencesKey("english_font_preset")
        val FONT_SCALE_FLOAT = androidx.datastore.preferences.core.floatPreferencesKey("font_scale_percent")
        val USE_SYSTEM_LOCALE = booleanPreferencesKey("use_system_locale")
        val APP_LANGUAGE_TAG = stringPreferencesKey("app_language_tag")
        val SETTINGS_LAYOUT_STYLE = stringPreferencesKey("settings_layout_style")
    }

    val preferences: Flow<UserPreferences> = dataStore.data.map { p ->
        UserPreferences(
            settingsLayoutStyle = SettingsLayoutStyle.entries.firstOrNull { it.name == p[Keys.SETTINGS_LAYOUT_STYLE] }
                ?: SettingsLayoutStyle.HUB,
            onboardingCompleted = p[Keys.ONBOARDING] ?: false,
            nickname = p[Keys.NICKNAME] ?: "بطل",
            localeMode = AppLocaleMode.entries.firstOrNull { it.name == p[Keys.LOCALE] } ?: AppLocaleMode.EGYPTIAN,
            useSystemLocale = p[Keys.USE_SYSTEM_LOCALE] ?: false,
            appLanguageTag = p[Keys.APP_LANGUAGE_TAG] ?: "ar-EG",
            themePresetId = p[Keys.THEME_PRESET] ?: "nile_pulse",
            themeMode = ThemeMode.fromStored(p[Keys.THEME_MODE]),
            dynamicColorEnabled = p[Keys.DYNAMIC_COLOR] ?: false,
            fontFamily = WateeraFont.entries.firstOrNull { it.name == p[Keys.FONT_FAMILY] } ?: WateeraFont.IBM_PLEX,
            arabicFontPreset = com.wateera.app.core.theme.ArabicFontPreset.entries.firstOrNull { it.name == p[Keys.ARABIC_FONT] }
                ?: com.wateera.app.core.theme.ArabicFontPreset.IBM_PLEX_ARABIC,
            englishFontPreset = com.wateera.app.core.theme.EnglishFontPreset.entries.firstOrNull { it.name == p[Keys.ENGLISH_FONT] }
                ?: com.wateera.app.core.theme.EnglishFontPreset.PLUS_JAKARTA_SANS,
            fontScaleStep = p[Keys.FONT_SCALE] ?: 1,
            fontScalePercent = p[Keys.FONT_SCALE_FLOAT] ?: 1.0f,
            expressiveMotion = p[Keys.EXPRESSIVE_MOTION] ?: true,
            groupByPrayerIntervals = p[Keys.GROUP_BY_PRAYER] ?: false,
            dailyCapacityMinutes = p[Keys.DAILY_CAPACITY] ?: 360,
            xpPoints = p[Keys.XP_POINTS] ?: 120,
            streakFreezesAvailable = p[Keys.FREEZES] ?: 2,
            cityName = p[Keys.CITY_NAME] ?: "القاهرة",
            latitude = p[Keys.LAT] ?: 30.0444,
            longitude = p[Keys.LON] ?: 31.2357,
            timeZoneId = p[Keys.TZ] ?: "Africa/Cairo",
            calculationMethod = CalculationMethod.entries.firstOrNull { it.name == p[Keys.CALC_METHOD] } ?: CalculationMethod.EGYPT,
            hanafiAsr = p[Keys.HANAFI_ASR] ?: false,
            hijriOffsetDays = p[Keys.HIJRI_OFFSET] ?: 0,
            preAdhanMinutes = p[Keys.PRE_ADHAN] ?: 10,
            ramadanMode = p[Keys.RAMADAN_MODE] ?: false,
            trashRetentionDays = p[Keys.TRASH_DAYS] ?: 30,
            lockScope = LockScope.entries.firstOrNull { it.name == p[Keys.LOCK_SCOPE] } ?: LockScope.NONE,
            privacyBlurEnabled = p[Keys.PRIVACY_BLUR] ?: false,
            pomodoroWorkMinutes = p[Keys.POMO_WORK] ?: 25,
            pomodoroShortBreakMinutes = p[Keys.POMO_SHORT] ?: 5,
            pomodoroLongBreakMinutes = p[Keys.POMO_LONG] ?: 15,
            khatmahTargetDays = p[Keys.KHATMAH_DAYS] ?: 30,
            qadaFastingTotal = p[Keys.QADA_TOTAL] ?: 0,
            excusedPauseActive = p[Keys.EXCUSED_PAUSE] ?: false,
            deviceId = p[Keys.DEVICE_ID] ?: "",
            googleAccountEmail = p[Keys.GOOGLE_EMAIL] ?: "",
            googleDriveToken = "",
            autoCheckUpdates = p[Keys.AUTO_UPDATE] ?: true,
            announcementsEnabled = p[Keys.ANNOUNCEMENTS_ENABLED] ?: true,
            seenAnnouncementIds = p[Keys.SEEN_ANNOUNCEMENTS] ?: emptySet(),
            announcementsEtag = p[Keys.ANNOUNCEMENTS_ETAG] ?: "",
            lastAnnouncementCheckAt = p[Keys.LAST_ANNOUNCEMENT_CHECK] ?: 0L
        )
    }

    suspend fun completeOnboarding(nickname: String, locale: AppLocaleMode) {
        dataStore.edit {
            it[Keys.ONBOARDING] = true
            if (nickname.isNotBlank()) it[Keys.NICKNAME] = nickname.trim()
            it[Keys.LOCALE] = locale.name
            it[Keys.USE_SYSTEM_LOCALE] = false
            it[Keys.APP_LANGUAGE_TAG] = locale.tag
        }
    }

    suspend fun resetOnboarding() {
        dataStore.edit { it[Keys.ONBOARDING] = false }
    }

    suspend fun ensureDeviceId(): String {
        var id = ""
        dataStore.edit {
            it.remove(Keys.GOOGLE_TOKEN) // Scrub any historical plaintext token on startup
            val current = it[Keys.DEVICE_ID]
            if (current.isNullOrBlank()) {
                id = java.util.UUID.randomUUID().toString()
                it[Keys.DEVICE_ID] = id
            } else {
                id = current
            }
        }
        return id
    }

    /**
     * Stores ONLY the non-secret signed-in display email in DataStore and scrubs any legacy
     * plaintext `google_drive_token` entry. OAuth tokens live exclusively in Tink-encrypted WateeraAuthManager.
     */
    @Suppress("UNUSED_PARAMETER")
    suspend fun setGoogleDriveAccount(email: String, token: String = "") = dataStore.edit {
        it[Keys.GOOGLE_EMAIL] = email.trim()
        it.remove(Keys.GOOGLE_TOKEN)
    }

    suspend fun clearGoogleDriveAccount() = dataStore.edit {
        it[Keys.GOOGLE_EMAIL] = ""
        it.remove(Keys.GOOGLE_TOKEN)
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) = dataStore.edit { it[Keys.AUTO_UPDATE] = enabled }

    suspend fun setAnnouncementsEnabled(enabled: Boolean) = dataStore.edit {
        it[Keys.ANNOUNCEMENTS_ENABLED] = enabled
    }

    suspend fun markAnnouncementSeen(id: String) = dataStore.edit {
        val current = it[Keys.SEEN_ANNOUNCEMENTS] ?: emptySet()
        it[Keys.SEEN_ANNOUNCEMENTS] = current + id
    }

    suspend fun setAnnouncementsEtag(etag: String) = dataStore.edit {
        it[Keys.ANNOUNCEMENTS_ETAG] = etag
    }

    suspend fun setLastAnnouncementCheckAt(timestamp: Long) = dataStore.edit {
        it[Keys.LAST_ANNOUNCEMENT_CHECK] = timestamp
    }

    suspend fun setArabicFontPreset(preset: com.wateera.app.core.theme.ArabicFontPreset) = dataStore.edit {
        it[Keys.ARABIC_FONT] = preset.name
    }

    suspend fun setEnglishFontPreset(preset: com.wateera.app.core.theme.EnglishFontPreset) = dataStore.edit {
        it[Keys.ENGLISH_FONT] = preset.name
    }

    suspend fun setFontScalePercent(scale: Float) = dataStore.edit {
        it[Keys.FONT_SCALE_FLOAT] = scale.coerceIn(0.85f, 1.25f)
    }

    suspend fun setNickname(name: String) = dataStore.edit { it[Keys.NICKNAME] = name.trim().ifEmpty { "بطل" } }
    suspend fun setLocale(locale: AppLocaleMode) = dataStore.edit {
        it[Keys.LOCALE] = locale.name
        it[Keys.USE_SYSTEM_LOCALE] = false
        it[Keys.APP_LANGUAGE_TAG] = locale.tag
    }
    suspend fun setUseSystemLocale(enabled: Boolean) = dataStore.edit {
        it[Keys.USE_SYSTEM_LOCALE] = enabled
    }
    suspend fun setAppLanguageTag(tag: String) = dataStore.edit {
        it[Keys.APP_LANGUAGE_TAG] = tag
        it[Keys.USE_SYSTEM_LOCALE] = tag.isBlank()
    }
    suspend fun setThemePreset(id: String) = dataStore.edit { it[Keys.THEME_PRESET] = id }
    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setDynamicColor(enabled: Boolean) = dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setFontFamily(font: WateeraFont) = dataStore.edit { it[Keys.FONT_FAMILY] = font.name }
    suspend fun setFontScaleStep(step: Int) = dataStore.edit { it[Keys.FONT_SCALE] = step.coerceIn(0, 3) }
    suspend fun setExpressiveMotion(enabled: Boolean) = dataStore.edit { it[Keys.EXPRESSIVE_MOTION] = enabled }
    suspend fun setGroupByPrayer(enabled: Boolean) = dataStore.edit { it[Keys.GROUP_BY_PRAYER] = enabled }
    suspend fun setDailyCapacity(minutes: Int) = dataStore.edit { it[Keys.DAILY_CAPACITY] = minutes.coerceIn(60, 960) }
    suspend fun addXp(delta: Int) = dataStore.edit { it[Keys.XP_POINTS] = ((it[Keys.XP_POINTS] ?: 120) + delta).coerceAtLeast(0) }
    suspend fun setStreakFreezes(count: Int) = dataStore.edit { it[Keys.FREEZES] = count.coerceAtLeast(0) }
    suspend fun setCity(name: String, lat: Double, lon: Double, tz: String) = dataStore.edit {
        it[Keys.CITY_NAME] = name
        it[Keys.LAT] = lat
        it[Keys.LON] = lon
        it[Keys.TZ] = tz
    }
    suspend fun setCalculationMethod(method: CalculationMethod) = dataStore.edit { it[Keys.CALC_METHOD] = method.name }
    suspend fun setHanafiAsr(enabled: Boolean) = dataStore.edit { it[Keys.HANAFI_ASR] = enabled }
    suspend fun setHijriOffset(days: Int) = dataStore.edit { it[Keys.HIJRI_OFFSET] = days.coerceIn(-2, 2) }
    suspend fun setPreAdhanMinutes(minutes: Int) = dataStore.edit { it[Keys.PRE_ADHAN] = minutes.coerceIn(0, 45) }
    suspend fun setRamadanMode(enabled: Boolean) = dataStore.edit { it[Keys.RAMADAN_MODE] = enabled }
    suspend fun setTrashRetentionDays(days: Int) = dataStore.edit { it[Keys.TRASH_DAYS] = days.coerceIn(7, 30) }
    suspend fun setLockScope(scope: LockScope) = dataStore.edit { it[Keys.LOCK_SCOPE] = scope.name }
    suspend fun setPrivacyBlur(enabled: Boolean) = dataStore.edit { it[Keys.PRIVACY_BLUR] = enabled }
    suspend fun setPomodoroDurations(work: Int, shortB: Int, longB: Int) = dataStore.edit {
        it[Keys.POMO_WORK] = work.coerceIn(5, 90)
        it[Keys.POMO_SHORT] = shortB.coerceIn(1, 30)
        it[Keys.POMO_LONG] = longB.coerceIn(5, 60)
    }
    suspend fun setKhatmahTargetDays(days: Int) = dataStore.edit { it[Keys.KHATMAH_DAYS] = days.coerceIn(3, 180) }
    suspend fun setQadaFastingTotal(days: Int) = dataStore.edit { it[Keys.QADA_TOTAL] = days.coerceAtLeast(0) }
    suspend fun setExcusedPauseActive(active: Boolean) = dataStore.edit { it[Keys.EXCUSED_PAUSE] = active }
    suspend fun setSettingsLayoutStyle(style: SettingsLayoutStyle) = dataStore.edit {
        it[Keys.SETTINGS_LAYOUT_STYLE] = style.name
    }
}
