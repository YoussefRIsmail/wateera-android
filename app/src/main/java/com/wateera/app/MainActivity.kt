package com.wateera.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.animation.doOnEnd
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.preferences.LockScope
import com.wateera.app.core.theme.WateeraTheme
import com.wateera.app.core.updater.UpdateCheckResult
import com.wateera.app.ui.WateeraViewModel
import com.wateera.app.ui.components.QuickAddTaskSheet
import com.wateera.app.ui.components.VoiceRambleSheet
import com.wateera.app.ui.components.WateeraCard
import com.wateera.app.ui.habits.HabitsScreen
import com.wateera.app.ui.notebook.NotebookScreen
import com.wateera.app.ui.onboarding.OnboardingWizard
import com.wateera.app.ui.plans.PlansScreen
import com.wateera.app.ui.roadmaps.RoadmapsScreen
import com.wateera.app.ui.search.GlobalSearchAndTrashSheet
import com.wateera.app.ui.settings.SettingsScreen
import com.wateera.app.ui.today.TodayScreen
import com.wateera.app.ui.worship.WorshipScreen
import com.wateera.app.feature.growth.GrowthViewModel
import com.wateera.app.feature.rhythm.RhythmViewModel
import com.wateera.app.feature.today.TodayViewModel
import com.wateera.app.navigation.WateeraHubTab
import com.wateera.app.navigation.WateeraRouter
import dagger.hilt.android.AndroidEntryPoint

