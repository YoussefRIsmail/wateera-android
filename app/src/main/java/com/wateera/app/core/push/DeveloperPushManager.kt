package com.wateera.app.core.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.wateera.app.BuildConfig
import com.wateera.app.MainActivity
import com.wateera.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

const val DEVELOPER_ADMIN_EMAIL = "yousefzaky25@gmail.com"
const val CHANNEL_ANNOUNCEMENTS = "wateera_announcements"

/**
 * Pure access-control guard ensuring ONLY verified yousefzaky25@gmail.com
 * can access the Developer Broadcast Console or admin relay calls.
 */
object DeveloperAuthGuard {
    fun isAuthorizedDeveloper(
        isSignedIn: Boolean,
        isEmailVerified: Boolean,
        email: String?
    ): Boolean {
        if (!isSignedIn || !isEmailVerified || email.isNullOrBlank()) return false
        return email.trim().equals(DEVELOPER_ADMIN_EMAIL, ignoreCase = true)
    }
}

@Serializable
data class ConnectedDeviceRecord(
    val email: String,
    val displayName: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val appVersion: String = "",
    val lastSeenAt: Long = 0L
)

@Serializable
data class BroadcastRequest(
    val target: String, // "ALL" or "EMAILS"
    val targetEmails: List<String> = emptyList(),
    val title: String,
    val body: String,
    val actionLabel: String = "",
    val actionUrl: String = ""
)

@Serializable
data class BroadcastResult(
    val sentCount: Int = 0,
    val message: String = ""
)

object DeveloperPushManager {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun ensureAnnouncementChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ANNOUNCEMENTS,
                    "إعلانات وتحديثات وتيرة",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    /**
     * Fires a rich, expandable RTL BigTextStyle notification locally on device (used for preview & received pushes).
     */
    fun showBigTextNotification(
        context: Context,
        title: String,
        body: String,
        actionLabel: String = "",
        actionUrl: String = ""
    ) {
        ensureAnnouncementChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            (System.currentTimeMillis() and 0xFFFF).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ANNOUNCEMENTS)
            .setSmallIcon(R.drawable.ic_tile_quick_add)
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
            .setAutoCancel(true)
            .setContentIntent(pi)

        if (actionLabel.isNotBlank() && com.wateera.app.core.security.SafeIntentHelper.isSafeHttpsUrl(actionUrl)) {
            val actIntent = Intent(Intent.ACTION_VIEW, Uri.parse(actionUrl.trim()))
            val actPi = PendingIntent.getActivity(
                context,
                ((System.currentTimeMillis() + 1) and 0xFFFF).toInt(),
                actIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, actionLabel, actPi)
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify((System.currentTimeMillis() and 0xFFFFFF).toInt(), builder.build())
    }

    suspend fun fetchAdminDevices(idToken: String): Result<List<ConnectedDeviceRecord>> = withContext(Dispatchers.IO) {
        val base = BuildConfig.WATEERA_PUSH_RELAY_URL.trimEnd('/')
        if (base.isBlank()) {
            return@withContext Result.failure(IllegalStateException("أضف WATEERA_PUSH_RELAY_URL في GitHub Secrets بعد نشر الـ Cloudflare Worker."))
        }
        runCatching {
            val conn = (URL("$base/api/admin/devices").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $idToken")
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val code = conn.responseCode
            val text = if (code in 200..299) conn.inputStream.bufferedReader().readText()
            else conn.errorStream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            if (code !in 200..299) error("تعذر جلب الأجهزة (HTTP $code): $text")
            json.decodeFromString<List<ConnectedDeviceRecord>>(text)
        }
    }

    suspend fun sendBroadcast(idToken: String, request: BroadcastRequest): Result<BroadcastResult> = withContext(Dispatchers.IO) {
        val base = BuildConfig.WATEERA_PUSH_RELAY_URL.trimEnd('/')
        if (base.isBlank()) {
            return@withContext Result.failure(IllegalStateException("أضف WATEERA_PUSH_RELAY_URL في GitHub Secrets بعد نشر الـ Cloudflare Worker."))
        }
        runCatching {
            val conn = (URL("$base/api/admin/broadcast").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 10_000
                readTimeout = 15_000
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(json.encodeToString(request))
            }
            val code = conn.responseCode
            val text = if (code in 200..299) conn.inputStream.bufferedReader().readText()
            else conn.errorStream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            if (code !in 200..299) error("فشل الإرسال (HTTP $code): $text")
            json.decodeFromString<BroadcastResult>(text)
        }
    }
}
