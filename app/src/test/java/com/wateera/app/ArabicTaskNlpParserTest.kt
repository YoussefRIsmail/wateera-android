package com.wateera.app

import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.nlp.ArabicTaskNlpParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ArabicTaskNlpParserTest {
    private val fixedToday = LocalDate.of(2026, 12, 30)

    @Test
    fun parsesArabicAndEnglishDurationsWithoutTilde() {
        val studyAr = ArabicTaskNlpParser.parse("مذاكرة ساعتين بكرة بعد العصر", fixedToday)
        assertEquals(120, studyAr.durationMinutes)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), studyAr.scheduledEpochDay)
        assertEquals(PrayerAnchor.ASR, studyAr.prayerAnchor)

        val halfHour = ArabicTaskNlpParser.parse("قراءة نص ساعة", fixedToday)
        assertEquals(30, halfHour.durationMinutes)

        val quarterHour = ArabicTaskNlpParser.parse("مراجعة ربع ساعة", fixedToday)
        assertEquals(15, quarterHour.durationMinutes)

        val studyEn = ArabicTaskNlpParser.parse("Study 2h tomorrow after Asr", fixedToday)
        assertEquals(120, studyEn.durationMinutes)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), studyEn.scheduledEpochDay)
        assertEquals(PrayerAnchor.ASR, studyEn.prayerAnchor)

        val focusEn = ArabicTaskNlpParser.parse("Focus 45m", fixedToday)
        assertEquals(45, focusEn.durationMinutes)
    }

    @Test
    fun parsesExplicitClockTimesWithoutConfusingDuration() {
        val meetingAr = ArabicTaskNlpParser.parse("اجتماع الساعة 5", fixedToday)
        assertEquals(5 * 60, meetingAr.startTimeMinutes)
        assertEquals(30, meetingAr.durationMinutes)

        val meetingEn = ArabicTaskNlpParser.parse("Meeting at 5pm", fixedToday)
        assertEquals(17 * 60, meetingEn.startTimeMinutes)
        assertEquals(30, meetingEn.durationMinutes)

        val prayerOnly = ArabicTaskNlpParser.parse("أذكار بعد الفجر", fixedToday)
        assertEquals(PrayerAnchor.FAJR, prayerOnly.prayerAnchor)
        assertNull(prayerOnly.startTimeMinutes)
    }
}
