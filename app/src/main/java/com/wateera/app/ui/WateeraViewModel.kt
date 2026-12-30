package com.wateera.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.alarms.AlarmScheduler
import com.wateera.app.core.audio.AmbientAudioPlayer
import com.wateera.app.core.audio.AmbientTrack
import com.wateera.app.core.database.CountdownEntity
import com.wateera.app.core.database.GlobalSearchFtsEntity
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.HabitLogEntity
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.PomodoroSessionEntity
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.database.WorshipLogEntity
import com.wateera.app.core.export.NoteExporter
import com.wateera.app.core.feature.FeatureFlagRepository
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.nlp.ArabicTaskNlpParser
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
import com.wateera.app.core.auth.NativeAuthStepResult
import com.wateera.app.core.auth.SignedInAccount
import com.wateera.app.core.auth.WateeraAuthManager
import com.wateera.app.core.security.CryptoBackupManager
import com.wateera.app.core.sync.DeviceRegistryPayload
import com.wateera.app.core.sync.GoogleDriveSyncManager
import com.wateera.app.core.sync.RegisteredDevice
import com.wateera.app.core.sync.WATEERA_MASTER_EMAIL
import com.wateera.app.core.updater.GitHubUpdateChecker
import com.wateera.app.core.updater.UpdateCheckResult
import net.openid.appauth.AuthorizationService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.SystemClock
import com.wateera.app.R
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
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

