package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.HttpMethod
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onSubscription
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository

@Inject
@SingleIn(AppScope::class)
class BackendContactRepository(
    private val api: BackendApiClient,
    private val auth: AuthRepository,
) : ContactRepository {
    private val changes = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val contactChanges = changes.onSubscription { emit(Unit) }

    override suspend fun myContact(): Contact {
        val user = auth.requireUser()
        val body = buildJsonObject {
            user.displayName?.trim()?.take(80)?.takeIf(String::isNotEmpty)?.let { put("name", it) }
        }
        return api.call(user.id, HttpMethod.Post, "me", body.toString())
    }

    override suspend fun contacts(): List<Contact> {
        val user = auth.requireUser()
        return api.call(user.id, HttpMethod.Get, "contacts", replaySafe = true)
    }

    override suspend fun connect(person: Contact) {
        invitation {
            api.request(HttpMethod.Post, "contacts", Json.encodeToString(person))
        }
        changes.tryEmit(Unit)
    }
}
