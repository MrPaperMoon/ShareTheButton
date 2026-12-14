package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.Inject
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mrpapermoon.customebutton.repository.DeviceRepository

@Inject
class BackendDeviceRepository(private val api: BackendApiClient) : DeviceRepository {
    override suspend fun registerDevice(token: String) = send(HttpMethod.Put, token)

    override suspend fun unregisterDevice(token: String) = send(HttpMethod.Delete, token)

    private suspend fun send(method: HttpMethod, token: String) {
        require(token.isNotBlank())
        val body = buildJsonObject { put("token", token) }
        api.request(method, "devices", body.toString())
    }
}
