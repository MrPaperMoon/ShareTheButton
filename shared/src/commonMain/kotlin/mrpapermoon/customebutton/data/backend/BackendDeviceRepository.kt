package mrpapermoon.customebutton.data.backend

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mrpapermoon.customebutton.repository.DeviceRepository

/** The registration belongs to this installation. The local store must be excluded from backup. */
class BackendDeviceRepository(
    private val api: BackendApiClient,
    private val registrations: DataStore<Preferences>,
) : DeviceRepository {
    private val ownerKey = stringPreferencesKey("owner")
    private val tokenKey = stringPreferencesKey("token")
    private val lock = Mutex()

    override suspend fun registerDevice(userId: String, token: String) = lock.withLock {
        require(token.isNotBlank())
        val saved = registrations.data.first()
        val previous = saved[tokenKey]
        if (previous == token && saved[ownerKey] != userId) throw DeviceRepository.TokenBelongsToAnotherAccount()
        val body = buildJsonObject {
            put("token", token)
            if (previous != null && previous != token && saved[ownerKey] == userId) put("previousToken", previous)
        }
        try {
            api.request(HttpMethod.Put, "devices", body.toString(), userId)
        } catch (failure: ApiFailure) {
            // Older installations can have a server registration without a local record.
            if (failure.status == 409 && failure.code == "device_token_in_use") {
                throw DeviceRepository.TokenBelongsToAnotherAccount()
            }
            throw failure
        }
        registrations.edit {
            it[ownerKey] = userId
            it[tokenKey] = token
        }
        Unit
    }

    override suspend fun unregisterDevice(userId: String) = lock.withLock {
        val saved = registrations.data.first()
        val token = saved[tokenKey]?.takeIf { saved[ownerKey] == userId } ?: return@withLock
        val body = buildJsonObject { put("token", token) }
        api.request(HttpMethod.Delete, "devices", body.toString(), userId)
        registrations.edit { it.clear() }
        Unit
    }
}
