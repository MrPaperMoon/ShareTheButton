package mrpapermoon.customebutton.push

import android.content.Context
import androidx.work.ExistingWorkPolicy
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.repository.SessionRepository

@Inject
@SingleIn(AppScope::class)
class PushSyncScheduler(
    private val context: Context,
    private val session: SessionRepository,
    private val notifications: ButtonNotifications,
) {
    private var lastEnabled = notifications.enabled

    /** Also runs after returning from the system notification settings. */
    fun onResume() {
        val enabled = notifications.enabled
        if (lastEnabled != enabled) {
            lastEnabled = enabled
            enqueuePushTokenSync(context)
        }
    }

    init {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            var first = true
            var previous: String? = null
            session.activeAccounts().collect { account ->
                notifications.clearOtherAccounts(account?.contactId)
                if (account != null && previous != account.userId) {
                    val policy = if (first) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE
                    enqueuePushTokenSync(context, policy)
                }
                previous = account?.userId
                first = false
            }
        }
    }
}
