package mrpapermoon.customebutton.data.backend

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mrpapermoon.customebutton.repository.DeviceRepository

/**
 * Registers the current installation's token and package together on every sync.
 *
 * @param registrations Last confirmed owner and token. Exclude this store from device backups.
 * @param packageName Android application ID of the installation that obtained the FCM token.
 */
class BackendDeviceRepository(
    private val api: BackendApiClient,
    private val registrations: DataStore<Preferences>,
    packageName: String,
) : DeviceRepository {
    private val registrationPath = "devices?packageName=${packageName.encodeURLParameter()}"
    private val ownerKey = stringPreferencesKey("owner")
    private val tokenKey = stringPreferencesKey("token")
    private val lock = Mutex()

    /**
     * Refresh the package even if [token] has not changed. A failed rotation keeps the last
     * confirmed token for [userId] so the next attempt can replace it.
     *
     * @throws DeviceRepository.TokenBelongsToAnotherAccount if another account owns [token].
     */
    override suspend fun registerDevice(userId: String, token: String) {
        require(token.isNotBlank())
        lock.withLock {
            val saved = registrations.data.first()
            val sameOwner = saved[ownerKey] == userId
            if (!sameOwner && saved[tokenKey] == token) {
                throw DeviceRepository.TokenBelongsToAnotherAccount()
            }
            val previous = saved[tokenKey]?.takeIf { sameOwner && it != token }
            registerToken(userId, token, previous)
            registrations.edit {
                it[ownerKey] = userId
                it[tokenKey] = token
            }
        }
    }

    override suspend fun unregisterDevice(userId: String) {
        lock.withLock {
            val saved = registrations.data.first()
            if (saved[ownerKey] != userId) return
            val token = saved[tokenKey] ?: return
            val body = buildJsonObject { put("token", token) }
            api.request(HttpMethod.Delete, "devices", body.toString(), userId)
            registrations.edit { it.clear() }
        }
    }

    private suspend fun registerToken(userId: String, token: String, previous: String?) {
        val body = buildJsonObject {
            put("token", token)
            if (previous != null) put("previousToken", previous)
        }
        try {
            api.request(HttpMethod.Put, registrationPath, body.toString(), userId)
        } catch (failure: ApiFailure) {
            // The server may have accepted a registration before the local record was saved.
            if (failure.status == 409 && failure.code == "device_token_in_use") {
                throw DeviceRepository.TokenBelongsToAnotherAccount()
            }
            throw failure
        }
    }
}
