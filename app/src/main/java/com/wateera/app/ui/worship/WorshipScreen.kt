package com.wateera.app.ui.worship

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.WorshipLogEntity
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.prayer.DailyPrayerTimes
import com.wateera.app.core.prayer.PrayerEngine
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import com.wateera.app.ui.components.WateeraCard
import com.wateera.app.ui.components.WateeraTopTabBar
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

private val ATHKAR_LIST = listOf(
    "سبحان الله" to 33,
    "الحمد لله" to 33,
    "الله أكبر" to 34,
    "أستغفر الله العظيم" to 100,
    "لا إله إلا الله وحده لا شريك له" to 100,
    "اللهم صلّ وسلّم على نبينا محمد" to 10
)

@Composable
fun WorshipScreen(
    prefs: UserPreferences,
    flags: FeatureFlags,
    prayerTimes: DailyPrayerTimes,
    worshipLog: WorshipLogEntity?,
    onUpdateWorship: ((WorshipLogEntity) -> WorshipLogEntity) -> Unit,
    onSetExcusedPause: (Boolean) -> Unit,
    onSetKhatmahDays: (Int) -> Unit,
    onSetQadaTotal: (Int) -> Unit,
    onSetRamadanMode: (Boolean) -> Unit
) {
    val prayersLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_tab_prayers)
    val salahLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_tab_salah)
    val athkarLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_tab_athkar)
    val subTabs = buildList {
        if (flags.isEnabled(WateeraFeature.PRAYER_TIMES_QIBLA)) add("prayers" to prayersLabel)
        if (flags.isEnabled(WateeraFeature.SALAH_QADA_EXCUSED_TRACKER)) add("salah" to salahLabel)
        if (flags.isEnabled(WateeraFeature.ATHKAR_AND_KHATMAH)) add("athkar" to athkarLabel)
    }.ifEmpty { listOf("prayers" to prayersLabel) }

    var selectedTab by remember { mutableIntStateOf(0) }
    val safeTab = selectedTab.coerceIn(0, subTabs.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        WateeraTopTabBar(
            tabs = subTabs.map { it.second },
            selectedIndex = safeTab,
            onSelectTab = { selectedTab = it }
        )

        val isWorshipRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        AnimatedContent(
            targetState = safeTab,
            transitionSpec = {
                com.wateera.app.ui.theme.WateeraTransitions.subTabTransform(
                    forward = targetState > initialState,
                    isRtl = isWorshipRtl
                )
            },
            label = "worshipTab"
        ) { activeTab ->
            when (subTabs[activeTab].first) {
                "prayers" -> PrayerAndQiblaTab(prefs, prayerTimes, onSetRamadanMode)
                "salah" -> SalahAndQadaTab(prefs, worshipLog, onUpdateWorship, onSetExcusedPause, onSetQadaTotal)
                else -> AthkarAndKhatmahTab(prefs, worshipLog, onUpdateWorship, onSetKhatmahDays, onSetQadaTotal)
            }
        }
    }
}

