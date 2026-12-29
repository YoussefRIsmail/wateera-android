package com.wateera.app

import com.wateera.app.core.push.GitHubAnnouncementManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class GitHubAnnouncementManagerTest {

    @Test
    fun parseAnnouncements_readsAllAndEmailTargets() {
        val raw = """
            {
              "announcements": [
                {
                  "id": "welcome-1",
                  "title": "أهلاً بك",
                  "body": "رسالة ترحيب",
                  "target": "all",
                  "actionLabel": "مشاركة",
                  "actionUrl": "https://github.com/YoussefRIsmail/wateera-android/releases/latest",
                  "createdAt": "2026-12-29T16:00:00Z"
                },
                {
                  "id": "vip-1",
                  "title": "رسالة خاصة",
                  "body": "للمستخدم المحدد فقط",
                  "target": ["User@Gmail.com", "admin@gmail.com"]
                }
              ]
            }
        """.trimIndent()

        val items = GitHubAnnouncementManager.parseAnnouncements(raw)
        assertEquals(2, items.size)
        assertEquals("welcome-1", items[0].id)
        assertTrue(GitHubAnnouncementManager.isEligible(items[0], null, false))
        assertTrue(GitHubAnnouncementManager.isEligible(items[1], "user@gmail.com", true))
        assertFalse(GitHubAnnouncementManager.isEligible(items[1], "user@gmail.com", false))
        assertFalse(GitHubAnnouncementManager.isEligible(items[1], "other@gmail.com", true))
    }

    @Test
    fun buildAnnouncementJsonSnippet_producesValidAnnouncementObject() {
        val snippet = GitHubAnnouncementManager.buildAnnouncementJsonSnippet(
            title = "تحديث جديد",
            body = "تفاصيل التحديث",
            targetAll = false,
            targetEmails = listOf("User1@Gmail.com", "invalid", "user1@gmail.com", "user2@gmail.com"),
            actionLabel = "فتح",
            actionUrl = "https://github.com/YoussefRIsmail/wateera-android/releases/latest",
            nowInstant = Instant.parse("2026-12-29T16:00:00Z")
        )
        val wrapped = """{ "announcements": [ $snippet ] }"""
        val parsed = GitHubAnnouncementManager.parseAnnouncements(wrapped)
        assertEquals(1, parsed.size)
        assertEquals("تحديث جديد", parsed[0].title)
        assertTrue(GitHubAnnouncementManager.isEligible(parsed[0], "user2@gmail.com", true))
        assertFalse(GitHubAnnouncementManager.isEligible(parsed[0], "other@gmail.com", true))
    }
}
