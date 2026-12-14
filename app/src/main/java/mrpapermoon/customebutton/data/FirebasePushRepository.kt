package mrpapermoon.customebutton.data

import com.google.firebase.messaging.FirebaseMessaging
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.tasks.await
import mrpapermoon.customebutton.repository.PushRepository

// The server sends to registration tokens, not Firebase installation IDs.
@Suppress("DEPRECATION")
@Inject
class FirebasePushRepository(private val messaging: FirebaseMessaging) : PushRepository {
    override suspend fun getToken(): String = messaging.token.await()

    override suspend fun deleteToken() {
        messaging.deleteToken().await()
    }
}
