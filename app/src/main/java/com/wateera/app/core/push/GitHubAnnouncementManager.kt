package com.wateera.app.core.push

import android.content.Context
import com.wateera.app.core.database.AnnouncementDao
import com.wateera.app.core.database.AnnouncementEntity
import com.wateera.app.core.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

@Serializable
data class RemoteAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val target: JsonElement = JsonPrimitive("all"),
    val actionLabel: String = "",
    val actionUrl: String = "",
    val createdAt: String = ""
)

data class AnnouncementCheckResult(
    val newCount: Int = 0,
    val totalEligible: Int = 0,
    val notModified: Boolean = false,
    val skippedDebounced: Boolean = false,
    val skippedDisabled: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Zero-server, fast GitHub-backed developer announcements manager.
 * Reads `announcements.json` directly from GitHub raw with cache-busting + ETag support.
 */
object GitHubAnnouncementManager {
    const val ANNOUNCEMENTS_URL =
        "https://raw.githubusercontent.com/YoussefRIsmail/wateera-android/main/announcements.json"
    const val EDIT_ANNOUNCEMENTS_URL =
        "https://github.com/YoussefRIsmail/wateera-android/edit/main/announcements.json"
    const val FOREGROUND_DEBOUNCE_MS = 60_000L
    private const val TIMEOUT_MS = 10_000

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    /**
     * Parses the `announcements.json` payload into typed [RemoteAnnouncement] entries.
     */
    fun parseAnnouncements(rawJson: String): List<RemoteAnnouncement> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val arr = root["announcements"]?.jsonArray ?: return emptyList()
        return arr.mapNotNull { elem ->
            val obj = runCatching { elem.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = obj["id"]?.jsonPrimitive?.content?.trim().orEmpty()
            val title = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty()
            val body = obj["body"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (id.isBlank() || title.isBlank() || body.isBlank()) return@mapNotNull null
            RemoteAnnouncement(
                id = id,
                title = title,
                body = body,
                target = obj["target"] ?: JsonPrimitive("all"),
                actionLabel = obj["actionLabel"]?.jsonPrimitive?.content?.trim().orEmpty(),
                actionUrl = obj["actionUrl"]?.jsonPrimitive?.content?.trim().orEmpty(),
                createdAt = obj["createdAt"]?.jsonPrimitive?.content?.trim().orEmpty()
            )
        }
    }

    /**
     * Checks whether the current user is eligible to receive [announcement].
     * - `target: "all"` (case-insensitive) matches everyone.
     * - `target: ["user@gmail.com", ...]` matches only a verified signed-in email in that list.
     */
    fun isEligible(
        announcement: RemoteAnnouncement,
        signedInEmail: String?,
        isEmailVerified: Boolean
    ): Boolean {
        val normalizedEmail = signedInEmail?.trim()?.lowercase().orEmpty()
        return when (val target = announcement.target) {
            is JsonPrimitive -> {
                val value = target.content.trim().lowercase()
                when {
                    value == "all" -> true
                    value.contains("@") -> isEmailVerified && normalizedEmail.isNotBlank() && normalizedEmail == value
                    else -> false
                }
            }
            is JsonArray -> {
                if (!isEmailVerified || normalizedEmail.isBlank()) return false
                target.any { entry ->
                    runCatching { entry.jsonPrimitive.content.trim().lowercase() }.getOrNull() == normalizedEmail
                }
            }
            else -> false
        }
    }

    /**
     * Builds a ready-to-paste JSON object snippet for `announcements.json`.
     */
    fun buildAnnouncementJsonSnippet(
        title: String,
        body: String,
        targetAll: Boolean,
        targetEmails: List<String>,
        actionLabel: String = "",
        actionUrl: String = "",
        nowInstant: Instant = Instant.now()
    ): String {
        val id = "msg-${nowInstant.epochSecond}"
        val cleanedEmails = targetEmails
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() && it.contains("@") }
            .distinct()

        val targetElement: JsonElement = if (targetAll || cleanedEmails.isEmpty()) {
            JsonPrimitive("all")
        } else {
            buildJsonArray {
                cleanedEmails.forEach { add(JsonPrimitive(it)) }
            }
        }

        val entry = buildJsonObject {
            put("id", id)
            put("title", title.trim())
            put("body", body.trim())
            put("target", targetElement)
            if (actionLabel.isNotBlank()) put("actionLabel", actionLabel.trim())
            if (actionUrl.isNotBlank()) put("actionUrl", actionUrl.trim())
            put("createdAt", nowInstant.toString())
        }
        return json.encodeToString(JsonElement.serializer(), entry)
    }

    /**
     * Fetches `announcements.json` from GitHub, filters unseen eligible items,
     * persists them to Room, displays rich RTL notifications, and marks their IDs as seen.
     */
    suspend fun checkAndDisplay(
        context: Context,
        announcementDao: AnnouncementDao,
        preferencesRepository: PreferencesRepository,
        signedInEmail: String?,
        isEmailVerified: Boolean,
        force: Boolean = false
    ): AnnouncementCheckResult = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        if (!prefs.announcementsEnabled && !force) {
            return@withContext AnnouncementCheckResult(skippedDisabled = true)
        }

        val now = System.currentTimeMillis()
        if (!force && (now - prefs.lastAnnouncementCheckAt) in 0 until FOREGROUND_DEBOUNCE_MS) {
            return@withContext AnnouncementCheckResult(skippedDebounced = true)
        }

        var conn: HttpURLConnection? = null
        try {
            val cacheBustedUrl = "$ANNOUNCEMENTS_URL?t=$now"
            conn = (URL(cacheBustedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
                if (!force && prefs.announcementsEtag.isNotBlank()) {
                    setRequestProperty("If-None-Match", prefs.announcementsEtag)
                }
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
            }

            val code = conn.responseCode
            preferencesRepository.setLastAnnouncementCheckAt(now)

            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return@withContext AnnouncementCheckResult(notModified = true)
            }
            if (code !in 200..299) {
                return@withContext AnnouncementCheckResult(
                    errorMessage = "تعذر جلب رسائل وتيرة (HTTP $code)"
                )
            }

            val newEtag = conn.getHeaderField("ETag")?.trim().orEmpty()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            if (newEtag.isNotBlank()) {
                preferencesRepository.setAnnouncementsEtag(newEtag)
            }

            val allRemote = parseAnnouncements(body)
            val eligible = allRemote.filter {
                isEligible(it, signedInEmail, isEmailVerified)
            }

            val seenIds = prefs.seenAnnouncementIds
            var newCount = 0

            eligible.forEach { item ->
                if (item.id !in seenIds) {
                    announcementDao.upsert(
                        AnnouncementEntity(
                            id = item.id,
                            title = item.title,
                            body = item.body,
                            actionLabel = item.actionLabel,
                            actionUrl = item.actionUrl,
                            createdAt = item.createdAt,
                            receivedAt = System.currentTimeMillis()
                        )
                    )
                    if (prefs.announcementsEnabled) {
                        DeveloperPushManager.showBigTextNotification(
                            context = context,
                            title = item.title,
                            body = item.body,
                            actionLabel = item.actionLabel,
                            actionUrl = item.actionUrl
                        )
                    }
                    preferencesRepository.markAnnouncementSeen(item.id)
                    newCount++
                }
            }

            AnnouncementCheckResult(
                newCount = newCount,
                totalEligible = eligible.size
            )
        } catch (_: Exception) {
            AnnouncementCheckResult(
                errorMessage = "تحقق من الاتصال بالإنترنت وحاول تاني"
            )
        } finally {
            conn?.disconnect()
        }
    }
}
