package com.wateera.app.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wateera.app.BuildConfig
import com.wateera.app.core.push.BroadcastRequest
import com.wateera.app.core.push.ConnectedDeviceRecord
import com.wateera.app.core.push.DEVELOPER_ADMIN_EMAIL
import com.wateera.app.core.push.DeveloperPushManager
import com.wateera.app.core.push.GitHubAnnouncementManager
import com.wateera.app.ui.components.WateeraCard
import kotlinx.coroutines.launch

/**
 * Hidden Developer Broadcast Console rendered EXCLUSIVELY for verified yousefzaky25@gmail.com.
 * Supports zero-server GitHub `announcements.json` publishing (default when no relay URL is set)
 * and automatically uses the Cloudflare/FCM relay if `WATEERA_PUSH_RELAY_URL` is configured.
 */
@Composable
fun DeveloperBroadcastCard(
    idTokenProvider: suspend () -> String?,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasRelay = BuildConfig.WATEERA_PUSH_RELAY_URL.isNotBlank()

    var targetAll by remember { mutableStateOf(true) }
    var manualEmails by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("🌱 ساعدنا في نشر وتيرة") }
    var body by remember {
        mutableStateOf(
            "لو وتيرة فرق في يومك، شاركه مع صحابك عشان الفايدة توصل لكل الناس.\n\nشكراً لدعمك المستمر!"
        )
    }
    var actionLabel by remember { mutableStateOf("مشاركة التطبيق") }
    var actionUrl by remember { mutableStateOf("https://github.com/YoussefRIsmail/wateera-android/releases/latest") }
    var sending by remember { mutableStateOf(false) }
    val devices = remember { mutableStateListOf<ConnectedDeviceRecord>() }
    val selectedEmails = remember { mutableStateListOf<String>() }

    val parsedManualEmails = manualEmails
        .split(",", "\n", ";", " ")
        .map { it.trim().lowercase() }
        .filter { it.isNotBlank() && it.contains("@") }
        .distinct()
    val combinedTargetEmails = (selectedEmails.map { it.trim().lowercase() } + parsedManualEmails).distinct()

    WateeraCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        "لوحة إشعارات المطور",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (hasRelay) "وضع الإرسال الفوري عبر الخادم (FCM Relay)"
                        else "وضع GitHub المجاني (announcements.json بدون سيرفر)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "متاحة فقط للحساب الموثّق: $DEVELOPER_ADMIN_EMAIL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = targetAll,
                    onClick = { targetAll = true },
                    label = { Text("كل الأجهزة", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = !targetAll,
                    onClick = {
                        targetAll = false
                        if (hasRelay) {
                            scope.launch {
                                val token = idTokenProvider()
                                if (token.isNullOrBlank()) {
                                    onNotify("سجّل دخول بحساب المطور الأول")
                                    return@launch
                                }
                                DeveloperPushManager.fetchAdminDevices(token)
                                    .onSuccess { list ->
                                        devices.clear()
                                        devices.addAll(list)
                                    }
                                    .onFailure { onNotify(it.message ?: "تعذر جلب الأجهزة") }
                            }
                        }
                    },
                    label = { Text("إيميلات محددة", maxLines = 1, softWrap = false) }
                )
            }

            if (!targetAll) {
                OutlinedTextField(
                    value = manualEmails,
                    onValueChange = { manualEmails = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("اكتب الإيميلات المستهدفة (مفصولة بفاصلة أو سطر)") },
                    placeholder = { Text("user1@gmail.com, user2@gmail.com") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )
                if (hasRelay && devices.isNotEmpty()) {
                    devices.forEach { d ->
                        val checked = selectedEmails.contains(d.email)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedEmails.add(d.email) else selectedEmails.remove(d.email)
                                }
                            )
                            Text(
                                "${d.displayName.ifBlank { d.email }} (${d.deviceModel})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("عنوان الإشعار") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("نص الإشعار (يدعم فقرات متعددة)") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = actionLabel,
                onValueChange = { actionLabel = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("زر إجراء اختياري (مثلاً: شارك التطبيق)") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = actionUrl,
                onValueChange = { actionUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("رابط الزر (اختياري)") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        DeveloperPushManager.showBigTextNotification(context, title, body, actionLabel, actionUrl)
                        onNotify("تم إرسال معاينة محلية على جهازك ✓")
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "معاينة محلية",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    enabled = !sending && title.isNotBlank() && body.isNotBlank() &&
                        (targetAll || combinedTargetEmails.isNotEmpty()),
                    onClick = {
                        if (!hasRelay) {
                            val snippet = GitHubAnnouncementManager.buildAnnouncementJsonSnippet(
                                title = title,
                                body = body,
                                targetAll = targetAll,
                                targetEmails = combinedTargetEmails,
                                actionLabel = actionLabel,
                                actionUrl = actionUrl
                            )
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Wateera Announcement JSON", snippet))
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(GitHubAnnouncementManager.EDIT_ANNOUNCEMENTS_URL)
                                    )
                                )
                            }
                            onNotify("تم نسخ الرسالة بصيغة JSON وفتح GitHub للصق والحفظ ✓")
                            return@Button
                        }

                        sending = true
                        scope.launch {
                            val token = idTokenProvider()
                            if (token.isNullOrBlank()) {
                                sending = false
                                onNotify("سجّل دخول بحساب المطور الأول")
                                return@launch
                            }
                            DeveloperPushManager.sendBroadcast(
                                token,
                                BroadcastRequest(
                                    target = if (targetAll) "ALL" else "EMAILS",
                                    targetEmails = if (targetAll) emptyList() else combinedTargetEmails,
                                    title = title,
                                    body = body,
                                    actionLabel = actionLabel,
                                    actionUrl = actionUrl
                                )
                            ).onSuccess { res ->
                                onNotify(res.message.ifBlank { "تم الإرسال إلى ${res.sentCount} جهاز ✓" })
                            }.onFailure { err ->
                                onNotify(err.message ?: "فشل إرسال الإشعار")
                            }
                            sending = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (sending) "جاري الإرسال..." else "إرسال الآن",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!hasRelay) {
                Text(
                    "عند الضغط على «إرسال الآن» سيتم نسخ كود JSON وفتح ملف announcements.json على GitHub لتلصقه وتضغط Commit مباشرةً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
