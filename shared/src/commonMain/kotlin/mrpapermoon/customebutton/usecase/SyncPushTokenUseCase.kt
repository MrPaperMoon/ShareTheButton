package mrpapermoon.customebutton.usecase

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import mrpapermoon.customebutton.repository.DeviceRepository
import mrpapermoon.customebutton.repository.PushRepository
import mrpapermoon.customebutton.repository.SessionRepository

@Inject
class SyncPushTokenUseCase(
    private val session: SessionRepository,
    private val push: PushRepository,
    private val devices: DeviceRepository,
) {
    /**
     * Synchronize this installation for the active account. Disabled notifications release the
     * registration. Only an ownership conflict requires a new token from the push provider.
     */
    suspend operator fun invoke(notificationsEnabled: Boolean) {
        val userId = session.activeAccounts().first()?.userId ?: return
        if (!notificationsEnabled) {
            devices.unregisterDevice(userId)
            return
        }
        try {
            registerCurrentToken(userId)
        } catch (_: DeviceRepository.TokenBelongsToAnotherAccount) {
            if (session.activeAccounts().first()?.userId != userId) return
            push.deleteToken()
            registerCurrentToken(userId)
        }
    }

    private suspend fun registerCurrentToken(userId: String) {
        val token = push.getToken()
        if (userId == session.activeAccounts().first()?.userId) devices.registerDevice(userId, token)
    }
}
