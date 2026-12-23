package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.Inject
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository

@Inject
class BackendContactRepository(
    private val api: BackendApiClient,
    private val auth: AuthRepository,
) : ContactRepository {
    override suspend fun myContact(): Contact {
        val user = auth.requireUser()
        val body = buildJsonObject {
            user.displayName?.trim()?.take(80)?.takeIf(String::isNotEmpty)?.let { put("name", it) }
        }
        // The server returns the existing contact on repeated registration of this Firebase user.
        return api.call(user.id, HttpMethod.Post, "me", body.toString(), replaySafe = true)
    }

    override suspend fun contacts(): List<Contact> {
        val user = auth.requireUser()
        return api.call(user.id, HttpMethod.Get, "contacts", replaySafe = true)
    }

    override suspend fun connect(person: Contact) {
        invitation {
            api.request(HttpMethod.Post, "contacts", Json.encodeToString(person))
        }
    }
}
