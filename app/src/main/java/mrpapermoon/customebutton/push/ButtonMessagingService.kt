package mrpapermoon.customebutton.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import mrpapermoon.customebutton.STBApplication

class ButtonMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        // FCM releases the service after this worker-thread callback. Only read the local session.
        val notifications = STBApplication.graph(this).buttonNotifications
        runBlocking { withTimeoutOrNull(4_000) { notifications.receive(message.data) } }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        enqueuePushTokenSync(this)
    }
}
