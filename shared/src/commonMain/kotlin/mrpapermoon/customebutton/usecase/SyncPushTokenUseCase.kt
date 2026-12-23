package mrpapermoon.customebutton.usecase

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.DeviceRepository
import mrpapermoon.customebutton.repository.PushRepository
import mrpapermoon.customebutton.repository.SessionRepository

@Inject
class SyncPushTokenUseCase(
    private val session: SessionRepository,
    private val push: PushRepository,
    private val devices: DeviceRepository,
    private val contacts: ContactRepository,
) {
    suspend operator fun invoke(notificationsEnabled: Boolean) {
        val account = session.activeAccounts().first() ?: return
        val userId = account.userId
        if (!notificationsEnabled) {
            devices.unregisterDevice(userId)
            return
        }
        if (account.contactId == null) {
            // Upgrade sessions saved before the public recipient ID was persisted.
            session.markRegistered(userId, contacts.myContact().userId)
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
