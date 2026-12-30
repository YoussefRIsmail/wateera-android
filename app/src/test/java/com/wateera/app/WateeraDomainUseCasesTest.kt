package com.wateera.app

import com.wateera.app.core.database.GlobalSearchFtsEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.preferences.UserPreferences
import com.wateera.app.domain.usecase.ComputeNextRecurrenceUseCase
import com.wateera.app.domain.usecase.GetPrayerTimesUseCase
import com.wateera.app.domain.usecase.PromoteMilestoneToTaskUseCase
import com.wateera.app.domain.usecase.SanitizeSearchQueryUseCase
import com.wateera.app.navigation.WateeraHubTab
import com.wateera.app.navigation.WateeraRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.LocalDate

class WateeraDomainUseCasesTest {

    @Test
    fun computeNextRecurrence_clampsMonthEndAndLeapYearSafely() {
        // Jan 31, 2026 (non-leap year) -> Feb 28, 2026
        val jan31 = LocalDate.of(2026, 1, 31).toEpochDay()
        val nextNonLeap = ComputeNextRecurrenceUseCase(jan31, "MONTHLY:31")
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), nextNonLeap)

        // Jan 31, 2028 (leap year) -> Feb 29, 2028
        val jan31Leap = LocalDate.of(2028, 1, 31).toEpochDay()
        val nextLeap = ComputeNextRecurrenceUseCase(jan31Leap, "MONTHLY:31")
        assertEquals(LocalDate.of(2028, 2, 29).toEpochDay(), nextLeap)

        // Weekly Mon(1), Wed(3), Fri(5) starting Wednesday Dec 30, 2026 -> Friday Jan 1, 2027
        val wed = LocalDate.of(2026, 12, 30).toEpochDay()
        val nextFri = ComputeNextRecurrenceUseCase(wed, "WEEKLY:1,3,5")
        assertEquals(LocalDate.of(2027, 1, 1).toEpochDay(), nextFri)
    }

    @Test
    fun sanitizeSearchQuery_stripsFtsOperatorsAndReservedKeywords() {
        assertEquals("قرآن* فجر*", SanitizeSearchQueryUseCase(""" "قرآن" AND (فجر*) OR -NOT """))
        assertEquals("", SanitizeSearchQueryUseCase(""" " * : ( ) - ^ + AND OR NOT NEAR """))
    }

    @Test
    fun promoteMilestoneToTask_isIdempotentAndPreventsDuplicates() {
        val roadmap = RoadmapEntity(id = "r1", title = "إتقان Kotlin")
        val milestone = MilestoneEntity(id = "m1", roadmapId = "r1", title = "بناء اختبارات الوحدة")
        val today = LocalDate.of(2026, 12, 30).toEpochDay()

        val first = PromoteMilestoneToTaskUseCase(roadmap, milestone, today, emptyList())
        assertNotNull(first)
        assertEquals("m1", first!!.roadmapMilestoneId)

        val duplicate = PromoteMilestoneToTaskUseCase(roadmap, milestone, today, listOf(first))
        assertNull(duplicate)
    }

    @Test
    fun getPrayerTimesUseCase_cachesIdenticalDateAndCoordinates() {
        val useCase = GetPrayerTimesUseCase()
        val prefs = UserPreferences()
        val date = LocalDate.of(2026, 12, 30)

        val first = useCase(prefs, date)
        val second = useCase(prefs, date)
        assertSame(first, second)
    }

    @Test
    fun router_mapsSearchEntitiesAndShortcutsCleanly() {
        val noteHit = GlobalSearchFtsEntity("n1", "NOTE", "يومية", "نص")
        assertEquals(WateeraHubTab.GROWTH, WateeraRouter.routeForSearchResult(noteHit).tab)
        assertEquals("notebook", WateeraRouter.routeForSearchResult(noteHit).subTab)

        val habitHit = GlobalSearchFtsEntity("h1", "HABIT", "رياضة", "")
        assertEquals(WateeraHubTab.RHYTHM, WateeraRouter.routeForSearchResult(habitHit).tab)
        assertEquals("habits", WateeraRouter.routeForSearchResult(habitHit).subTab)

        val pomodoroShortcut = WateeraRouter.routeForAppShortcut("com.wateera.app.ACTION_POMODORO")
        assertNotNull(pomodoroShortcut)
        assertEquals(WateeraHubTab.GROWTH, pomodoroShortcut!!.tab)
        assertEquals("pomodoro", pomodoroShortcut.subTab)

        val athkarShortcut = WateeraRouter.routeForAppShortcut("com.wateera.app.ACTION_ATHKAR")
        assertNotNull(athkarShortcut)
        assertEquals(WateeraHubTab.RHYTHM, athkarShortcut!!.tab)
        assertEquals("worship", athkarShortcut.subTab)
    }
}
