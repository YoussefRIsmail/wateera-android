package com.wateera.app

import com.wateera.app.core.updater.GitHubUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateCheckerTest {
    @Test
    fun semver_comparesStandardAndPreReleaseTags() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.2.1", "2.2.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.2.0", "2.1.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("v2.10.0", "2.9.9"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.2.0", "2.2.0-beta.1"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("2.2.0-beta.1", "2.2.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("2.2.0", "2.2.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.9.9", "2.0.0"))
    }

    @Test
    fun parseReleaseNotesSections_parsesStructuredArabicChangelog() {
        val sample = """
            ## v2.2.1
            ### ✨ الجديد في التحديث
            - تسجيل دخول مباشر بحساب Gmail الموجود على موبايلك.
            - عرض واضح لتفاصيل كل تحديث جديد باللغة العربية.

            ### 🎨 تحسينات الشكل والسلاسة
            - توحيد تصميم الكروت والهوامش في كل شاشات التطبيق.

            ### 🛠️ إصلاحات مهمة
            - إصلاح حفظ جلسة تسجيل الدخول وتجديد التوكن تلقائياً.
        """.trimIndent()

        val sections = GitHubUpdateChecker.parseReleaseNotesSections(sample)
        assertEquals(3, sections.size)
        assertEquals("✨ الجديد في التحديث", sections[0].heading)
        assertEquals(2, sections[0].items.size)
        assertEquals("🎨 تحسينات الشكل والسلاسة", sections[1].heading)
        assertEquals("🛠️ إصلاحات مهمة", sections[2].heading)
    }
}
