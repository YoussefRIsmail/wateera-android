package com.wateera.app

import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteBlockType
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.export.NoteExporter
import com.wateera.app.core.feature.FeaturePreset
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.core.nlp.ArabicTaskNlpParser
import com.wateera.app.core.prayer.PrayerEngine
import com.wateera.app.core.preferences.CalculationMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WateeraCoreTest {

    @Test
    fun prayerEngine_calculatesValidOrderForCairo() {
        val times = PrayerEngine.calculate(
            date = LocalDate.of(2026, 5, 1),
            latitude = 30.0444,
            longitude = 31.2357,
            timeZoneId = "Africa/Cairo",
            method = CalculationMethod.EGYPT
        )
        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.asrMinutes)
        assertTrue(times.asrMinutes < times.maghribMinutes)
        assertTrue(times.maghribMinutes < times.ishaMinutes)
    }

    @Test
    fun qiblaBearing_forCairoIsSoutheast() {
        val bearing = PrayerEngine.qiblaBearingDegrees(30.0444, 31.2357)
        assertTrue("Expected Cairo Qibla near 136°, got $bearing", bearing in 130.0..145.0)
    }

    @Test
    fun nlpParser_parsesEgyptianTaskDraft() {
        val today = LocalDate.of(2026, 12, 26)
        val draft = ArabicTaskNlpParser.parse("مذاكرة كود بكرة الساعة 7 بالليل ~45د !1 #تطوير @مهم", today)
        assertEquals(today.plusDays(1).toEpochDay(), draft.scheduledEpochDay)
        assertEquals(19 * 60, draft.startTimeMinutes)
        assertEquals(45, draft.durationMinutes)
        assertEquals(1, draft.priority)
        assertEquals("تطوير", draft.projectName)
        assertTrue(draft.tags.contains("مهم"))
    }

    @Test
    fun nlpParser_detectsPrayerAnchorAndVoiceRambleSplit() {
        val draft = ArabicTaskNlpParser.parse("قراءة قرآن بعد الفجر")
        assertEquals(PrayerAnchor.FAJR, draft.prayerAnchor)

        val split = ArabicTaskNlpParser.splitVoiceRamble("أذكار الصباح وكمان مشي نص ساعة وبعدين مكالمة مهمة")
        assertEquals(3, split.size)
    }

    @Test
    fun featurePresets_alwaysKeepTodayHubEnabled() {
        FeaturePreset.entries.forEach { preset ->
            assertTrue(preset.enabledSet().contains(WateeraFeature.TODAY_HUB))
        }
    }

    @Test
    fun noteExporter_rendersMarkdownCorrectly() {
        val note = NoteEntity(title = "ملاحظة اختبار", category = "شغل")
        val md = NoteExporter.toMarkdown(
            note,
            listOf(
                NoteBlock(type = NoteBlockType.CHECKLIST, content = "مراجعة الخطة", checked = true),
                NoteBlock(type = NoteBlockType.PARAGRAPH, content = "تفاصيل")
            )
        )
        assertTrue(md.contains("# ملاحظة اختبار"))
        assertTrue(md.contains("- [x] مراجعة الخطة"))
    }

    @Test
    fun updateChecker_comparesSemverCorrectly() {
        assertTrue(com.wateera.app.core.updater.GitHubUpdateChecker.isNewerVersion("2.1.0", "2.0.0"))
        assertTrue(com.wateera.app.core.updater.GitHubUpdateChecker.isNewerVersion("v2.10.0", "2.9.9"))
        assertTrue(!com.wateera.app.core.updater.GitHubUpdateChecker.isNewerVersion("2.0.0", "2.0.0"))
        assertTrue(!com.wateera.app.core.updater.GitHubUpdateChecker.isNewerVersion("1.9.9", "2.0.0"))
    }

    @Test
    fun authSession_tracksTokenFreshnessAndBrowserClientIdRules() {
        val now = 1_700_000_000_000L
        val activeSession = com.wateera.app.core.auth.WateeraAuthSession(
            provider = com.wateera.app.core.auth.WateeraAuthManager.PROVIDER_NATIVE_GMS,
            email = "yousefzaky25@gmail.com",
            displayName = "Eng. Youssef Reda",
            accessToken = "ya29.test_token",
            accessTokenExpiresAtMillis = now + 15 * 60_000L
        )
        assertTrue(activeSession.isAccessTokenFresh(now))
        assertTrue(!activeSession.copy(accessTokenExpiresAtMillis = now + 30_000L).isAccessTokenFresh(now))

        val missingAndroidId = com.wateera.app.core.auth.WateeraAuthManager.validateBrowserClientId("   ")
        assertTrue(missingAndroidId.isFailure)
        assertTrue(missingAndroidId.exceptionOrNull()?.message?.contains("WATEERA_GOOGLE_ANDROID_CLIENT_ID") == true)

        val scheme = com.wateera.app.core.auth.WateeraAuthManager.resolveBrowserRedirectScheme(
            "123456789-abcdef.apps.googleusercontent.com"
        )
        assertEquals("com.googleusercontent.apps.123456789-abcdef", scheme)
    }
}