@HiltViewModel
class WateeraViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    val repository: WateeraRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val ambientAudioPlayer: AmbientAudioPlayer,
    private val cryptoBackupManager: CryptoBackupManager,
    private val googleDriveSyncManager: GoogleDriveSyncManager,
    val authManager: WateeraAuthManager,
    private val announcementDao: com.wateera.app.core.database.AnnouncementDao
) : ViewModel() {

    private val _todayEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())
    val todayEpochDay: StateFlow<Long> = _todayEpochDay.asStateFlow()

    fun refreshTodayIfChanged() {
        val current = LocalDate.now().toEpochDay()
        if (_todayEpochDay.value != current) {
            _todayEpochDay.value = current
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

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedTasks: StateFlow<List<TaskEntity>> = repository.trashedTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitLogs: StateFlow<List<HabitLogEntity>> = _todayEpochDay
        .flatMapLatest { day -> repository.observeHabitLogs(day - 365) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roadmaps: StateFlow<List<RoadmapEntity>> = repository.roadmaps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestones: StateFlow<List<MilestoneEntity>> = repository.milestones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resources: StateFlow<List<LearningResourceEntity>> = repository.resources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedNotes: StateFlow<List<NoteEntity>> = repository.trashedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayWorship: StateFlow<WorshipLogEntity?> = _todayEpochDay
        .flatMapLatest { day -> repository.observeWorshipDay(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val countdowns: StateFlow<List<CountdownEntity>> = repository.countdowns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pomodoroSessions: StateFlow<List<PomodoroSessionEntity>> = repository.pomodoroSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchResults = MutableStateFlow<List<GlobalSearchFtsEntity>>(emptyList())
    val searchResults: StateFlow<List<GlobalSearchFtsEntity>> = _searchResults.asStateFlow()
    private var searchJob: Job? = null

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _pomodoro = MutableStateFlow(PomodoroState())
    val pomodoro: StateFlow<PomodoroState> = _pomodoro.asStateFlow()
    private var pomodoroJob: Job? = null
    private var pomodoroEndElapsedMs: Long = 0L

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
            _pomodoro.value = _pomodoro.value.copy(
                totalSeconds = p.pomodoroWorkMinutes * 60,
                remainingSeconds = p.pomodoroWorkMinutes * 60
            )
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
        PrayerEngine.calculate(
            date = date,
            latitude = p.latitude,
            longitude = p.longitude,
            timeZoneId = p.timeZoneId,
            method = p.calculationMethod,
            hanafiAsr = p.hanafiAsr
        )

    fun notify(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    fun setAppUnlocked(unlocked: Boolean) { _appUnlocked.value = unlocked }
    fun setNotebookUnlocked(unlocked: Boolean) { _notebookUnlocked.value = unlocked }

    // Onboarding & Locale
    fun completeOnboarding(nickname: String, locale: AppLocaleMode) {
        viewModelScope.launch {
            preferencesRepository.completeOnboarding(nickname, locale)
            applyLocale(locale)
            val today = LocalDate.ofEpochDay(_todayEpochDay.value)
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
            val existingTaskTitles = tasks.value.map { it.title.trim().lowercase() }.toSet()
            val existingHabitTitles = habits.value.map { it.title.trim().lowercase() }.toSet()
            var added = 0
            pack.taskDefs().forEach { def ->
                val alreadyExists = def.allTitlesLower().any { it in existingTaskTitles }
                if (!alreadyExists) {
                    repository.saveTask(
                        TaskEntity(
                            title = def.titleFor(mode),
                            scheduledEpochDay = _todayEpochDay.value,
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
        val today = LocalDate.ofEpochDay(_todayEpochDay.value)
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

    // Tasks
    suspend fun addTaskFromNlpAndAwait(raw: String, scheduledDay: Long = _todayEpochDay.value) {
        if (raw.isBlank()) return
        val draft = ArabicTaskNlpParser.parse(raw, LocalDate.ofEpochDay(scheduledDay))
        val entity = draft.toEntity(scheduledDay)
        repository.saveTask(entity)
        if (entity.prayerAnchor != "NONE") {
            repository.resolvePrayerAnchoredTasks(computeTodayPrayers())
        } else {
            alarmScheduler.scheduleTaskReminder(entity)
        }
        com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
        notify(appContext.getString(R.string.toast_task_added))
    }

    fun addTaskFromNlp(raw: String, scheduledDay: Long = _todayEpochDay.value) {
        if (raw.isBlank()) return
        viewModelScope.launch { addTaskFromNlpAndAwait(raw, scheduledDay) }
    }

    fun addTasksBatch(tasks: List<TaskEntity>) {
        viewModelScope.launch {
            tasks.forEach { repository.saveTask(it) }
            notify(appContext.getString(R.string.toast_tasks_batch_added, tasks.size))
        }
    }

    fun saveTask(task: TaskEntity) = viewModelScope.launch {
        repository.saveTask(task)
        alarmScheduler.scheduleTaskReminder(task)
        com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            val done = repository.toggleTaskComplete(task)
            if (done) alarmScheduler.cancelTaskReminder(task.id) else alarmScheduler.scheduleTaskReminder(task.copy(isCompleted = false))
            com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
            if (done) {
                if (featureFlags.value.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
                    preferencesRepository.addXp(25)
                }
                notify(appContext.getString(R.string.toast_task_completed))
            }
        }
    }

    fun snoozeTask(task: TaskEntity) = viewModelScope.launch {
        repository.snoozeTaskToTomorrow(task)
        notify(appContext.getString(R.string.toast_task_snoozed))
    }

    fun deleteTask(id: String) = viewModelScope.launch {
        repository.deleteTask(id)
        alarmScheduler.cancelTaskReminder(id)
        com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
        notify(appContext.getString(R.string.toast_moved_to_trash))
    }

    fun restoreTask(id: String) = viewModelScope.launch { repository.restoreTask(id) }

    fun replanRemaining() = viewModelScope.launch {
        val now = LocalTime.now()
        val moved = repository.replanRemaining(_todayEpochDay.value, now.hour * 60 + now.minute)
        notify(
            if (moved > 0) appContext.getString(R.string.toast_replan_moved, moved)
            else appContext.getString(R.string.toast_replan_none)
        )
    }

    fun rollIncompleteToTomorrow() = viewModelScope.launch {
        val count = repository.rollIncompleteToTomorrow(_todayEpochDay.value)
        notify(
            if (count > 0) appContext.getString(R.string.toast_rollover_moved, count)
            else appContext.getString(R.string.toast_rollover_none)
        )
    }

    fun applyQuickTemplate(name: String) {
        viewModelScope.launch {
            val worshipProj = appContext.getString(R.string.tpl_project_worship)
            val (labelRes, entity) = when (name) {
                "prayers", "صلوات" -> R.string.tpl_prayers to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_prayers),
                    scheduledEpochDay = _todayEpochDay.value,
                    prayerAnchor = "FAJR",
                    prayerOffsetMinutes = 5,
                    durationMinutes = 15,
                    projectName = worshipProj
                )
                "athkar", "أذكار" -> R.string.tpl_athkar to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_athkar),
                    scheduledEpochDay = _todayEpochDay.value,
                    prayerAnchor = "ASR",
                    prayerOffsetMinutes = 15,
                    durationMinutes = 10,
                    projectName = worshipProj
                )
                "quran", "قرآن" -> R.string.tpl_quran to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_quran),
                    scheduledEpochDay = _todayEpochDay.value,
                    prayerAnchor = "FAJR",
                    prayerOffsetMinutes = 20,
                    durationMinutes = 20,
                    projectName = worshipProj
                )
                "workout", "رياضة" -> R.string.tpl_workout to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_workout),
                    scheduledEpochDay = _todayEpochDay.value,
                    startTimeMinutes = 1050,
                    durationMinutes = 30,
                    energyLevel = "HIGH"
                )
                "reading", "قراءة" -> R.string.tpl_reading to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_reading),
                    scheduledEpochDay = _todayEpochDay.value,
                    startTimeMinutes = 1260,
                    durationMinutes = 25,
                    energyLevel = "LOW"
                )
                else -> R.string.tpl_water to TaskEntity(
                    title = appContext.getString(R.string.tpl_title_water),
                    scheduledEpochDay = _todayEpochDay.value,
                    durationMinutes = 5,
                    energyLevel = "LOW"
                )
            }
            repository.saveTask(entity)
            repository.resolvePrayerAnchoredTasks(computeTodayPrayers())
            com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
            notify(appContext.getString(R.string.toast_template_added, appContext.getString(labelRes)))
        }
    }

    // Habits & Countdowns
    fun saveHabit(habit: HabitEntity) = viewModelScope.launch { repository.saveHabit(habit); com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext) }
    fun deleteHabit(id: String) = viewModelScope.launch { repository.deleteHabit(id); com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext) }
    fun toggleHabit(habit: HabitEntity, epochDay: Long = _todayEpochDay.value, increment: Int = 1) = viewModelScope.launch {
        val newlyCompleted = repository.toggleHabitLog(habit, epochDay, increment)
        com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
        if (newlyCompleted && featureFlags.value.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
            preferencesRepository.addXp(15)
        }
    }
    fun freezeHabit(habit: HabitEntity, epochDay: Long = _todayEpochDay.value) = viewModelScope.launch {
        if (habit.freezeBalance > 0) {
            repository.freezeHabitDay(habit, epochDay)
            notify(appContext.getString(R.string.toast_habit_frozen))
        }
    }
    fun saveCountdown(countdown: CountdownEntity) = viewModelScope.launch { repository.saveCountdown(countdown); com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext) }
    fun deleteCountdown(id: String) = viewModelScope.launch { repository.deleteCountdown(id); com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext) }

    // Worship
    fun updateWorship(transform: (WorshipLogEntity) -> WorshipLogEntity) {
        viewModelScope.launch {
            val current = todayWorship.value ?: WorshipLogEntity(epochDay = _todayEpochDay.value)
            repository.saveWorshipLog(transform(current))
        }
    }

    // Roadmaps & Learning
    fun saveRoadmap(roadmap: RoadmapEntity) = viewModelScope.launch { repository.saveRoadmap(roadmap) }
    fun deleteRoadmap(id: String) = viewModelScope.launch { repository.deleteRoadmap(id) }
    fun saveMilestone(milestone: MilestoneEntity) = viewModelScope.launch { repository.saveMilestone(milestone) }

    fun scheduleMilestoneToday(roadmap: RoadmapEntity, milestone: MilestoneEntity) = viewModelScope.launch {
        val entity = TaskEntity(
            title = milestone.title,
            scheduledEpochDay = _todayEpochDay.value,
            projectName = roadmap.title,
            roadmapMilestoneId = milestone.id,
            durationMinutes = 30,
            priority = 2
        )
        repository.saveTask(entity)
        com.wateera.app.widgets.WateeraWidgetUpdater.enqueueRefresh(appContext)
        notify(appContext.getString(R.string.toast_milestone_added_today, milestone.title))
    }

    fun observeBacklinks(title: String, noteId: String) = repository.observeBacklinks(title, noteId)
    fun deleteMilestone(id: String) = viewModelScope.launch { repository.deleteMilestone(id) }
    fun saveResource(resource: LearningResourceEntity) = viewModelScope.launch { repository.saveResource(resource) }
    fun deleteResource(id: String) = viewModelScope.launch { repository.deleteResource(id) }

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

    // Notes
    fun saveNote(note: NoteEntity, blocks: List<NoteBlock>) = viewModelScope.launch { repository.saveNote(note, blocks) }
    fun deleteNote(id: String) = viewModelScope.launch { repository.deleteNote(id) }
    fun restoreNote(id: String) = viewModelScope.launch { repository.restoreNote(id) }
    suspend fun getOrCreateDailyNote(epochDay: Long = _todayEpochDay.value): NoteEntity = repository.getOrCreateDailyNote(epochDay)

    fun exportNoteAndShare(context: Context, note: NoteEntity, asPdf: Boolean) {
        viewModelScope.launch {
            val blocks = repository.parseBlocks(note.blocksJson)
            val file = withContext(Dispatchers.IO) {
                if (asPdf) NoteExporter.exportPdfFile(context, note, blocks)
                else NoteExporter.exportMarkdownFile(context, note, blocks)
            }
            shareFile(context, file, if (asPdf) "application/pdf" else "text/markdown")
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الملف").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // Global Search (debounced to prevent race conditions)
    fun search(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(220)
            _searchResults.value = repository.searchGlobal(query)
        }
    }

    // Pomodoro + Offline Ambient Audio
    fun togglePomodoro() {
        val current = _pomodoro.value
        if (current.isRunning) {
            pomodoroJob?.cancel()
            _pomodoro.value = current.copy(isRunning = false)
            ambientAudioPlayer.stop()
        } else {
            pomodoroEndElapsedMs = SystemClock.elapsedRealtime() + current.remainingSeconds * 1000L
            _pomodoro.value = current.copy(isRunning = true)
            if (current.ambientTrack != AmbientTrack.NONE) {
                ambientAudioPlayer.play(current.ambientTrack)
            }
            pomodoroJob?.cancel()
            pomodoroJob = viewModelScope.launch {
                while (_pomodoro.value.isRunning) {
                    val remMs = (pomodoroEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    val remSec = ((remMs + 999L) / 1000L).toInt()
                    _pomodoro.value = _pomodoro.value.copy(remainingSeconds = remSec)
                    if (remSec <= 0) break
                    delay(250)
                }
                if (_pomodoro.value.remainingSeconds == 0) {
                    _pomodoro.value = _pomodoro.value.copy(isRunning = false)
                    ambientAudioPlayer.stop()
                    ambientAudioPlayer.playCompletionChime()
                    repository.recordPomodoro(
                        PomodoroSessionEntity(
                            taskId = _pomodoro.value.linkedTaskId,
                            taskTitle = _pomodoro.value.linkedTaskTitle,
                            durationSeconds = _pomodoro.value.totalSeconds,
                            ambientTrack = _pomodoro.value.ambientTrack.name
                        )
                    )
                    if (featureFlags.value.isEnabled(WateeraFeature.LIGHT_GAMIFICATION_XP)) {
                        preferencesRepository.addXp(30)
                    }
                    notify(appContext.getString(R.string.toast_pomodoro_done))
                }
            }
        }
    }

    fun resetPomodoro(minutes: Int = prefs.value.pomodoroWorkMinutes, isBreak: Boolean = false) {
        pomodoroJob?.cancel()
        ambientAudioPlayer.stop()
        val secs = minutes * 60
        _pomodoro.value = _pomodoro.value.copy(
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false,
            isBreak = isBreak
        )
    }

    fun addFiveMinutesPomodoro() {
        if (_pomodoro.value.isRunning) {
            pomodoroEndElapsedMs += 300_000L
        }
        _pomodoro.value = _pomodoro.value.copy(
            totalSeconds = _pomodoro.value.totalSeconds + 300,
            remainingSeconds = _pomodoro.value.remainingSeconds + 300
        )
    }

    fun setAmbientTrack(track: AmbientTrack) {
        _pomodoro.value = _pomodoro.value.copy(ambientTrack = track)
        if (_pomodoro.value.isRunning) {
            ambientAudioPlayer.play(track)
        }
    }

    fun startPomodoroForTask(task: TaskEntity) {
        val durationMin = task.durationMinutes.coerceIn(5, 120)
        val totalSec = durationMin * 60
        pomodoroJob?.cancel()
        _pomodoro.value = _pomodoro.value.copy(
            totalSeconds = totalSec,
            remainingSeconds = totalSec,
            isRunning = false,
            isBreak = false,
            linkedTaskId = task.id,
            linkedTaskTitle = task.title
        )
        togglePomodoro()
    }

    fun clearPomodoroTaskLink() {
        _pomodoro.value = _pomodoro.value.copy(linkedTaskId = null, linkedTaskTitle = "")
    }

    fun setAmbientVolume(volume: Float) {
        _pomodoro.value = _pomodoro.value.copy(ambientVolume = volume)
        ambientAudioPlayer.setVolume(volume)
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

    override fun onCleared() {
        super.onCleared()
        ambientAudioPlayer.stop()
    }
}