private enum class WateeraTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    TODAY(R.string.nav_today, Icons.Default.Today),
    RHYTHM(R.string.nav_rhythm, Icons.Default.Mosque),
    GROWTH(R.string.nav_growth, Icons.Default.CalendarMonth),
    STUDIO(R.string.nav_studio, Icons.Default.Settings)
}

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: WateeraViewModel by viewModels()
    private val todayViewModel: TodayViewModel by viewModels()
    private val rhythmViewModel: RhythmViewModel by viewModels()
    private val growthViewModel: GrowthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Smooth calm exit choreography matching Wateera's gentle wave identity
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            val splashView = splashScreenViewProvider.view
            val iconView = splashScreenViewProvider.iconView
            if (com.wateera.app.ui.theme.WateeraTransitions.isReducedMotion()) {
                splashScreenViewProvider.remove()
                return@setOnExitAnimationListener
            }

            val remainingAvd = runCatching {
                val elapsed = System.currentTimeMillis() - splashScreenViewProvider.iconAnimationStartMillis
                (splashScreenViewProvider.iconAnimationDurationMillis - elapsed).coerceIn(0L, 480L)
            }.getOrDefault(0L)

            val decelerate = PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f)
            val fadeOut = ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f).apply {
                duration = 420L
                startDelay = remainingAvd
                interpolator = decelerate
            }
            val iconScaleX = ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.10f).apply {
                duration = 460L
                startDelay = remainingAvd
                interpolator = decelerate
            }
            val iconScaleY = ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.10f).apply {
                duration = 460L
                startDelay = remainingAvd
                interpolator = decelerate
            }
            val iconFade = ObjectAnimator.ofFloat(iconView, View.ALPHA, 1f, 0f).apply {
                duration = 320L
                startDelay = remainingAvd
                interpolator = decelerate
            }

            AnimatorSet().apply {
                playTogether(fadeOut, iconScaleX, iconScaleY, iconFade)
                doOnEnd { splashScreenViewProvider.remove() }
                start()
            }
        }

        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            val flags by viewModel.featureFlags.collectAsStateWithLifecycle()
            val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val todayEpochDay by viewModel.todayEpochDay.collectAsStateWithLifecycle()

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

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshTodayIfChanged()
                        com.wateera.app.core.push.AnnouncementCheckWorker.enqueueImmediate(
                            context = this@MainActivity,
                            force = false
                        )
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(18.dp))
                        val lockPromptTitle = stringResource(R.string.lock_prompt_title)
                        val lockPromptSubtitle = stringResource(R.string.lock_prompt_subtitle)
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
                                .setTitle(lockPromptTitle)
                                .setSubtitle(lockPromptSubtitle)
                                .setAllowedAuthenticators(
                                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                                )
                                .build()
                            runCatching { prompt.authenticate(info) }
                        }) {
                            Text(stringResource(R.string.lock_unlock_btn))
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
                        add(WateeraTab.RHYTHM)
                        val hasGrowth = flags.isEnabled(WateeraFeature.VISUAL_TIMELINE) ||
                            flags.isEnabled(WateeraFeature.WEEKLY_RECURRING_GRID) ||
                            flags.isEnabled(WateeraFeature.EISENHOWER_MATRIX) ||
                            flags.isEnabled(WateeraFeature.POMODORO_AND_AMBIENT) ||
                            flags.isEnabled(WateeraFeature.RICH_BLOCK_NOTEBOOK) ||
                            flags.isEnabled(WateeraFeature.GOAL_ROADMAPS_KANBAN) ||
                            flags.isEnabled(WateeraFeature.LEARNING_RESOURCES_HUB)
                        if (hasGrowth) add(WateeraTab.GROWTH)
                        add(WateeraTab.STUDIO) // Studio is always accessible
                    }
                }

                var activeTab by remember { mutableStateOf(WateeraTab.TODAY) }
                val tabBackStack = remember { androidx.compose.runtime.mutableStateListOf<WateeraTab>() }
                if (activeTab !in enabledTabs) {
                    activeTab = WateeraTab.TODAY
                    tabBackStack.clear()
                }
                var showQuickAdd by remember { mutableStateOf(false) }
                var showVoiceRamble by remember { mutableStateOf(false) }
                var showSearchSheet by remember { mutableStateOf(false) }
                var isEditingNote by remember { mutableStateOf(false) }
                var pendingRhythmSubTab by remember { mutableStateOf<String?>(null) }
                var pendingGrowthSubTab by remember { mutableStateOf<String?>(null) }
                var navNonce by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                var lastBackPressMs by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
                val exitConfirmText = stringResource(R.string.back_press_again_to_exit)

                fun navigateToTab(target: WateeraTab) {
                    if (target == activeTab) return
                    if (target == WateeraTab.TODAY) {
                        tabBackStack.clear()
                    } else {
                        tabBackStack.remove(activeTab)
                        tabBackStack.add(activeTab)
                    }
                    activeTab = target
                }

                // Step-by-step back navigation: sheets -> tab history -> TODAY -> double-back exit
                androidx.activity.compose.BackHandler(enabled = true) {
                    when {
                        showVoiceRamble -> showVoiceRamble = false
                        showQuickAdd -> showQuickAdd = false
                        showSearchSheet -> showSearchSheet = false
                        tabBackStack.isNotEmpty() -> {
                            val prev = tabBackStack.removeAt(tabBackStack.lastIndex)
                            activeTab = if (prev in enabledTabs) prev else WateeraTab.TODAY
                        }
                        activeTab != WateeraTab.TODAY -> {
                            activeTab = WateeraTab.TODAY
                        }
                        else -> {
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - lastBackPressMs <= 2000L) {
                                finish()
                            } else {
                                lastBackPressMs = now
                                android.widget.Toast.makeText(
                                    this@MainActivity,
                                    exitConfirmText,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }

                val prayerTimes = remember(todayEpochDay, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.hanafiAsr) {
                    viewModel.computeTodayPrayers(prefs, java.time.LocalDate.ofEpochDay(todayEpochDay))
                }

                val floatingItems = enabledTabs.map { tab ->
                    com.wateera.app.ui.components.WateeraFloatingNavItem(
                        id = tab.name,
                        label = stringResource(tab.labelRes),
                        icon = tab.icon
                    )
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { com.wateera.app.ui.theme.WateeraTransitions.mainTabTransform() },
                            label = "tab_content"
                        ) { tab ->
                            when (tab) {
                                WateeraTab.TODAY -> {
                                    val tasks by todayViewModel.tasks.collectAsStateWithLifecycle()
                                    TodayScreen(
                                        prefs = prefs,
                                        flags = flags,
                                        tasks = tasks,
                                        todayEpochDay = todayEpochDay,
                                        onToggleTask = { todayViewModel.toggleTaskComplete(it) },
                                        onSnoozeTask = { todayViewModel.snoozeTask(it) },
                                        onDeleteTask = { todayViewModel.deleteTask(it) },
                                        onApplyTemplate = { todayViewModel.applyQuickTemplate(it) },
                                        onToggleGroupByPrayer = { todayViewModel.setGroupByPrayer(it) },
                                        onOpenSearch = { showSearchSheet = true },
                                        onRollToTomorrow = { todayViewModel.rollIncompleteToTomorrow() },
                                        onSaveReflection = { note -> todayViewModel.saveEveningReflection(note) },
                                        onReplan = { todayViewModel.replanRemaining() },
                                        prayerTimes = prayerTimes,
                                        onStartFocus = { task ->
                                            growthViewModel.startPomodoroForTask(task)
                                            pendingGrowthSubTab = "pomodoro"
                                            navNonce++
                                            navigateToTab(WateeraTab.GROWTH)
                                        }
                                    )
                                }
                                WateeraTab.RHYTHM -> {
                                    val todayWorship by rhythmViewModel.todayWorship.collectAsStateWithLifecycle()
                                    val habits by rhythmViewModel.habits.collectAsStateWithLifecycle()
                                    val habitLogs by rhythmViewModel.habitLogs.collectAsStateWithLifecycle()
                                    val countdowns by rhythmViewModel.countdowns.collectAsStateWithLifecycle()
                                    com.wateera.app.ui.hubs.RhythmScreen(
                                        prefs = prefs,
                                        flags = flags,
                                        prayerTimes = prayerTimes,
                                        worshipLog = todayWorship,
                                        habits = habits,
                                        logs = habitLogs,
                                        countdowns = countdowns,
                                        todayEpochDay = todayEpochDay,
                                        onToggleHabit = { h, d, inc -> rhythmViewModel.toggleHabit(h, d, inc) },
                                        onFreezeHabit = { h -> rhythmViewModel.freezeHabit(h) },
                                        onSaveHabit = { rhythmViewModel.saveHabit(it) },
                                        onDeleteHabit = { rhythmViewModel.deleteHabit(it) },
                                        onSaveCountdown = { rhythmViewModel.saveCountdown(it) },
                                        onDeleteCountdown = { rhythmViewModel.deleteCountdown(it) },
                                        onUpdateWorship = { rhythmViewModel.updateWorship(it) },
                                        onSetExcusedPause = { rhythmViewModel.setExcusedPause(it) },
                                        onSetKhatmahDays = { rhythmViewModel.setKhatmahTargetDays(it) },
                                        onSetQadaTotal = { rhythmViewModel.setQadaFastingTotal(it) },
                                        onSetRamadanMode = { rhythmViewModel.setRamadanMode(it) },
                                        initialSubTab = pendingRhythmSubTab,
                                        navNonce = navNonce
                                    )
                                }
                                WateeraTab.GROWTH -> {
                                    val tasks by todayViewModel.tasks.collectAsStateWithLifecycle()
                                    val pomodoro by growthViewModel.pomodoro.collectAsStateWithLifecycle()
                                    val notes by growthViewModel.notes.collectAsStateWithLifecycle()
                                    val roadmaps by growthViewModel.roadmaps.collectAsStateWithLifecycle()
                                    val milestones by growthViewModel.milestones.collectAsStateWithLifecycle()
                                    val resources by growthViewModel.resources.collectAsStateWithLifecycle()
                                    com.wateera.app.ui.hubs.GrowthScreen(
                                        flags = flags,
                                        tasks = tasks,
                                        prayerTimes = prayerTimes,
                                        todayEpochDay = todayEpochDay,
                                        pomodoro = pomodoro,
                                        notes = notes,
                                        roadmaps = roadmaps,
                                        milestones = milestones,
                                        resources = resources,
                                        parseBlocks = { growthViewModel.parseBlocks(it) },
                                        onReplan = { todayViewModel.replanRemaining() },
                                        onToggleTask = { todayViewModel.toggleTaskComplete(it) },
                                        onTogglePomodoro = { growthViewModel.togglePomodoro() },
                                        onResetPomodoro = { m, b -> growthViewModel.resetPomodoro(m, b) },
                                        onAddFiveMinutes = { growthViewModel.addFiveMinutesPomodoro() },
                                        onAmbientTrack = { growthViewModel.setAmbientTrack(it) },
                                        onAmbientVolume = { growthViewModel.setAmbientVolume(it) },
                                        onSaveNote = { n, b -> growthViewModel.saveNote(n, b) },
                                        onDeleteNote = { growthViewModel.deleteNote(it) },
                                        onGetOrCreateDailyNote = { growthViewModel.getOrCreateDailyNote() },
                                        onExportNote = { ctx, n, pdf -> growthViewModel.exportNoteAndShare(ctx, n, pdf) },
                                        onSaveRoadmap = { growthViewModel.saveRoadmap(it) },
                                        onDeleteRoadmap = { growthViewModel.deleteRoadmap(it) },
                                        onSaveMilestone = { growthViewModel.saveMilestone(it) },
                                        onSaveResource = { growthViewModel.saveResource(it) },
                                        onDeleteResource = { growthViewModel.deleteResource(it) },
                                        onClearLinkedTask = { growthViewModel.clearPomodoroTaskLink() },
                                        onScheduleMilestoneToday = { rm, m -> growthViewModel.scheduleMilestoneToday(rm, m) },
                                        onNoteEditingChanged = { isEditingNote = it },
                                        initialSubTab = pendingGrowthSubTab,
                                        navNonce = navNonce
                                    )
                                }
                                WateeraTab.STUDIO -> SettingsScreen(
                                    viewModel = viewModel,
                                    prefs = prefs,
                                    flags = flags
                                )
                            }
                        }

                        // Snackbar positioned cleanly above the floating navigation pill
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 86.dp)
                        ) { data ->
                            androidx.compose.material3.Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                actionColor = MaterialTheme.colorScheme.primary,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                            )
                        }

                        // Quick-Add FAB floating neatly above the pill on Today & Growth (hidden inside Note editor)
                        if (activeTab == WateeraTab.TODAY || (activeTab == WateeraTab.GROWTH && !isEditingNote)) {
                            FloatingActionButton(
                                onClick = { showQuickAdd = true },
                                shape = androidx.compose.foundation.shape.CircleShape,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 16.dp, bottom = 84.dp)
                                    .size(56.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.shortcut_add_task))
                            }
                        }

                        // 4-tab Expressive Floating Navigation Pill
                        com.wateera.app.ui.components.WateeraFloatingNavBar(
                            items = floatingItems,
                            selectedId = activeTab.name,
                            onSelect = { id ->
                                val target = WateeraTab.entries.firstOrNull { it.name == id } ?: WateeraTab.TODAY
                                navigateToTab(target)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                if (showQuickAdd) {
                    QuickAddTaskSheet(
                        onDismiss = { showQuickAdd = false },
                        onAddNlp = { todayViewModel.addTaskFromNlp(it) },
                        onOpenVoiceRamble = {
                            showQuickAdd = false
                            showVoiceRamble = true
                        }
                    )
                }

                if (showVoiceRamble) {
                    VoiceRambleSheet(
                        onDismiss = { showVoiceRamble = false },
                        onConfirmBatch = { todayViewModel.addTasksBatch(it) }
                    )
                }

                if (showSearchSheet) {
                    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
                    val trashedTasks by viewModel.trashedTasks.collectAsStateWithLifecycle()
                    val trashedNotes by viewModel.trashedNotes.collectAsStateWithLifecycle()
                    GlobalSearchAndTrashSheet(
                        results = searchResults,
                        trashedTasks = trashedTasks,
                        trashedNotes = trashedNotes,
                        onSearch = { viewModel.search(it) },
                        onRestoreTask = { viewModel.restoreTask(it) },
                        onRestoreNote = { viewModel.restoreNote(it) },
                        onSelectResult = { item ->
                            showSearchSheet = false
                            val route = WateeraRouter.routeForSearchResult(item)
                            when (route.tab) {
                                WateeraHubTab.TODAY -> navigateToTab(WateeraTab.TODAY)
                                WateeraHubTab.RHYTHM -> {
                                    pendingRhythmSubTab = route.subTab
                                    navNonce++
                                    navigateToTab(WateeraTab.RHYTHM)
                                }
                                WateeraHubTab.GROWTH -> {
                                    pendingGrowthSubTab = route.subTab
                                    navNonce++
                                    navigateToTab(WateeraTab.GROWTH)
                                }
                                WateeraHubTab.STUDIO -> navigateToTab(WateeraTab.STUDIO)
                            }
                        },
                        onDismiss = { showSearchSheet = false }
                    )
                }

                val availableUpdate = updateState as? UpdateCheckResult.UpdateAvailable
                val downloadProgress by viewModel.updateDownloadProgress.collectAsStateWithLifecycle()
                if (availableUpdate != null) {
                    AlertDialog(
                        onDismissRequest = { viewModel.dismissUpdateDialog() },
                        title = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.main_update_dialog_title), fontWeight = FontWeight.Bold)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "v${availableUpdate.currentVersion} ← v${availableUpdate.latestVersion}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    stringResource(R.string.main_update_whats_new),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                WateeraCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState())
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        availableUpdate.sections.forEach { section ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = section.heading,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                section.items.forEach { bullet ->
                                                    Text(
                                                        text = "• $bullet",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                downloadProgress?.let { p ->
                                    LinearProgressIndicator(
                                        progress = { p },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        stringResource(R.string.studio_downloading_pct, (p * 100).toInt()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = downloadProgress == null,
                                onClick = {
                                    viewModel.downloadAndInstallUpdate(this@MainActivity, availableUpdate.downloadUrl)
                                }
                            ) { Text(stringResource(R.string.main_update_direct_btn)) }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(availableUpdate.releasePageUrl)))
                                }
                                viewModel.dismissUpdateDialog()
                            }) { Text(stringResource(R.string.main_update_browser_btn)) }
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
