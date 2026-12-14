package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.Inject
import io.ktor.http.HttpMethod
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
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
        return api.call(user.id, HttpMethod.Post, "me", body.toString())
    }

    override fun contacts(): Flow<List<Contact>> = flow {
        val current = auth.requireUser().id
        while (auth.currentUser?.id == current) {
            emit(api.call<List<Contact>>(current, HttpMethod.Get, "contacts"))
            delay(15_000)
        }
    }.distinctUntilChanged()

    override suspend fun connect(person: Contact) {
        invitation {
            api.request(HttpMethod.Post, "contacts", Json.encodeToString(person))
        }
    }
}
