package mrpapermoon.customebutton.push

import com.google.firebase.messaging.FirebaseMessagingService

class ButtonMessagingService : FirebaseMessagingService() {
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        enqueuePushTokenSync(this)
    }
}
