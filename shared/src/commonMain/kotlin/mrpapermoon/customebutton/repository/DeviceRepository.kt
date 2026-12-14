package mrpapermoon.customebutton.repository

interface DeviceRepository {
    suspend fun registerDevice(token: String)
    suspend fun unregisterDevice(token: String)
}
