package com.wateera.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.R
import com.wateera.app.core.alarms.AlarmScheduler
import com.wateera.app.core.audio.AmbientTrack
import com.wateera.app.core.auth.SignedInAccount
import com.wateera.app.core.auth.WateeraAuthManager
import com.wateera.app.core.common.UiFeedbackBus
import com.wateera.app.core.database.AnnouncementDao
import com.wateera.app.core.database.AnnouncementEntity
import com.wateera.app.core.database.GlobalSearchFtsEntity
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.CityPreset
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.prayer.PrayerEngine
import com.wateera.app.core.preferences.AppLocaleMode
import com.wateera.app.core.preferences.CalculationMethod
import com.wateera.app.core.preferences.LockScope
import com.wateera.app.core.preferences.PreferencesRepository
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.preferences.WateeraFont
import com.wateera.app.core.repository.WateeraRepository
import com.wateera.app.core.security.CryptoBackupManager
import com.wateera.app.core.sync.DeviceRegistryPayload
import com.wateera.app.core.sync.GoogleDriveSyncManager
import com.wateera.app.core.sync.RegisteredDevice
import com.wateera.app.core.time.TodayDateProvider
import com.wateera.app.core.updater.GitHubUpdateChecker
import com.wateera.app.core.updater.UpdateCheckResult
import com.wateera.app.domain.usecase.GetPrayerTimesUseCase
import com.wateera.app.widgets.WateeraWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.openid.appauth.AuthorizationService
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

data class PomodoroState(
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val linkedTaskId: String? = null,
    val linkedTaskTitle: String = "",
    val ambientTrack: AmbientTrack = AmbientTrack.NONE,
    val ambientVolume: Float = 0.45f
)

/**
 * Shell, Studio, Onboarding, Global Search/Trash, Auth/Backup, and Update Coordinator ViewModel.
 * Feature-specific domain state for Today, Rhythm, and Growth is owned exclusively by
 * [com.wateera.app.feature.today.TodayViewModel], [com.wateera.app.feature.rhythm.RhythmViewModel],
 * and [com.wateera.app.feature.growth.GrowthViewModel].
 */
