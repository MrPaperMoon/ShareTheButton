package mrpapermoon.customebutton.repository

interface DeviceRepository {
    /** Replaces this installation's last confirmed token for [userId] in one request. */
    suspend fun registerDevice(userId: String, token: String)

    /** Releases only this installation's registration for [userId]. */
    suspend fun unregisterDevice(userId: String)

    class TokenBelongsToAnotherAccount : IllegalStateException()
}
