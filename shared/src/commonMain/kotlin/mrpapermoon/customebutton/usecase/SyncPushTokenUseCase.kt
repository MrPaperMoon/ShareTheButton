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
    suspend operator fun invoke() {
        val userId = session.activeUserIds().first() ?: return
        val token = push.getToken()
        if (userId == session.activeUserIds().first()) {
            devices.registerDevice(token)
        }
    }
}