@Composable
private fun PrayerAndQiblaTab(
    prefs: UserPreferences,
    prayerTimes: DailyPrayerTimes,
    onSetRamadanMode: (Boolean) -> Unit
) {
    val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
    val next = prayerTimes.nextPrayer(nowMinutes)
    val diff = (next.third - nowMinutes).coerceAtLeast(0)
    val hoursLeft = diff / 60
    val minsLeft = diff % 60
    val hijri = PrayerEngine.formatHijriDate(LocalDate.now(), prefs.hijriOffsetDays, true)
    val qiblaBearing = remember(prefs.latitude, prefs.longitude) {
        PrayerEngine.qiblaBearingDegrees(prefs.latitude, prefs.longitude)
    }

    val context = LocalContext.current
    var azimuth by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        @Suppress("DEPRECATION")
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ORIENTATION)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                azimuth = event.values[0]
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(listener) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WateeraCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("${prefs.cityName} • $hijri", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Text("الصلاة الجاية: ${next.second}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "باقي $hoursLeft ساعة و $minsLeft دقيقة • ${DailyPrayerTimes.formatMinutes12h(next.third)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    prayerTimes.asList().forEach { (key, nameAr, mins) ->
                        val isNext = key == next.first
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(nameAr, fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium)
                            Text(DailyPrayerTimes.formatMinutes12h(mins), fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        // Qibla Compass strictly wrapped in LTR so angles never mirror in Arabic RTL
        item {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("اتجاه القبلة (${qiblaBearing.toInt()}°)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val tertiaryColor = MaterialTheme.colorScheme.tertiary
                        val outlineColor = MaterialTheme.colorScheme.outlineVariant
                        val needleAngle = (qiblaBearing.toFloat() - azimuth)
                        Canvas(modifier = Modifier.size(160.dp)) {
                            val r = size.minDimension / 2f - 8f
                            drawCircle(color = outlineColor, radius = r, style = Stroke(width = 6f))
                            rotate(degrees = needleAngle) {
                                drawLine(
                                    color = primaryColor,
                                    start = center,
                                    end = Offset(center.x, center.y - r + 14f),
                                    strokeWidth = 10f
                                )
                                drawCircle(color = tertiaryColor, radius = 12f, center = Offset(center.x, center.y - r + 18f))
                            }
                            drawCircle(color = primaryColor, radius = 8f, center = center)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("لو الاتجاه مش دقيق، حرّك الموبايل على شكل رقم 8 للمعايرة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Ramadan Mode toggle card
        item {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("وضع رمضان", fontWeight = FontWeight.Bold)
                        Text("يبرز مواعيد السحور والإفطار (${DailyPrayerTimes.formatMinutes12h(prayerTimes.fajrMinutes)} / ${DailyPrayerTimes.formatMinutes12h(prayerTimes.maghribMinutes)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.ramadanMode, onCheckedChange = onSetRamadanMode)
                }
            }
        }
    }
}

@Composable
private fun SalahAndQadaTab(
    prefs: UserPreferences,
    worshipLog: WorshipLogEntity?,
    onUpdateWorship: ((WorshipLogEntity) -> WorshipLogEntity) -> Unit,
    onSetExcusedPause: (Boolean) -> Unit,
    onSetQadaTotal: (Int) -> Unit
) {
    val log = worshipLog ?: WorshipLogEntity(epochDay = LocalDate.now().toEpochDay())
    val haptic = LocalHapticFeedback.current
    val semantics = LocalWateeraSemanticColors.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Excused pause toggle
        item {
            WateeraCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (prefs.excusedPauseActive) semantics.infoContainer else null,
                contentColor = if (prefs.excusedPauseActive) semantics.onInfoContainer else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PauseCircle,
                        contentDescription = null,
                        tint = if (prefs.excusedPauseActive) semantics.onInfoContainer else semantics.info
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("إيقاف مؤقت للعذر الشرعي", fontWeight = FontWeight.Bold)
                        Text(
                            "يحفظ سلسلتك بدون أي ضغط",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (prefs.excusedPauseActive) semantics.onInfoContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    com.wateera.app.ui.components.WateeraSwitch(checked = prefs.excusedPauseActive, onCheckedChange = onSetExcusedPause)
                }
            }
        }

        item {
            val prayers = listOf(
                Triple("الفجر", log.fajrDone) { l: WorshipLogEntity -> l.copy(fajrDone = !l.fajrDone) },
                Triple("الظهر", log.dhuhrDone) { l: WorshipLogEntity -> l.copy(dhuhrDone = !l.dhuhrDone) },
                Triple("العصر", log.asrDone) { l: WorshipLogEntity -> l.copy(asrDone = !l.asrDone) },
                Triple("المغرب", log.maghribDone) { l: WorshipLogEntity -> l.copy(maghribDone = !l.maghribDone) },
                Triple("العشاء", log.ishaDone) { l: WorshipLogEntity -> l.copy(ishaDone = !l.ishaDone) }
            )
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("صلوات النهاردة (الفروض)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    prayers.forEach { (name, done, toggle) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onUpdateWorship(toggle)
                                }
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (done) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = null,
                                tint = if (done) semantics.success else MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(name, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // Qada Fasting Tracker
        item {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("قضاء الصيام", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("متبقي عليك: ${prefs.qadaFastingTotal} يوم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSetQadaTotal((prefs.qadaFastingTotal - 1).coerceAtLeast(0)) }) {
                            Icon(Icons.Default.Remove, contentDescription = null)
                        }
                        Text("${prefs.qadaFastingTotal}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onSetQadaTotal(prefs.qadaFastingTotal + 1) }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthkarAndKhatmahTab(
    prefs: UserPreferences,
    worshipLog: WorshipLogEntity?,
    onUpdateWorship: ((WorshipLogEntity) -> WorshipLogEntity) -> Unit,
    onSetKhatmahDays: (Int) -> Unit,
    onSetQadaTotal: (Int) -> Unit
) {
    val dailyPages = (604f / prefs.khatmahTargetDays.coerceAtLeast(1)).toInt().coerceAtLeast(1)
    val log = worshipLog ?: WorshipLogEntity(epochDay = LocalDate.now().toEpochDay())

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Morning Athkar Card
        item(key = "morning_athkar") {
            WateeraCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_athkar_morning_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_athkar_morning_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.90f)
                    )
                }
            }
        }

        // Evening Athkar Card
        item(key = "evening_athkar") {
            WateeraCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_athkar_evening_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_athkar_evening_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.90f)
                    )
                }
            }
        }

        // Khatmah Calculator
        item(key = "khatmah_calc") {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_khatmah_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        androidx.compose.ui.res.stringResource(
                            com.wateera.app.R.string.worship_khatmah_summary,
                            prefs.khatmahTargetDays,
                            dailyPages,
                            abs(dailyPages / 4).coerceAtLeast(1)
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 90).forEach { d ->
                            FilterChip(
                                selected = prefs.khatmahTargetDays == d,
                                onClick = { onSetKhatmahDays(d) },
                                label = {
                                    Text(
                                        androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_khatmah_days_chip, d),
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
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_khatmah_read_today, log.khatmahPagesRead),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = { onUpdateWorship { it.copy(khatmahPagesRead = it.khatmahPagesRead + 4) } }) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_khatmah_add_pages),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Qada Fasting Tracker
        item(key = "qada_fasting_card") {
            WateeraCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_qada_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_qada_remaining, prefs.qadaFastingTotal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSetQadaTotal((prefs.qadaFastingTotal - 1).coerceAtLeast(0)) }) {
                            Icon(Icons.Default.Remove, contentDescription = null)
                        }
                        Text(
                            "${prefs.qadaFastingTotal}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onSetQadaTotal(prefs.qadaFastingTotal + 1) }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }
                }
            }
        }

        item(key = "tasbeeh_hint") {
            Text(
                androidx.compose.ui.res.stringResource(com.wateera.app.R.string.worship_open_tasbeeh_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
