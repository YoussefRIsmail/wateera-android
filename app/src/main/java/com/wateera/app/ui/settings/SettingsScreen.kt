package com.wateera.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.BuildConfig
import com.wateera.app.core.alarms.OemBatteryHelper
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.FeatureGroup
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.CityCatalog
import com.wateera.app.core.preferences.AppLocaleMode
import com.wateera.app.core.preferences.LockScope
import com.wateera.app.core.preferences.ThemeMode
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.preferences.WateeraFont
import com.wateera.app.core.sync.WATEERA_MASTER_EMAIL
import com.wateera.app.core.theme.ThemePresets
import com.wateera.app.core.updater.GitHubUpdateChecker
import com.wateera.app.core.updater.UpdateCheckResult
import com.wateera.app.ui.WateeraViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: WateeraViewModel,
    prefs: UserPreferences,
    flags: FeatureFlags
) {
    val context = LocalContext.current
    var section by remember { mutableIntStateOf(0) }
    var passphrase by remember { mutableStateOf("") }
    var driveEmail by remember(prefs.googleAccountEmail) { mutableStateOf(prefs.googleAccountEmail) }
    var driveToken by remember(prefs.googleDriveToken) { mutableStateOf(prefs.googleDriveToken) }
    val updateState by viewModel.updateState.collectAsState()
    val deviceRegistry by viewModel.deviceRegistry.collectAsState()
    val syncBusy by viewModel.syncBusy.collectAsState()
    val isMaster = prefs.googleAccountEmail.trim().equals(WATEERA_MASTER_EMAIL, ignoreCase = true)
    val (exactOk, batteryOk) = remember { viewModel.getAlarmHealth() }
    val (oemTitle, oemAdvice) = remember { OemBatteryHelper.guidanceForCurrentDevice() }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
            viewModel.importEncryptedBackup(bytes, passphrase)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("مركز الميزات", "المظهر", "اللغة والصلاة", "الأمان والنسخ").indices.toList()) { idx ->
                val labels = listOf("مركز الميزات", "المظهر", "اللغة والصلاة", "الأمان والنسخ")
                FilterChip(selected = section == idx, onClick = { section = idx }, label = { Text(labels[idx]) })
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                0 -> { // Feature Studio
                    item {
                        Card(shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("مركز الميزات (شغّل اللي تحتاجه بس)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text("إقفال أي ميزة يخفيها فوراً من غير ما يمسح بياناتك.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(FeaturePreset.CALM_MINIMALIST, FeaturePreset.FULL_POWER, FeaturePreset.STUDENT_LEARNER).forEach { preset ->
                                        FilterChip(
                                            selected = flags.activePreset == preset,
                                            onClick = { viewModel.applyPreset(preset) },
                                            label = { Text(preset.titleArEg) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FeatureGroup.entries.forEach { group ->
                        val itemsInGroup = WateeraFeature.entries.filter { it.group == group }
                        item(key = group.name) {
                            Card(shape = RoundedCornerShape(18.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(group.titleArEg, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    itemsInGroup.forEach { feature ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(feature.labelArEg, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                                Text(feature.descArEg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Switch(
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
                }

                1 -> { // Theme Studio
                    item {
                        Card(shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("استوديو المظهر (16 ستايل)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ThemeMode.entries.forEach { mode ->
                                        FilterChip(selected = prefs.themeMode == mode, onClick = { viewModel.setThemeMode(mode) }, label = { Text(mode.labelAr) })
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("ألوان Material You الديناميكية")
                                    Switch(checked = prefs.dynamicColorEnabled, onCheckedChange = { viewModel.setDynamicColor(it) })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("حركة Expressive ناعمة")
                                    Switch(checked = prefs.expressiveMotion, onCheckedChange = { viewModel.setExpressiveMotion(it) })
                                }
                                Text("الخط العربي المدمج", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WateeraFont.entries.forEach { f ->
                                        FilterChip(selected = prefs.fontFamily == f, onClick = { viewModel.setFontFamily(f) }, label = { Text(f.label) })
                                    }
                                }
                                Text("حجم الخط: ${listOf("صغير", "عادي", "كبير", "أكبر")[prefs.fontScaleStep.coerceIn(0, 3)]}")
                                Slider(value = prefs.fontScaleStep.toFloat(), onValueChange = { viewModel.setFontScaleStep(it.toInt()) }, valueRange = 0f..3f, steps = 2)
                            }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ThemePresets.all.forEach { theme ->
                                val selected = theme.id == prefs.themePresetId
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(105.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { viewModel.setThemePreset(theme.id) }
                                        .padding(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(20.dp).clip(CircleShape).background(theme.primary))
                                        Box(Modifier.size(20.dp).clip(CircleShape).background(theme.secondary))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(theme.nameAr, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                2 -> { // Language, Prayer City & Battery Reliability
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("اللغة واللهجة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppLocaleMode.entries.forEach { m ->
                                        FilterChip(selected = prefs.localeMode == m, onClick = { viewModel.setLocale(m) }, label = { Text(m.label) })
                                    }
                                }
                                Text("تعديل التاريخ الهجري: ${prefs.hijriOffsetDays} يوم")
                                Slider(value = prefs.hijriOffsetDays.toFloat(), onValueChange = { viewModel.setHijriOffset(it.toInt()) }, valueRange = -2f..2f, steps = 3)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("مذهب العصر الحنفي")
                                    Switch(checked = prefs.hanafiAsr, onCheckedChange = { viewModel.setHanafiAsr(it) })
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = Color(0xFFD97706))
                                    Spacer(Modifier.width(8.dp))
                                    Text(oemTitle, fontWeight = FontWeight.Bold)
                                }
                                Text(oemAdvice, style = MaterialTheme.typography.bodySmall)
                                Text("المنبهات الدقيقة: ${if (exactOk) "مفعّل ✓" else "غير مفعّل"} • استثناء البطارية: ${if (batteryOk) "مفعّل ✓" else "غير مفعّل"}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        OutlinedButton(onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
                                        }) { Text("إذن المنبه") }
                                    }
                                    OutlinedButton(onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }
                                    }) { Text("إعدادات البطارية") }
                                }
                            }
                        }
                    }
                    items(CityCatalog.cities.take(10), key = { it.nameEn }) { city ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.setCity(city) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(city.nameAr, fontWeight = if (city.nameAr == prefs.cityName) FontWeight.Bold else FontWeight.Normal)
                                if (city.nameAr == prefs.cityName) Text("✓", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                else -> { // Security, Biometric Lock & Tink Backup
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("قفل البصمة والخصوصية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LockScope.entries.forEach { scope ->
                                        FilterChip(selected = prefs.lockScope == scope, onClick = { viewModel.setLockScope(scope) }, label = { Text(scope.labelAr) })
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("إخفاء المحتوى في التطبيقات الأخيرة")
                                    Switch(checked = prefs.privacyBlurEnabled, onCheckedChange = { viewModel.setPrivacyBlur(it) })
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("نسخ احتياطي مشفّر (AES-256 Tink)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text("يصدّر كل بياناتك في ملف .wateera مشفّر بالكامل أوفلاين.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(
                                    value = passphrase,
                                    onValueChange = { passphrase = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("كلمة سر اختيارية للتشفير") },
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { viewModel.exportEncryptedBackup(context, passphrase) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("تصدير نسخة")
                                    }
                                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("استرجاع")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("مزامنة Google Drive (مجانية 100%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "تعمل مباشرةً على حسابك الشخصي في مجلد (Wateera Backups) باستخدام drive.file API بدون أي سيرفر أو تكلفة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = driveEmail,
                                    onValueChange = { driveEmail = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("بريد حساب Google (أو الماستر)") },
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = driveToken,
                                    onValueChange = { driveToken = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Google Drive OAuth Access Token") },
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.saveGoogleDriveAccount(driveEmail, driveToken) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("حفظ الربط") }
                                    if (prefs.googleAccountEmail.isNotBlank()) {
                                        OutlinedButton(onClick = { viewModel.signOutGoogleDrive() }) {
                                            Text("خروج")
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = !syncBusy && prefs.googleDriveToken.isNotBlank(),
                                        onClick = { viewModel.syncWithGoogleDrive(passphrase) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (syncBusy) "جاري الرفع..." else "مزامنة الآن") }
                                    OutlinedButton(
                                        enabled = !syncBusy && prefs.googleDriveToken.isNotBlank(),
                                        onClick = { viewModel.restoreFromGoogleDrive(passphrase) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("تنزيل النسخة") }
                                }
                            }
                        }
                    }
                    if (isMaster) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("لوحة الماستر — الأجهزة المسجلة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text("الحساب الماستر: $WATEERA_MASTER_EMAIL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    val devices = deviceRegistry?.devices.orEmpty()
                                    val weekAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
                                    val activeCount = devices.count { it.lastSeenMillis >= weekAgo }
                                    Text(
                                        if (devices.isEmpty()) "اضغط (مزامنة الآن) لجلب قائمة الأجهزة المتصلة من Drive."
                                        else "إجمالي الأجهزة المسجلة: ${devices.size}  •  النشطة (آخر 7 أيام): $activeCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    devices.take(10).forEach { d ->
                                        Text(
                                            "• ${d.model} (${d.androidVersion}) — v${d.appVersion} ${if (d.email.isNotBlank()) "[${d.email}]" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("التحديثات التلقائية (GitHub)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text("الإصدار الحالي: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("فحص التحديثات تلقائياً عند فتح التطبيق", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = prefs.autoCheckUpdates, onCheckedChange = { viewModel.setAutoCheckUpdates(it) })
                                }
                                val statusText = when (val s = updateState) {
                                    UpdateCheckResult.Idle -> "جاهز للفحص"
                                    UpdateCheckResult.Checking -> "جاري التحقق من GitHub..."
                                    is UpdateCheckResult.UpToDate -> "أنت على آخر إصدار (${s.currentVersion}) ✓"
                                    is UpdateCheckResult.UpdateAvailable -> "تحديث جديد متاح: v${s.latestVersion}"
                                    is UpdateCheckResult.Error -> s.message
                                }
                                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.checkForUpdates(manual = true) },
                                        enabled = updateState !is UpdateCheckResult.Checking,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("تحقق الآن") }
                                    val available = updateState as? UpdateCheckResult.UpdateAvailable
                                    if (available != null) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(available.downloadUrl)))
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("تحميل v${available.latestVersion}") }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.REPO_RELEASES_PAGE)))
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("صفحة الإصدارات") }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("الملكية وحقوق التطوير", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("يُحظر نسخ أو تعديل أو إعادة توزيع أو استخدام الكود أو التطبيق بدون إذن كتابي مسبق من المطور.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("المطور: Eng. Youssef Reda", style = MaterialTheme.typography.labelMedium)
                                Text("الهاتف / واتساب: +20 101 958 4594 (01019584594)", style = MaterialTheme.typography.labelMedium)
                                Text("البريد: yousefzaky25@outlook.com", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
