package com.wateera.app.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.identity.Identity
import com.wateera.app.BuildConfig
import com.wateera.app.R
import com.wateera.app.core.alarms.OemBatteryHelper
import com.wateera.app.core.auth.NativeAuthStepResult
import com.wateera.app.core.auth.SignedInAccount
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.FeatureGroup
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import com.wateera.app.core.prayer.CityCatalog
import com.wateera.app.core.preferences.AppLocaleMode
import com.wateera.app.core.preferences.LockScope
import com.wateera.app.core.preferences.SettingsLayoutStyle
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.preferences.WateeraFont
import com.wateera.app.core.sync.WATEERA_MASTER_EMAIL
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import com.wateera.app.core.theme.ThemePresets
import com.wateera.app.core.updater.GitHubUpdateChecker
import com.wateera.app.core.updater.UpdateCheckResult
import com.wateera.app.ui.WateeraViewModel
import com.wateera.app.ui.components.WateeraCard
import com.wateera.app.ui.components.WateeraTopTabBar
import kotlinx.coroutines.launch
import net.openid.appauth.AuthorizationService

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: WateeraViewModel,
    prefs: UserPreferences,
    flags: FeatureFlags
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantics = LocalWateeraSemanticColors.current
    var section by remember { mutableIntStateOf(0) }
    var passphrase by remember { mutableStateOf("") }
    var pendingNativeAccount by remember { mutableStateOf<SignedInAccount?>(null) }

    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.updateDownloadProgress.collectAsStateWithLifecycle()
    val deviceRegistry by viewModel.deviceRegistry.collectAsStateWithLifecycle()
    val signedInAccount by viewModel.signedInAccount.collectAsStateWithLifecycle()
    val syncBusy by viewModel.syncBusy.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val checkingAnnouncements by viewModel.checkingAnnouncements.collectAsStateWithLifecycle()
    val isMaster = signedInAccount?.email?.trim()?.equals(WATEERA_MASTER_EMAIL, ignoreCase = true) == true
    val (exactOk, batteryOk) = remember { viewModel.getAlarmHealth() }
    val (oemTitle, oemAdvice) = remember { OemBatteryHelper.guidanceForCurrentDevice() }

    val authService = remember(context) { AuthorizationService(context) }
    DisposableEffect(authService) {
        onDispose { authService.dispose() }
    }

    val browserAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            viewModel.handleBrowserAuthResult(data, authService)
        } else {
            viewModel.notify("تم إلغاء تسجيل الدخول من المتصفح")
        }
    }

    val driveResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val data = result.data ?: return@rememberLauncherForActivityResult
        runCatching {
            val authResult = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken.orEmpty()
            val acc = pendingNativeAccount ?: SignedInAccount(authMethod = "NATIVE_GMS")
            if (token.isNotBlank()) {
                viewModel.onNativeSignInReady(acc, token)
            } else {
                viewModel.notify("لم يتم منح صلاحية Google Drive")
            }
        }.onFailure {
            viewModel.notify(it.localizedMessage ?: "تعذر استكمال صلاحية Google Drive")
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
            viewModel.importEncryptedBackup(bytes, passphrase)
        }
    }

    fun launchBrowserOAuth() {
        viewModel.authManager.createBrowserAuthIntent(authService)
            .onSuccess { intent ->
                runCatching { browserAuthLauncher.launch(intent) }
                    .onFailure { viewModel.notify("تعذر فتح المتصفح لتسجيل الدخول") }
            }
            .onFailure { err ->
                viewModel.notify(err.message ?: "أضف WATEERA_GOOGLE_ANDROID_CLIENT_ID في GitHub Secrets لتفعيل تسجيل الدخول عبر المتصفح.")
            }
    }

    val layoutStyle = prefs.settingsLayoutStyle
    var searchQuery by remember { mutableStateOf("") }
    var showingDetail by remember { mutableStateOf(false) }
    var expandedAccordion by remember { mutableIntStateOf(-1) }

    val activePresetName = remember(prefs.themePresetId) {
        com.wateera.app.core.theme.ThemePresets.byId(prefs.themePresetId).nameAr
    }
    val activeEnabledCount = remember(flags) {
        com.wateera.app.core.feature.WateeraFeature.entries.count { flags.isEnabled(it) }
    }
    val categoryMetas = listOf(
        SettingsCategoryMeta(
            sectionIndex = 0,
            title = stringResource(R.string.studio_tab_features),
            subtitle = stringResource(R.string.settings_cat_features_desc),
            icon = Icons.Rounded.Tune,
            badgeBg = MaterialTheme.colorScheme.primaryContainer,
            badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
            valuePill = "$activeEnabledCount",
            searchKeywords = "features studio ميزات قوالب presets toggles"
        ),
        SettingsCategoryMeta(
            sectionIndex = 1,
            title = stringResource(R.string.studio_tab_appearance),
            subtitle = stringResource(R.string.settings_cat_appearance_desc),
            icon = Icons.Rounded.Palette,
            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
            badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
            valuePill = activePresetName,
            searchKeywords = "theme dark light appearance font مظهر ألوان خطوط حجم"
        ),
        SettingsCategoryMeta(
            sectionIndex = 2,
            title = stringResource(R.string.studio_tab_prayer),
            subtitle = stringResource(R.string.settings_cat_prayer_desc),
            icon = Icons.Rounded.Language,
            badgeBg = MaterialTheme.colorScheme.tertiaryContainer,
            badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
            valuePill = prefs.cityName,
            searchKeywords = "language locale arabic english prayer city صلاة لغة مدينة"
        ),
        SettingsCategoryMeta(
            sectionIndex = 3,
            title = stringResource(R.string.studio_tab_security),
            subtitle = stringResource(R.string.settings_cat_security_desc),
            icon = Icons.Rounded.Shield,
            badgeBg = MaterialTheme.colorScheme.primaryContainer,
            badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
            valuePill = "v${BuildConfig.VERSION_NAME}",
            searchKeywords = "security lock biometric drive backup update announcements ownership أمان بصمة نسخة تحديثات رسائل ملكية"
        )
    )
    val filteredMetas = remember(searchQuery, categoryMetas) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) categoryMetas
        else categoryMetas.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.searchKeywords.lowercase().contains(q)
        }
    }

    val isSettingsRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val activeNavKey = when {
        layoutStyle == SettingsLayoutStyle.ACCORDION -> 10 + expandedAccordion
        showingDetail -> 100 + section
        else -> layoutStyle.ordinal
    }

    // Intercept system back cleanly: sub-page -> overview, accordion -> collapse, search -> clear
    androidx.activity.compose.BackHandler(
        enabled = showingDetail || expandedAccordion != -1 || searchQuery.isNotEmpty()
    ) {
        when {
            showingDetail -> showingDetail = false
            expandedAccordion != -1 -> expandedAccordion = -1
            searchQuery.isNotEmpty() -> searchQuery = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = activeNavKey,
            transitionSpec = {
                com.wateera.app.ui.theme.WateeraTransitions.subTabTransform(
                    forward = targetState > initialState,
                    isRtl = isSettingsRtl
                )
            },
            label = "settingsLayoutNav"
        ) { navKey ->
            val showSubPage = navKey >= 100
            val activeSection = if (layoutStyle == SettingsLayoutStyle.ACCORDION) {
                expandedAccordion
            } else {
                section
            }

            if (layoutStyle != SettingsLayoutStyle.ACCORDION && !showSubPage) {
                // OVERVIEW: HUB or BENTO
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SettingsSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it }
                        )
                    }
                    item {
                        SettingsLayoutStylePicker(
                            selected = layoutStyle,
                            onSelect = { style ->
                                showingDetail = false
                                expandedAccordion = -1
                                viewModel.setSettingsLayoutStyle(style)
                            }
                        )
                    }
                    if (layoutStyle == SettingsLayoutStyle.BENTO && searchQuery.isBlank()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SettingsBentoTile(
                                        meta = categoryMetas[0],
                                        onClick = { section = 0; showingDetail = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SettingsBentoTile(
                                        meta = categoryMetas[1],
                                        onClick = { section = 1; showingDetail = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SettingsBentoTile(
                                        meta = categoryMetas[2],
                                        onClick = { section = 2; showingDetail = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SettingsBentoTile(
                                        meta = categoryMetas[3],
                                        onClick = { section = 3; showingDetail = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                filteredMetas.forEachIndexed { idx, meta ->
                                    SettingsSegmentedRow(
                                        meta = meta,
                                        shape = segmentedCardShape(idx, filteredMetas.size),
                                        onClick = {
                                            section = meta.sectionIndex
                                            showingDetail = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // DETAIL PAGE (HUB/BENTO) OR EXPANDABLE ACCORDION VIEW
                Column(modifier = Modifier.fillMaxSize()) {
                    if (layoutStyle != SettingsLayoutStyle.ACCORDION) {
                        val activeMeta = categoryMetas.getOrElse(section) { categoryMetas[0] }
                        SettingsSubPageHeader(
                            title = activeMeta.title,
                            icon = activeMeta.icon,
                            badgeBg = activeMeta.badgeBg,
                            badgeTint = activeMeta.badgeTint,
                            onBack = { showingDetail = false }
                        )
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 124.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (layoutStyle == SettingsLayoutStyle.ACCORDION) {
                            item(key = "accordion_search_layout") {
                                SettingsSearchAndLayoutRow(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    selected = layoutStyle,
                                    onSelect = { style ->
                                        showingDetail = false
                                        expandedAccordion = -1
                                        viewModel.setSettingsLayoutStyle(style)
                                    }
                                )
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    filteredMetas.forEachIndexed { idx, meta ->
                                        SettingsSegmentedRow(
                                            meta = meta,
                                            shape = segmentedCardShape(idx, filteredMetas.size),
                                            isExpanded = expandedAccordion == meta.sectionIndex,
                                            onClick = {
                                                expandedAccordion = if (expandedAccordion == meta.sectionIndex) -1 else meta.sectionIndex
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        when (activeSection) {
                0 -> { // Feature Studio
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(R.string.studio_features_header), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_features_sub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(FeaturePreset.CALM_MINIMALIST, FeaturePreset.FULL_POWER, FeaturePreset.STUDENT_LEARNER).forEach { preset ->
                                        val isSelected = flags.activePreset == preset
                                        val presetLabelRes = when (preset) {
                                            FeaturePreset.CALM_MINIMALIST -> R.string.onb_preset_calm_title
                                            FeaturePreset.FULL_POWER -> R.string.onb_preset_full_title
                                            FeaturePreset.STUDENT_LEARNER -> R.string.onb_preset_student_title
                                            FeaturePreset.CUSTOM -> R.string.settings_tab_features
                                        }
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.applyPreset(preset) },
                                            leadingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            label = {
                                                Text(
                                                    stringResource(presetLabelRes),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = isSelected,
                                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                                borderWidth = 1.dp,
                                                selectedBorderWidth = 1.5.dp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FeatureGroup.entries.forEach { group ->
                        val itemsInGroup = WateeraFeature.entries.filter { it.group == group }
                        item(key = group.name) {
                            val groupTitle = if (isSettingsRtl) group.titleAr else group.titleEn
                            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(groupTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    itemsInGroup.forEach { feature ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    if (isSettingsRtl) feature.labelArEg else feature.labelEn,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                if (isSettingsRtl) {
                                                    Text(feature.descArEg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            com.wateera.app.ui.components.WateeraSwitch(
                                                checked = flags.isEnabled(feature),
                                                enabled = feature.canDisable,
                                                onCheckedChange = { viewModel.toggleFeature(feature, it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.template_pack_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.template_pack_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.wateera.app.core.templates.SmartTemplatePack.entries.forEach { pack ->
                                        val label = when (prefs.localeMode) {
                                            com.wateera.app.core.preferences.AppLocaleMode.ENGLISH -> pack.labelEn
                                            com.wateera.app.core.preferences.AppLocaleMode.MSA -> pack.labelAr
                                            com.wateera.app.core.preferences.AppLocaleMode.EGYPTIAN -> pack.labelArEg
                                        }
                                        FilterChip(
                                            selected = false,
                                            onClick = { viewModel.applyTemplatePack(pack) },
                                            label = { Text(label, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { viewModel.reopenOnboarding() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.studio_rerun_onboarding))
                        }
                    }
                }

                1 -> { // V3 Theme & Bilingual Typography Studio
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(R.string.studio_appearance_header), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_appearance_sub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val modeLabelRes = when (mode) {
                                            ThemeMode.SYSTEM -> R.string.theme_mode_system
                                            ThemeMode.LIGHT -> R.string.theme_mode_light
                                            ThemeMode.SOFT_DARK -> R.string.theme_mode_soft_dark
                                            ThemeMode.SOFT_OBSIDIAN -> R.string.theme_mode_soft_obsidian
                                        }
                                        FilterChip(
                                            selected = prefs.themeMode == mode,
                                            onClick = { viewModel.setThemeMode(mode) },
                                            label = { Text(stringResource(modeLabelRes), maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.studio_dynamic_color), style = MaterialTheme.typography.bodySmall)
                                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.dynamicColorEnabled, onCheckedChange = { viewModel.setDynamicColor(it) })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.studio_expressive_motion), style = MaterialTheme.typography.bodySmall)
                                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.expressiveMotion, onCheckedChange = { viewModel.setExpressiveMotion(it) })
                                }
                            }
                        }
                    }

                    // Instant Language Switcher Card (Single source of truth for all 7 languages + System)
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.studio_language_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.studio_language_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val configLocaleTag = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0)?.toLanguageTag().orEmpty()
                                val activeAppTag = remember(prefs.appLanguageTag, prefs.useSystemLocale, configLocaleTag) {
                                    val systemLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
                                    when {
                                        prefs.useSystemLocale -> ""
                                        !systemLocales.isEmpty -> systemLocales.toLanguageTags().substringBefore(",")
                                        prefs.appLanguageTag.isNotBlank() -> prefs.appLanguageTag
                                        else -> configLocaleTag
                                    }
                                }
                                val languageOptions = remember {
                                    listOf(
                                        "" to com.wateera.app.R.string.studio_language_system,
                                        "ar-EG" to com.wateera.app.R.string.studio_language_egyptian,
                                        "ar" to com.wateera.app.R.string.studio_language_msa,
                                        "en" to com.wateera.app.R.string.studio_language_english
                                    )
                                }
                                val extraLanguages = remember {
                                    listOf(
                                        "fr" to "Français",
                                        "tr" to "Türkçe",
                                        "id" to "Bahasa Indonesia",
                                        "ur" to "اردو"
                                    )
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    languageOptions.forEach { (tag, labelRes) ->
                                        val isSelected = if (tag.isEmpty()) {
                                            activeAppTag.isEmpty()
                                        } else {
                                            activeAppTag.equals(tag, ignoreCase = true)
                                        }
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setAppLanguageTag(tag) },
                                            label = {
                                                Text(
                                                    androidx.compose.ui.res.stringResource(labelRes),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        )
                                    }
                                    extraLanguages.forEach { (tag, label) ->
                                        val isSelected = activeAppTag.equals(tag, ignoreCase = true)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setAppLanguageTag(tag) },
                                            label = { Text(label, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3 Vibrant V3 Theme Swatch Cards
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemePresets.all.forEach { theme ->
                                val selected = theme.id == prefs.themePresetId
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .border(
                                            if (selected) 2.dp else 1.2.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            RoundedCornerShape(20.dp)
                                        )
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { viewModel.setThemePreset(theme.id) }
                                        .padding(vertical = 14.dp, horizontal = 8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(theme.primary))
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(theme.secondary))
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(theme.tertiary))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(theme.nameAr, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(theme.nameEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // Live Bilingual Font Preview + 6 Arabic + 6 English Pickers + Slider
                    item {
                        val previewArFamily = com.wateera.app.core.theme.WateeraFonts.fontFamily(prefs.arabicFontPreset)
                        val previewEnFamily = com.wateera.app.core.theme.WateeraFonts.fontFamily(prefs.englishFontPreset)
                        val scalePct = (prefs.fontScalePercent.coerceIn(0.85f, 1.25f) * 100).toInt()

                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.studio_font_preview_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.studio_font_preview_headline),
                                        fontFamily = previewArFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        stringResource(R.string.studio_font_preview_body),
                                        fontFamily = previewArFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Steady progress every day",
                                            fontFamily = previewEnFamily,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "05:06 PM",
                                            fontFamily = previewEnFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Text(stringResource(R.string.studio_arabic_fonts_title), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.wateera.app.core.theme.ArabicFontPreset.entries.forEach { preset ->
                                        val isSelected = prefs.arabicFontPreset == preset
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setArabicFontPreset(preset) },
                                            label = {
                                                Text(
                                                    preset.labelAr.replace(" Sans Arabic", ""),
                                                    fontFamily = com.wateera.app.core.theme.WateeraFonts.fontFamily(preset),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        )
                                    }
                                }

                                Text(stringResource(R.string.studio_english_fonts_title), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.wateera.app.core.theme.EnglishFontPreset.entries.forEach { preset ->
                                        val isSelected = prefs.englishFontPreset == preset
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setEnglishFontPreset(preset) },
                                            label = {
                                                Text(
                                                    preset.label,
                                                    fontFamily = com.wateera.app.core.theme.WateeraFonts.fontFamily(preset),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(
                                            R.string.studio_text_size,
                                            com.wateera.app.core.locale.LocaleHelper.ltrIsolate("$scalePct%")
                                        ),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Slider(
                                    value = prefs.fontScalePercent.coerceIn(0.85f, 1.25f),
                                    onValueChange = { viewModel.setFontScalePercent(it) },
                                    valueRange = 0.85f..1.25f
                                )
                            }
                        }
                    }
                }

                2 -> { // Prayer City, Hijri Offset & Battery Reliability (single language switcher lives in Appearance)
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.studio_hijri_offset, prefs.hijriOffsetDays), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Slider(value = prefs.hijriOffsetDays.toFloat(), onValueChange = { viewModel.setHijriOffset(it.toInt()) }, valueRange = -2f..2f, steps = 3)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.studio_hanafi_asr))
                                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.hanafiAsr, onCheckedChange = { viewModel.setHanafiAsr(it) })
                                }
                            }
                        }
                    }
                    item {
                        val mfr = remember { Build.MANUFACTURER.lowercase() }
                        val (oemTitleRes, oemAdviceRes) = when {
                            "xiaomi" in mfr || "redmi" in mfr || "poco" in mfr -> R.string.oem_xiaomi_title to R.string.oem_xiaomi_advice
                            "samsung" in mfr -> R.string.oem_samsung_title to R.string.oem_samsung_advice
                            "oppo" in mfr || "realme" in mfr || "oneplus" in mfr -> R.string.oem_oppo_title to R.string.oem_oppo_advice
                            else -> R.string.oem_generic_title to R.string.oem_generic_advice
                        }
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = semantics.warning)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(oemTitleRes), fontWeight = FontWeight.Bold)
                                }
                                Text(stringResource(oemAdviceRes), style = MaterialTheme.typography.bodySmall)
                                Text(stringResource(R.string.studio_alarms_battery_status, stringResource(if (exactOk) R.string.studio_status_on else R.string.studio_status_off), stringResource(if (batteryOk) R.string.studio_status_on else R.string.studio_status_off)), style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        OutlinedButton(onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
                                        }) { Text(stringResource(R.string.studio_alarm_permission_btn), maxLines = 1, softWrap = false) }
                                    }
                                    OutlinedButton(onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }
                                    }) { Text(stringResource(R.string.studio_battery_settings_btn), maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    }
                    items(CityCatalog.cities.take(10), key = { it.nameEn }) { city ->
                        val isCitySelected = city.nameAr == prefs.cityName || city.nameEn.equals(prefs.cityName, ignoreCase = true)
                        WateeraCard(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.setCity(city) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    if (isSettingsRtl) city.nameAr else city.nameEn,
                                    fontWeight = if (isCitySelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isCitySelected) Text("✓", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                else -> { // Security, Native Google Sign-In, Master Panel, Updater & Ownership
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.studio_biometric_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LockScope.entries.forEach { lock ->
                                        FilterChip(selected = prefs.lockScope == lock, onClick = { viewModel.setLockScope(lock) }, label = { Text(lock.labelAr) })
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.studio_privacy_blur))
                                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.privacyBlurEnabled, onCheckedChange = { viewModel.setPrivacyBlur(it) })
                                }
                                val integrity = remember(context) { com.wateera.app.core.security.ApkIntegrityVerifier.verify(context) }
                                Text(
                                    text = when {
                                        integrity.isVerifiedOfficial -> stringResource(R.string.studio_sig_verified)
                                        integrity.isDebugBuild -> stringResource(R.string.studio_sig_debug)
                                        else -> stringResource(R.string.studio_sig_mismatch)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (integrity.isVerifiedOfficial) semantics.success else semantics.warning
                                )
                            }
                        }
                    }

                    // Dual-Path Native Google Sign-In + Browser OAuth 2.0 PKCE Card (NO manual token paste!)
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(R.string.studio_drive_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_drive_sub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                val acc = signedInAccount
                                if (acc == null) {
                                    Text(
                                        stringResource(R.string.studio_drive_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                when (val res = viewModel.authManager.signInNative(context)) {
                                                    is NativeAuthStepResult.Ready -> viewModel.onNativeSignInReady(res.account, res.accessToken)
                                                    is NativeAuthStepResult.NeedsResolution -> {
                                                        pendingNativeAccount = res.account
                                                        driveResolutionLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                                                    }
                                                    is NativeAuthStepResult.FallbackToBrowser -> {
                                                        viewModel.notify(res.reason)
                                                        launchBrowserOAuth()
                                                    }
                                                    is NativeAuthStepResult.Error -> viewModel.notify(res.message)
                                                }
                                            }
                                        }
                                    ) {
                                        Text(stringResource(R.string.studio_drive_signin_google))
                                    }
                                    OutlinedButton(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { launchBrowserOAuth() }
                                    ) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.drive_sign_in_browser))
                                    }
                                } else {
                                    Text(acc.displayName.ifBlank { acc.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${acc.email}  •  ${if (acc.authMethod == "BROWSER_APPAUTH" || acc.authMethod == "BROWSER_PKCE") "PKCE" else "Device"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            enabled = !syncBusy,
                                            onClick = { viewModel.syncWithGoogleDrive(authService, passphrase) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                stringResource(if (syncBusy) R.string.drive_syncing else R.string.drive_sync_now),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            enabled = !syncBusy,
                                            onClick = { viewModel.restoreFromGoogleDrive(authService, passphrase) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                stringResource(R.string.drive_restore_btn),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.signOutGoogleDrive() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(stringResource(R.string.auth_sign_out)) }
                                }
                            }
                        }
                    }

                    // Master Device Registry Panel (verified OAuth session only)
                    if (isMaster) {
                        item {
                            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.studio_master_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(stringResource(R.string.studio_master_email, WATEERA_MASTER_EMAIL), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    val devices = deviceRegistry?.devices.orEmpty()
                                    val weekAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
                                    val activeCount = devices.count { it.lastSeenMillis >= weekAgo }
                                    Text(
                                        if (devices.isEmpty()) stringResource(R.string.studio_master_empty)
                                        else stringResource(R.string.studio_master_counts, devices.size, activeCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    devices.take(10).forEach { d ->
                                        Text(
                                            "• ${d.model} (${d.androidVersion}) — v${d.appVersion}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hidden Developer Broadcast Console (EXCLUSIVELY for verified yousefzaky25@gmail.com)
                    if (com.wateera.app.core.push.DeveloperAuthGuard.isAuthorizedDeveloper(
                            isSignedIn = signedInAccount != null,
                            isEmailVerified = signedInAccount?.isEmailVerified == true && !signedInAccount?.email.isNullOrBlank(),
                            email = signedInAccount?.email
                        )
                    ) {
                        item {
                            com.wateera.app.ui.admin.DeveloperBroadcastCard(
                                idTokenProvider = {
                                    viewModel.authManager.getValidIdToken(authService)
                                },
                                onNotify = { viewModel.notify(it) }
                            )
                        }
                    }

                    // Encrypted Local Backup
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(R.string.studio_local_backup_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_local_backup_sub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                OutlinedTextField(
                                    value = passphrase,
                                    onValueChange = { passphrase = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.studio_backup_passphrase)) },
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { viewModel.exportEncryptedBackup(context, passphrase) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.studio_backup_export))
                                    }
                                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.studio_backup_restore))
                                    }
                                }
                            }
                        }
                    }

                    // In-App GitHub Updater Card
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(R.string.studio_updates_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_updates_sub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(stringResource(R.string.studio_current_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(R.string.studio_auto_check_updates), style = MaterialTheme.typography.bodySmall)
                                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.autoCheckUpdates, onCheckedChange = { viewModel.setAutoCheckUpdates(it) })
                                }
                                val statusText = when (val s = updateState) {
                                    UpdateCheckResult.Idle -> stringResource(R.string.studio_update_idle)
                                    UpdateCheckResult.Checking -> stringResource(R.string.studio_update_checking)
                                    UpdateCheckResult.NoReleasesPublished -> stringResource(R.string.studio_update_none)
                                    is UpdateCheckResult.UpToDate -> stringResource(R.string.studio_update_uptodate, s.currentVersion)
                                    is UpdateCheckResult.UpdateAvailable -> stringResource(R.string.studio_update_available, s.latestVersion)
                                    is UpdateCheckResult.Error -> s.message
                                }
                                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                downloadProgress?.let { p ->
                                    LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                                    Text(stringResource(R.string.studio_downloading_pct, (p * 100).toInt()), style = MaterialTheme.typography.labelSmall)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.checkForUpdates(manual = true) },
                                        enabled = updateState !is UpdateCheckResult.Checking,
                                        modifier = Modifier.weight(1f)
                                    ) { Text(stringResource(R.string.update_check_now)) }
                                    val available = updateState as? UpdateCheckResult.UpdateAvailable
                                    if (available != null) {
                                        OutlinedButton(
                                            onClick = { viewModel.downloadAndInstallUpdate(context, available.downloadUrl) },
                                            enabled = downloadProgress == null,
                                            modifier = Modifier.weight(1f)
                                        ) { Text(stringResource(R.string.studio_update_btn, available.latestVersion)) }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.REPO_RELEASES_PAGE)))
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(stringResource(R.string.studio_releases_btn)) }
                                    }
                                }
                            }
                        }
                    }

                    // Wateera Announcements (Zero-server GitHub announcements.json)
                    item {
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(R.string.studio_announcements_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_announcements_sub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(R.string.announcements_enable_label), style = MaterialTheme.typography.bodySmall)
                                    com.wateera.app.ui.components.WateeraSwitch(
                                        checked = prefs.announcementsEnabled,
                                        onCheckedChange = { viewModel.setAnnouncementsEnabled(it) }
                                    )
                                }
                                if (announcements.isEmpty()) {
                                    Text(
                                        stringResource(R.string.announcements_empty),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    val uniqueAnnouncements = remember(announcements) {
                                        announcements.distinctBy { it.title.trim() }.take(3)
                                    }
                                    uniqueAnnouncements.forEachIndexed { idx, msg ->
                                        if (idx > 0) {
                                            androidx.compose.material3.HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(msg.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(msg.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (msg.actionLabel.isNotBlank() && msg.actionUrl.isNotBlank()) {
                                                TextButton(
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(msg.actionUrl)))
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(0.dp)
                                                ) {
                                                    Text(msg.actionLabel, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.refreshAnnouncements(manual = true) },
                                    enabled = !checkingAnnouncements,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(if (checkingAnnouncements) R.string.announcements_checking else R.string.announcements_refresh))
                                }
                            }
                        }
                    }

                    // Ownership & Developer Info
                    item {
                        WateeraCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.ownership_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.ownership_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    stringResource(R.string.ownership_developer, com.wateera.app.core.locale.LocaleHelper.ltrIsolate("Eng. Youssef Reda")),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    stringResource(
                                        R.string.ownership_phone,
                                        com.wateera.app.core.locale.LocaleHelper.ltrIsolate("+20 101 958 4594"),
                                        com.wateera.app.core.locale.LocaleHelper.ltrIsolate("(01019584594)")
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    stringResource(R.string.ownership_email, com.wateera.app.core.locale.LocaleHelper.ltrIsolate("yousefzaky25@outlook.com")),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
            }
        }
        }
    }
}
