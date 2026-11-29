package com.bubble.game.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** 🔔 FCM: 토큰이 바뀌면 서버에 다시 알려주고, 앱이 켜져 있을 때 온 알림은 직접 띄움 */
class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        Push.syncAsync(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val n = message.notification ?: return
        Push.show(this, n.title ?: return, n.body ?: "")
    }
}
