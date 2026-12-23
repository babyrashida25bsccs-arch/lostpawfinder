package com.lostpawfinder.app.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Handles Firebase Cloud Messages delivered while the app is running or in the background
 * when Firebase is configured via google-services.json or BuildConfig fields.
 */
class LostPawMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "LostPawFinder Alert"
        val body = message.notification?.body ?: message.data["body"] ?: return
        NotificationHelper(applicationContext).showAlert(
            notificationId = (message.messageId ?: body).hashCode(),
            title = title,
            message = body
        )
    }
}
