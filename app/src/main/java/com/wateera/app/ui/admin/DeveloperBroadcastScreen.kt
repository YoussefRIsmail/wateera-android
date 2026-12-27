package com.wateera.app.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import com.wateera.app.core.push.BroadcastRequest
import com.wateera.app.core.push.ConnectedDeviceRecord
import com.wateera.app.core.push.DEVELOPER_ADMIN_EMAIL
import com.wateera.app.core.push.DeveloperPushManager
import com.wateera.app.ui.components.WateeraCard
import kotlinx.coroutines.launch

/**
 * Hidden Developer Broadcast Console rendered EXCLUSIVELY for verified yousefzaky25@gmail.com.
 */
@Composable
fun DeveloperBroadcastCard(
    idTokenProvider: suspend () -> String?,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targetAll by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("🌱 ساعدنا في نشر وتيرة") }
    var body by remember { mutableStateOf("لو وتيرة فرق في يومك، شاركه مع صحابك عشان الفايدة توصل لكل الناس.\n\nشكراً لدعمك المستمر!") }
    var actionLabel by remember { mutableStateOf("") }
    var actionUrl by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val devices = remember { mutableStateListOf<ConnectedDeviceRecord>() }
    val selectedEmails = remember { mutableStateListOf<String>() }

    WateeraCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("لوحة إشعارات المطور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("متاحة فقط للحساب الموثّق: $DEVELOPER_ADMIN_EMAIL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = targetAll, onClick = { targetAll = true }, label = { Text("كل الأجهزة") })
                FilterChip(selected = !targetAll, onClick = {
                    targetAll = false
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
                }, label = { Text("إيميلات محددة") })
            }

            if (!targetAll) {
                if (devices.isEmpty()) {
                    Text("لا توجد أجهزة متصلة حالياً من الخادم (أو لم يُضبط WATEERA_PUSH_RELAY_URL بعد).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    devices.forEach { d ->
                        val checked = selectedEmails.contains(d.email)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = {
                                if (it) selectedEmails.add(d.email) else selectedEmails.remove(d.email)
                            })
                            Text("${d.displayName.ifBlank { d.email }} (${d.deviceModel})", style = MaterialTheme.typography.bodySmall)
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        DeveloperPushManager.showBigTextNotification(context, title, body, actionLabel, actionUrl)
                        onNotify("تم إرسال معاينة محلية على جهازك ✓")
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("معاينة محلية", maxLines = 1, softWrap = false)
                }
                Button(
                    enabled = !sending && title.isNotBlank() && body.isNotBlank() && (targetAll || selectedEmails.isNotEmpty()),
                    onClick = {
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
                                    targetEmails = if (targetAll) emptyList() else selectedEmails.toList(),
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
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (sending) "جاري الإرسال..." else "إرسال الآن")
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
