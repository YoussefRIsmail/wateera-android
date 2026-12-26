package com.wateera.app.core.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives Firebase Cloud Messaging broadcasts when google-services.json is configured
 * and renders expandable RTL BigTextStyle notifications on user devices.
 */
class WateeraMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.data["title"]
            ?.takeIf { it.isNotBlank() }
            ?: message.notification?.title
            ?: "وَتيرة"
        val body = message.data["body"]
            ?.takeIf { it.isNotBlank() }
            ?: message.notification?.body
            ?: return
        val actionLabel = message.data["actionLabel"].orEmpty()
        val actionUrl = message.data["actionUrl"].orEmpty()

        DeveloperPushManager.showBigTextNotification(
            context = applicationContext,
            title = title,
            body = body,
            actionLabel = actionLabel,
            actionUrl = actionUrl
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }
}
