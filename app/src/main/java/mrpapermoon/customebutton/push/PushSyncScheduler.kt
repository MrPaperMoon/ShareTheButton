package mrpapermoon.customebutton.push

import android.content.Context
import androidx.work.ExistingWorkPolicy
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.repository.SessionRepository

@Inject
@SingleIn(AppScope::class)
class PushSyncScheduler(
    private val context: Context,
    private val session: SessionRepository,
) {

    init {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            session.activeUserIds().collect { uid ->
                if (uid != null) {
                    enqueuePushTokenSync(context, ExistingWorkPolicy.KEEP)
                }
            }
        }
    }
}
