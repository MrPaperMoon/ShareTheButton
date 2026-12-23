package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.DeliveryReport
import kotlin.uuid.Uuid

@Inject
@SingleIn(AppScope::class)
class BackendButtonRepository(
    private val api: BackendApiClient,
    private val auth: AuthRepository,
) : ButtonRepository {
    private val snapshot = MutableStateFlow<Pair<String?, List<SharedButton>>>(null to emptyList())
    private val buttonLock = Mutex()

    override val buttons = combine(auth.userIds, snapshot) { uid, cache ->
        if (uid == cache.first) cache.second else emptyList()
    }

    override suspend fun load() = buttonLock.withLock {
        val current = auth.requireUser().id
        val rows = api.call<List<SharedButton>>(current, HttpMethod.Get, "buttons", replaySafe = true)
        snapshot.value = current to rows
    }

    override suspend fun get(id: String): ButtonEntity? {
        val path = buttonPath(id)
        return try {
            val button = api.call<SharedButton>(auth.requireUser().id, HttpMethod.Get, path, replaySafe = true)
            button.toEntity(isOwned = false)
        } catch (error: ApiFailure) {
            if (error.status == 404) null else throw error
        }
    }

    override suspend fun add(button: ButtonEntity) {
        buttonLock.withLock {
            val current = auth.requireUser().id
            val saved = api.call<SharedButton>(
                current,
                HttpMethod.Put,
                buttonPath(button.id),
                Json.encodeToString(button.toButton()),
            )
            remember(current, saved)
        }
    }

    override suspend fun join(buttonId: String, buttonName: String): SharedButton = buttonLock.withLock {
        val current = auth.requireUser().id
        val body = buildJsonObject {
            put("id", buttonId)
            put("name", buttonName)
        }
        val added = invitation {
            api.call<SharedButton>(current, HttpMethod.Post, "buttons/join", body.toString())
        }
        remember(current, added)
        added
    }

    private fun remember(current: String, button: SharedButton) {
        val (uid, previous) = snapshot.value
        val rows = if (uid == current) previous.filterNot { it.id == button.id } else emptyList()
        snapshot.value = current to (rows + button)
    }

    suspend fun press(id: String): DeliveryReport =
        api.call(auth.requireUser().id, HttpMethod.Post, "${buttonPath(id)}/press")

    private fun buttonPath(id: String): String {
        require(Uuid.parseOrNull(id)?.toString() == id) { "Invalid button ID" }
        return "buttons/$id"
    }
}
