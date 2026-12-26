package com.wateera.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.preferences.LockScope
import com.wateera.app.core.theme.WateeraTheme
import com.wateera.app.ui.WateeraViewModel
import com.wateera.app.ui.components.QuickAddTaskSheet
import com.wateera.app.ui.components.VoiceRambleSheet
import com.wateera.app.ui.habits.HabitsScreen
import com.wateera.app.ui.notebook.NotebookScreen
import com.wateera.app.ui.onboarding.OnboardingWizard
import com.wateera.app.ui.plans.PlansScreen
import com.wateera.app.ui.roadmaps.RoadmapsScreen
import com.wateera.app.ui.search.GlobalSearchAndTrashSheet
import com.wateera.app.ui.settings.SettingsScreen
import com.wateera.app.ui.today.TodayScreen
import com.wateera.app.ui.worship.WorshipScreen
import dagger.hilt.android.AndroidEntryPoint

private enum class WateeraTab(val label: String, val icon: ImageVector) {
    TODAY("النهاردة", Icons.Default.Today),
    PLANS("الخطط", Icons.Default.CalendarMonth),
    HABITS("العادات", Icons.Default.CheckCircle),
    WORSHIP("العبادة", Icons.Default.Mosque),
    NOTEBOOK("الدفتر", Icons.Default.EditNote),
    ROADMAPS("الأهداف", Icons.Default.Flag),
    SETTINGS("الإعدادات", Icons.Default.Settings)
}

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: WateeraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsState()
            val flags by viewModel.featureFlags.collectAsState()
            val tasks by viewModel.tasks.collectAsState()
            val trashedTasks by viewModel.trashedTasks.collectAsState()
            val habits by viewModel.habits.collectAsState()
            val habitLogs by viewModel.habitLogs.collectAsState()
            val roadmaps by viewModel.roadmaps.collectAsState()
            val milestones by viewModel.milestones.collectAsState()
            val resources by viewModel.resources.collectAsState()
            val notes by viewModel.notes.collectAsState()
            val trashedNotes by viewModel.trashedNotes.collectAsState()
            val todayWorship by viewModel.todayWorship.collectAsState()
            val countdowns by viewModel.countdowns.collectAsState()
            val pomodoro by viewModel.pomodoro.collectAsState()
            val searchResults by viewModel.searchResults.collectAsState()
            val appUnlocked by viewModel.appUnlocked.collectAsState()
            val updateState by viewModel.updateState.collectAsState()

            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(prefs.privacyBlurEnabled) {
                if (prefs.privacyBlurEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.toastMessage.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            val gentleMode = flags.isEnabled(WateeraFeature.GENTLE_LOW_PRESSURE_MODE)

            WateeraTheme(prefs = prefs, gentleMode = gentleMode) {
                // Biometric App Lock Gate
                if (prefs.lockScope == LockScope.ENTIRE_APP && flags.isEnabled(WateeraFeature.BIOMETRIC_LOCK) && !appUnlocked) {
                    Column(
                        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text("وَتيرة مقفول لحماية خصوصيتك", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = {
                            val executor = ContextCompat.getMainExecutor(this@MainActivity)
                            val prompt = BiometricPrompt(
                                this@MainActivity,
                                executor,
                                object : BiometricPrompt.AuthenticationCallback() {
                                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                        viewModel.setAppUnlocked(true)
                                    }
                                }
                            )
                            val info = BiometricPrompt.PromptInfo.Builder()
                                .setTitle("افتح وتيرة")
                                .setSubtitle("استخدم البصمة أو قفل الشاشة")
                                .setAllowedAuthenticators(
                                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                                )
                                .build()
                            runCatching { prompt.authenticate(info) }
                        }) {
                            Text("فتح بالبصمة")
                        }
                    }
                    return@WateeraTheme
                }

                if (!prefs.onboardingCompleted) {
                    OnboardingWizard(viewModel = viewModel, prefs = prefs)
                    return@WateeraTheme
                }

                val enabledTabs = remember(flags) {
                    buildList {
                        add(WateeraTab.TODAY)
                        if (flags.isEnabled(WateeraFeature.VISUAL_TIMELINE) ||
                            flags.isEnabled(WateeraFeature.WEEKLY_RECURRING_GRID) ||
                            flags.isEnabled(WateeraFeature.POMODORO_AND_AMBIENT)
                        ) add(WateeraTab.PLANS)
                        if (flags.isEnabled(WateeraFeature.HABIT_TRACKER_HEATMAP)) add(WateeraTab.HABITS)
                        if (flags.isEnabled(WateeraFeature.PRAYER_TIMES_QIBLA) ||
                            flags.isEnabled(WateeraFeature.ATHKAR_AND_KHATMAH)
                        ) add(WateeraTab.WORSHIP)
                        if (flags.isEnabled(WateeraFeature.RICH_BLOCK_NOTEBOOK)) add(WateeraTab.NOTEBOOK)
                    }
                }

                var activeTab by remember { mutableStateOf(WateeraTab.TODAY) }
                var showMoreSheet by remember { mutableStateOf(false) }
                var showQuickAdd by remember { mutableStateOf(false) }
                var showVoiceRamble by remember { mutableStateOf(false) }
                var showSearchSheet by remember { mutableStateOf(false) }
                val prayerTimes = remember(prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.hanafiAsr) {
                    viewModel.computeTodayPrayers(prefs)
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            androidx.compose.material3.Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                actionColor = MaterialTheme.colorScheme.primary,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                            )
                        }
                    },
                    floatingActionButton = {
                        if (activeTab in listOf(WateeraTab.TODAY, WateeraTab.PLANS)) {
                            FloatingActionButton(onClick = { showQuickAdd = true }) {
                                Icon(Icons.Default.Add, contentDescription = "إضافة مهمة")
                            }
                        }
                    },
                    bottomBar = {
                        NavigationBar {
                            enabledTabs.take(4).forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                            NavigationBarItem(
                                selected = activeTab in listOf(WateeraTab.ROADMAPS, WateeraTab.SETTINGS) || showMoreSheet,
                                onClick = { showMoreSheet = true },
                                icon = { Icon(Icons.Default.MoreHoriz, contentDescription = "المزيد") },
                                label = { Text("المزيد", maxLines = 1) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        AnimatedContent(targetState = activeTab, label = "tab_content") { tab ->
                            when (tab) {
                                WateeraTab.TODAY -> TodayScreen(
                                    prefs = prefs,
                                    flags = flags,
                                    tasks = tasks,
                                    todayEpochDay = viewModel.todayEpochDay,
                                    onToggleTask = { viewModel.toggleTaskComplete(it) },
                                    onSnoozeTask = { viewModel.snoozeTask(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) },
                                    onApplyTemplate = { viewModel.applyQuickTemplate(it) },
                                    onToggleGroupByPrayer = { viewModel.setGroupByPrayer(it) },
                                    onOpenSearch = { showSearchSheet = true },
                                    onRollToTomorrow = { viewModel.rollIncompleteToTomorrow() },
                                    onSaveReflection = { note -> viewModel.updateWorship { w -> w.copy(muhasabahNote = note) } },
                                    onReplan = { viewModel.replanRemaining() }
                                )
                                WateeraTab.PLANS -> PlansScreen(
                                    flags = flags,
                                    tasks = tasks,
                                    prayerTimes = prayerTimes,
                                    todayEpochDay = viewModel.todayEpochDay,
                                    pomodoro = pomodoro,
                                    onReplan = { viewModel.replanRemaining() },
                                    onToggleTask = { viewModel.toggleTaskComplete(it) },
                                    onTogglePomodoro = { viewModel.togglePomodoro() },
                                    onResetPomodoro = { m, b -> viewModel.resetPomodoro(m, b) },
                                    onAddFiveMinutes = { viewModel.addFiveMinutesPomodoro() },
                                    onAmbientTrack = { viewModel.setAmbientTrack(it) },
                                    onAmbientVolume = { viewModel.setAmbientVolume(it) }
                                )
                                WateeraTab.HABITS -> HabitsScreen(
                                    prefs = prefs,
                                    flags = flags,
                                    habits = habits,
                                    logs = habitLogs,
                                    countdowns = countdowns,
                                    todayEpochDay = viewModel.todayEpochDay,
                                    onToggleHabit = { h, d, inc -> viewModel.toggleHabit(h, d, inc) },
                                    onFreezeHabit = { h -> viewModel.freezeHabit(h) },
                                    onSaveHabit = { viewModel.saveHabit(it) },
                                    onDeleteHabit = { viewModel.deleteHabit(it) },
                                    onSaveCountdown = { viewModel.saveCountdown(it) },
                                    onDeleteCountdown = { viewModel.deleteCountdown(it) }
                                )
                                WateeraTab.WORSHIP -> WorshipScreen(
                                    prefs = prefs,
                                    flags = flags,
                                    prayerTimes = prayerTimes,
                                    worshipLog = todayWorship,
                                    onUpdateWorship = { viewModel.updateWorship(it) },
                                    onSetExcusedPause = { viewModel.setExcusedPause(it) },
                                    onSetKhatmahDays = { viewModel.setKhatmahTargetDays(it) },
                                    onSetQadaTotal = { viewModel.setQadaFastingTotal(it) },
                                    onSetRamadanMode = { viewModel.setRamadanMode(it) }
                                )
                                WateeraTab.NOTEBOOK -> NotebookScreen(
                                    flags = flags,
                                    notes = notes,
                                    parseBlocks = { viewModel.repository.parseBlocks(it) },
                                    onSaveNote = { n, b -> viewModel.saveNote(n, b) },
                                    onDeleteNote = { viewModel.deleteNote(it) },
                                    onGetOrCreateDailyNote = { viewModel.getOrCreateDailyNote() },
                                    onExportNote = { ctx, n, pdf -> viewModel.exportNoteAndShare(ctx, n, pdf) }
                                )
                                WateeraTab.ROADMAPS -> RoadmapsScreen(
                                    roadmaps = roadmaps,
                                    milestones = milestones,
                                    resources = resources,
                                    onSaveRoadmap = { viewModel.saveRoadmap(it) },
                                    onDeleteRoadmap = { viewModel.deleteRoadmap(it) },
                                    onSaveMilestone = { viewModel.saveMilestone(it) },
                                    onSaveResource = { viewModel.saveResource(it) },
                                    onDeleteResource = { viewModel.deleteResource(it) }
                                )
                                WateeraTab.SETTINGS -> SettingsScreen(
                                    viewModel = viewModel,
                                    prefs = prefs,
                                    flags = flags
                                )
                            }
                        }
                    }
                }

                if (showMoreSheet) {
                    ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
                        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("أقسام وتيرة", style = MaterialTheme.typography.titleLarge)
                            if (enabledTabs.size > 4) {
                                enabledTabs.drop(4).forEach { tab ->
                                    TextButton(onClick = { activeTab = tab; showMoreSheet = false }) {
                                        Icon(tab.icon, contentDescription = null)
                                        Text("  ${tab.label}")
                                    }
                                }
                            }
                            if (flags.isEnabled(WateeraFeature.GOAL_ROADMAPS_KANBAN) || flags.isEnabled(WateeraFeature.LEARNING_RESOURCES_HUB)) {
                                TextButton(onClick = { activeTab = WateeraTab.ROADMAPS; showMoreSheet = false }) {
                                    Icon(WateeraTab.ROADMAPS.icon, contentDescription = null)
                                    Text("  الأهداف ومصادر التعلم")
                                }
                            }
                            TextButton(onClick = { activeTab = WateeraTab.SETTINGS; showMoreSheet = false }) {
                                Icon(WateeraTab.SETTINGS.icon, contentDescription = null)
                                Text("  مركز الميزات والإعدادات")
                            }
                        }
                    }
                }

                if (showQuickAdd) {
                    QuickAddTaskSheet(
                        onDismiss = { showQuickAdd = false },
                        onAddNlp = { viewModel.addTaskFromNlp(it) },
                        onOpenVoiceRamble = {
                            showQuickAdd = false
                            showVoiceRamble = true
                        }
                    )
                }

                if (showVoiceRamble) {
                    VoiceRambleSheet(
                        onDismiss = { showVoiceRamble = false },
                        onConfirmBatch = { viewModel.addTasksBatch(it) }
                    )
                }

                if (showSearchSheet) {
                    GlobalSearchAndTrashSheet(
                        results = searchResults,
                        trashedTasks = trashedTasks,
                        trashedNotes = trashedNotes,
                        onSearch = { viewModel.search(it) },
                        onRestoreTask = { viewModel.restoreTask(it) },
                        onRestoreNote = { viewModel.restoreNote(it) },
                        onDismiss = { showSearchSheet = false }
                    )
                }

                val availableUpdate = updateState as? com.wateera.app.core.updater.UpdateCheckResult.UpdateAvailable
                val downloadProgress by viewModel.updateDownloadProgress.collectAsState()
                if (availableUpdate != null) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { viewModel.dismissUpdateDialog() },
                        title = { Text("تحديث جديد متاح (v${availableUpdate.latestVersion})") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    availableUpdate.releaseNotes.ifBlank {
                                        "يتوفر إصدار أحدث من وتيرة (الحالي: v${availableUpdate.currentVersion}). تحب تحمّله دلوقتي؟"
                                    }
                                )
                                downloadProgress?.let { p ->
                                    androidx.compose.material3.LinearProgressIndicator(progress = { p })
                                    Text("جاري التحميل: ${(p * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = downloadProgress == null,
                                onClick = {
                                    viewModel.downloadAndInstallUpdate(this@MainActivity, availableUpdate.downloadUrl)
                                }
                            ) { Text("تحديث مباشر") }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(availableUpdate.releasePageUrl)))
                                }
                                viewModel.dismissUpdateDialog()
                            }) { Text("تحميل من المتصفح") }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.clipSharedText(shared)
            }
        }
    }
}