@HiltViewModel
class WateeraViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    val repository: WateeraRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val cryptoBackupManager: CryptoBackupManager,
    private val googleDriveSyncManager: GoogleDriveSyncManager,
    val authManager: WateeraAuthManager,
    private val announcementDao: AnnouncementDao,
    private val todayDateProvider: TodayDateProvider,
    private val feedbackBus: UiFeedbackBus,
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase
) : ViewModel() {

    val todayEpochDay: StateFlow<Long> = todayDateProvider.todayEpochDay

    fun refreshTodayIfChanged() {
        if (todayDateProvider.refreshIfChanged()) {
            val current = todayEpochDay.value
            viewModelScope.launch {
                val prayers = computeTodayPrayers(prefs.value, LocalDate.ofEpochDay(current))
                repository.resolvePrayerAnchoredTasks(prayers)
            }
        }
    }

    val announcements: StateFlow<List<com.wateera.app.core.database.AnnouncementEntity>> =
        announcementDao.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _checkingAnnouncements = MutableStateFlow(false)
    val checkingAnnouncements: StateFlow<Boolean> = _checkingAnnouncements.asStateFlow()

    val featureFlags: StateFlow<FeatureFlags> = featureFlagRepository.featureFlags
        .stateIn(viewModelScope, SharingStarted.Eagerly, FeatureFlags())

    val prefs: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val trashedTasks: StateFlow<List<TaskEntity>> = repository.trashedTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedNotes: StateFlow<List<NoteEntity>> = repository.trashedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pomodoroSessions: StateFlow<List<PomodoroSessionEntity>> = repository.pomodoroSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchResults = MutableStateFlow<List<GlobalSearchFtsEntity>>(emptyList())
    val searchResults: StateFlow<List<GlobalSearchFtsEntity>> = _searchResults.asStateFlow()
    private var searchJob: Job? = null

    val toastMessage: SharedFlow<String> = feedbackBus.messages


    private val _appUnlocked = MutableStateFlow(false)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    private val _notebookUnlocked = MutableStateFlow(false)
    val notebookUnlocked: StateFlow<Boolean> = _notebookUnlocked.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateState: StateFlow<UpdateCheckResult> = _updateState.asStateFlow()

    private val _updateDownloadProgress = MutableStateFlow<Float?>(null)
    val updateDownloadProgress: StateFlow<Float?> = _updateDownloadProgress.asStateFlow()

    private val _deviceRegistry = MutableStateFlow<DeviceRegistryPayload?>(null)
    val deviceRegistry: StateFlow<DeviceRegistryPayload?> = _deviceRegistry.asStateFlow()

    private val _signedInAccount = MutableStateFlow<SignedInAccount?>(null)
    val signedInAccount: StateFlow<SignedInAccount?> = _signedInAccount.asStateFlow()

    private val _syncBusy = MutableStateFlow(false)
    val syncBusy: StateFlow<Boolean> = _syncBusy.asStateFlow()

    private val _authStatusMessage = MutableStateFlow("")
    val authStatusMessage: StateFlow<String> = _authStatusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.ensureDeviceId()
            _signedInAccount.value = authManager.loadPersistedAccount()
            repository.seedStarterDataIfEmpty()
            val p = preferencesRepository.preferences.first()
            repository.purgeExpiredTrash(p.trashRetentionDays)
            val prayers = computeTodayPrayers(p)
            repository.resolvePrayerAnchoredTasks(prayers)
            if (p.autoCheckUpdates) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            _updateState.value = UpdateCheckResult.Checking
            val result = GitHubUpdateChecker.checkForUpdate(com.wateera.app.BuildConfig.VERSION_NAME)
            _updateState.value = result
            if (manual) {
                when (result) {
                    is UpdateCheckResult.UpToDate -> notify("أنت على آخر إصدار (${result.currentVersion}) ✓")
                    is UpdateCheckResult.NoReleasesPublished -> notify("لسه مفيش إصدار منشور على GitHub Releases")
                    is UpdateCheckResult.UpdateAvailable -> notify("يتوفر تحديث جديد: v${result.latestVersion}!")
                    is UpdateCheckResult.Error -> notify(result.message)
                    else -> Unit
                }
            }
        }
    }

    fun setAnnouncementsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAnnouncementsEnabled(enabled)
        }
    }

    fun refreshAnnouncements(manual: Boolean = true) {
        if (_checkingAnnouncements.value) return
        viewModelScope.launch {
            _checkingAnnouncements.value = true
            val account = authManager.loadPersistedAccount()
            val result = com.wateera.app.core.push.GitHubAnnouncementManager.checkAndDisplay(
                context = appContext,
                announcementDao = announcementDao,
                preferencesRepository = preferencesRepository,
                signedInEmail = account?.email,
                isEmailVerified = account?.isEmailVerified == true,
                force = manual
            )
            _checkingAnnouncements.value = false
            if (manual) {
                when {
                    result.errorMessage != null -> notify(result.errorMessage)
                    result.newCount > 0 -> notify("وصلتك ${result.newCount} رسالة جديدة من وتيرة ✓")
                    else -> notify("لا توجد رسائل جديدة حالياً ✓")
                }
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context, downloadUrl: String) {
        viewModelScope.launch {
            _updateDownloadProgress.value = 0f
            val res = GitHubUpdateChecker.downloadApk(context, downloadUrl) { p ->
                _updateDownloadProgress.value = p
            }
            _updateDownloadProgress.value = null
            res.onSuccess { apkFile ->
                runCatching {
                    context.startActivity(GitHubUpdateChecker.installApkIntent(context, apkFile))
                }.onFailure {
                    notify("تعذر فتح المثبّت — جرّب التحميل من المتصفح")
                }
            }.onFailure { err ->
                notify(err.message ?: "فشل تحميل التحديث")
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateCheckResult.Idle
        _updateDownloadProgress.value = null
    }

    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setAutoCheckUpdates(enabled)
    }

    fun onNativeSignInReady(account: SignedInAccount, accessToken: String) {
        viewModelScope.launch {
            val persisted = authManager.persistNativeSession(account, accessToken)
            _signedInAccount.value = persisted
            preferencesRepository.setGoogleDriveAccount(persisted.email, "")
            _authStatusMessage.value = "متصل بحساب ${persisted.email}"
            notify("تم تسجيل الدخول بنجاح: ${persisted.displayName.ifBlank { persisted.email }} ✓")
            performDriveUploadWithToken(accessToken, persisted.email, "")
        }
    }

    fun handleBrowserAuthResult(intent: Intent, authService: AuthorizationService) {
        viewModelScope.launch {
            _syncBusy.value = true
            val res = authManager.handleBrowserAuthResult(intent, authService)
            _syncBusy.value = false
            res.onSuccess { account ->
                _signedInAccount.value = account
                preferencesRepository.setGoogleDriveAccount(account.email, "")
                _authStatusMessage.value = "متصل عبر المتصفح (${account.email})"
                notify(appContext.getString(R.string.toast_signed_in))
            }.onFailure { err ->
                _authStatusMessage.value = err.message ?: "فشل تسجيل الدخول"
                notify(_authStatusMessage.value)
            }
        }
    }

    fun signOutGoogleDrive() = viewModelScope.launch {
        authManager.clearSession()
        preferencesRepository.clearGoogleDriveAccount()
        _signedInAccount.value = null
        _deviceRegistry.value = null
        _authStatusMessage.value = ""
        notify(appContext.getString(R.string.toast_drive_signed_out))
    }

    fun syncWithGoogleDrive(authService: AuthorizationService, passphrase: String = "") {
        viewModelScope.launch {
            _syncBusy.value = true
            try {
                val tokenRes = authManager.getValidAccessToken(authService)
                val token = tokenRes.getOrElse { err ->
                    notify(err.message ?: "سجّل دخول بحساب Google الأول")
                    return@launch
                }
                val email = _signedInAccount.value?.email.orEmpty()
                performDriveUploadWithToken(token, email, passphrase)
            } finally {
                _syncBusy.value = false
            }
        }
    }

    private suspend fun performDriveUploadWithToken(token: String, email: String, passphrase: String) {
        val payload = repository.buildBackupPayload()
        val file = withContext(Dispatchers.IO) {
            cryptoBackupManager.exportEncryptedBackup(payload, passphrase)
        }
        val uploadResult = googleDriveSyncManager.uploadEncryptedBackup(token, file.readBytes())
        uploadResult.onSuccess { msg ->
            val deviceId = preferencesRepository.ensureDeviceId()
            val regResult = googleDriveSyncManager.syncDeviceRegistry(
                accessToken = token,
                currentDevice = RegisteredDevice(deviceId = deviceId, email = email)
            )
            regResult.onSuccess { _deviceRegistry.value = it }
            _signedInAccount.value?.let { acc ->
                val updated = acc.copy(lastSyncMillis = System.currentTimeMillis())
                _signedInAccount.value = updated
                authManager.saveAccount(updated)
            }
            notify(msg)
        }.onFailure { err ->
            notify(err.message ?: "فشلت المزامنة مع Google Drive")
        }
    }

    fun restoreFromGoogleDrive(authService: AuthorizationService, passphrase: String = "") {
        viewModelScope.launch {
            _syncBusy.value = true
            try {
                val tokenRes = authManager.getValidAccessToken(authService)
                val token = tokenRes.getOrElse { err ->
                    notify(err.message ?: "سجّل دخول بحساب Google الأول")
                    return@launch
                }
                val dlResult = googleDriveSyncManager.downloadEncryptedBackup(token)
                dlResult.onSuccess { bytes ->
                    importEncryptedBackup(bytes, passphrase)
                }.onFailure { err ->
                    notify(err.message ?: "تعذر تنزيل النسخة من Google Drive")
                }
            } finally {
                _syncBusy.value = false
            }
        }
    }

    fun computeTodayPrayers(p: UserPreferences = prefs.value, date: LocalDate = LocalDate.now()): DailyPrayerTimes =
        getPrayerTimesUseCase(p, date)

    fun notify(msg: String) {
        feedbackBus.emit(msg)
    }

    fun setAppUnlocked(unlocked: Boolean) { _appUnlocked.value = unlocked }
    fun setNotebookUnlocked(unlocked: Boolean) { _notebookUnlocked.value = unlocked }

    // Onboarding & Locale
    fun completeOnboarding(nickname: String, locale: AppLocaleMode) {
        viewModelScope.launch {
            preferencesRepository.completeOnboarding(nickname, locale)
            applyLocale(locale)
            val today = LocalDate.ofEpochDay(todayEpochDay.value)
            val prayers = computeTodayPrayers(prefs.value, today)
            val tomorrow = computeTodayPrayers(prefs.value, today.plusDays(1))
            alarmScheduler.scheduleDailyPrayers(prayers, prefs.value.preAdhanMinutes, tomorrow)
            com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
        }
    }

    fun setLocale(locale: AppLocaleMode) {
        setAppLanguageTag(locale.tag)
    }

    fun setAppLanguageTag(tag: String) {
        viewModelScope.launch {
            val normalized = tag.trim()
            if (normalized.isBlank()) {
                preferencesRepository.setUseSystemLocale(true)
                preferencesRepository.setAppLanguageTag("")
            } else {
                val mappedMode = when {
                    normalized.equals("ar-EG", ignoreCase = true) -> AppLocaleMode.EGYPTIAN
                    normalized.startsWith("ar", ignoreCase = true) -> AppLocaleMode.MSA
                    normalized.startsWith("ur", ignoreCase = true) -> AppLocaleMode.MSA
                    else -> AppLocaleMode.ENGLISH
                }
                preferencesRepository.setAppLanguageTag(normalized)
                preferencesRepository.setLocale(mappedMode)
            }
            com.wateera.app.core.locale.LocaleHelper.applyAppLocale(normalized)
        }
    }

    private fun applyLocale(locale: AppLocaleMode) {
        com.wateera.app.core.locale.LocaleHelper.applyAppLocale(locale.tag)
    }

    // Feature Flags
    fun toggleFeature(feature: WateeraFeature, enabled: Boolean) {
        viewModelScope.launch { featureFlagRepository.setFeatureEnabled(feature, enabled) }
    }

    fun applyPreset(preset: FeaturePreset) {
        viewModelScope.launch { featureFlagRepository.applyPreset(preset) }
    }

    // Preferences
    fun setNickname(name: String) = viewModelScope.launch { preferencesRepository.setNickname(name) }
    fun setThemePreset(id: String) = viewModelScope.launch { preferencesRepository.setThemePreset(id) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    fun setFontFamily(font: WateeraFont) = viewModelScope.launch { preferencesRepository.setFontFamily(font) }
    fun setFontScaleStep(step: Int) = viewModelScope.launch { preferencesRepository.setFontScaleStep(step) }
    fun setArabicFontPreset(preset: com.wateera.app.core.theme.ArabicFontPreset) =
        viewModelScope.launch { preferencesRepository.setArabicFontPreset(preset) }
    fun setEnglishFontPreset(preset: com.wateera.app.core.theme.EnglishFontPreset) =
        viewModelScope.launch { preferencesRepository.setEnglishFontPreset(preset) }
    fun setFontScalePercent(scale: Float) =
        viewModelScope.launch { preferencesRepository.setFontScalePercent(scale) }
    fun setSettingsLayoutStyle(style: com.wateera.app.core.preferences.SettingsLayoutStyle) =
        viewModelScope.launch { preferencesRepository.setSettingsLayoutStyle(style) }
    fun reopenOnboarding() = viewModelScope.launch {
        preferencesRepository.resetOnboarding()
    }

    fun setUseSystemLocale(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setUseSystemLocale(enabled)
        if (enabled) {
            com.wateera.app.core.locale.LocaleHelper.applyAppLocale(com.wateera.app.core.locale.LocaleHelper.TAG_SYSTEM)
        }
    }

    fun applyTemplatePack(pack: com.wateera.app.core.templates.SmartTemplatePack) {
        viewModelScope.launch {
            val mode = prefs.value.localeMode
            val existingTaskTitles = repository.tasks.first().map { it.title.trim().lowercase() }.toSet()
            val existingHabitTitles = repository.habits.first().map { it.title.trim().lowercase() }.toSet()
            var added = 0
            pack.taskDefs().forEach { def ->
                val alreadyExists = def.allTitlesLower().any { it in existingTaskTitles }
                if (!alreadyExists) {
                    repository.saveTask(
                        TaskEntity(
                            title = def.titleFor(mode),
                            scheduledEpochDay = todayEpochDay.value,
                            durationMinutes = def.durationMinutes,
                            priority = def.priority,
                            projectName = def.projectFor(mode),
                            prayerAnchor = def.prayerAnchor.name,
                            prayerOffsetMinutes = def.prayerOffsetMinutes,
                            recurrenceRule = def.recurrenceRule
                        )
                    )
                    added++
                }
            }
            pack.habitDefs().forEach { def ->
                val alreadyExists = def.allTitlesLower().any { it in existingHabitTitles }
                if (!alreadyExists) {
                    repository.saveHabit(
                        HabitEntity(title = def.titleFor(mode), colorHex = def.colorHex)
                    )
                    added++
                }
            }
            val packLabel = pack.labelFor(mode)
            com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
            notify(
                if (added > 0) {
                    appContext.getString(com.wateera.app.R.string.template_added_toast, packLabel, added)
                } else {
                    appContext.getString(com.wateera.app.R.string.template_already_added_toast, packLabel)
                }
            )
        }
    }
    fun setExpressiveMotion(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setExpressiveMotion(enabled) }
    fun setGroupByPrayer(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setGroupByPrayer(enabled) }
    fun setDailyCapacity(minutes: Int) = viewModelScope.launch { preferencesRepository.setDailyCapacity(minutes) }
    fun setCity(city: CityPreset) = viewModelScope.launch {
        preferencesRepository.setCity(city.nameAr, city.lat, city.lon, city.timeZoneId)
        preferencesRepository.setCalculationMethod(city.defaultMethod)
        val today = LocalDate.ofEpochDay(todayEpochDay.value)
        val prayers = PrayerEngine.calculate(today, city.lat, city.lon, city.timeZoneId, city.defaultMethod, prefs.value.hanafiAsr)
        val tomorrow = PrayerEngine.calculate(today.plusDays(1), city.lat, city.lon, city.timeZoneId, city.defaultMethod, prefs.value.hanafiAsr)
        repository.resolvePrayerAnchoredTasks(prayers)
        alarmScheduler.scheduleDailyPrayers(prayers, prefs.value.preAdhanMinutes, tomorrow)
    }
    fun setCalculationMethod(method: CalculationMethod) = viewModelScope.launch { preferencesRepository.setCalculationMethod(method) }
    fun setHanafiAsr(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setHanafiAsr(enabled) }
    fun setHijriOffset(days: Int) = viewModelScope.launch { preferencesRepository.setHijriOffset(days) }
    fun setPreAdhanMinutes(min: Int) = viewModelScope.launch { preferencesRepository.setPreAdhanMinutes(min) }
    fun setRamadanMode(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setRamadanMode(enabled) }
    fun setTrashRetentionDays(days: Int) = viewModelScope.launch { preferencesRepository.setTrashRetentionDays(days) }
    fun setLockScope(scope: LockScope) = viewModelScope.launch { preferencesRepository.setLockScope(scope) }
    fun setPrivacyBlur(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setPrivacyBlur(enabled) }
    fun setKhatmahTargetDays(days: Int) = viewModelScope.launch { preferencesRepository.setKhatmahTargetDays(days) }
    fun setQadaFastingTotal(days: Int) = viewModelScope.launch { preferencesRepository.setQadaFastingTotal(days) }
    fun setExcusedPause(active: Boolean) = viewModelScope.launch { preferencesRepository.setExcusedPauseActive(active) }

    fun restoreTask(id: String) = viewModelScope.launch { repository.restoreTask(id) }
    fun restoreNote(id: String) = viewModelScope.launch { repository.restoreNote(id) }

    fun clipSharedText(sharedText: String) {
        viewModelScope.launch {
            val urlRegex = Regex("""https?://\S+""")
            val url = urlRegex.find(sharedText)?.value.orEmpty()
            val title = sharedText.replace(url, "").trim().ifBlank {
                url.removePrefix("https://").removePrefix("http://").take(50).ifBlank { "رابط محفوظ من المشاركة" }
            }
            val type = when {
                "youtube.com" in url || "youtu.be" in url -> "VIDEO"
                "spotify" in url || "podcast" in url -> "PODCAST"
                else -> "ARTICLE"
            }
            repository.saveResource(LearningResourceEntity(title = title, url = url, type = type))
            notify(appContext.getString(R.string.toast_resource_saved))
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.app_name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // Global Search (debounced, stale queries cancelled)
    fun search(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(220)
            _searchResults.value = repository.searchGlobal(query)
        }
    }

    // Encrypted Local Backup (.wateera via Google Tink AES-256-GCM)
    fun exportEncryptedBackup(context: Context, passphrase: String) {
        viewModelScope.launch {
            runCatching {
                val payload = repository.buildBackupPayload()
                withContext(Dispatchers.IO) {
                    cryptoBackupManager.exportEncryptedBackup(payload, passphrase)
                }
            }.onSuccess { file ->
                notify(appContext.getString(R.string.toast_backup_created, file.name))
                shareFile(context, file, "application/octet-stream")
            }.onFailure { err ->
                notify(appContext.getString(R.string.toast_backup_failed, err.message ?: ""))
            }
        }
    }

    fun importEncryptedBackup(bytes: ByteArray, passphrase: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                cryptoBackupManager.importEncryptedBackup(bytes, passphrase)
            }
            result.onSuccess { payload ->
                repository.restoreFromBackupPayload(payload)
                notify(appContext.getString(R.string.toast_backup_restored))
            }.onFailure { err ->
                notify(err.message ?: appContext.getString(R.string.toast_backup_decrypt_error))
            }
        }
    }

    fun getAlarmHealth(): Pair<Boolean, Boolean> =
        alarmScheduler.canScheduleExactAlarms() to alarmScheduler.isIgnoringBatteryOptimizations()

}
