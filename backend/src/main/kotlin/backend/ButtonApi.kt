package backend

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.bearer
import io.ktor.server.auth.principal
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.bodylimit.RequestBodyLimit
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.plugins.statuspages.exception
import io.ktor.server.request.contentLength
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.minutes

private val peerLimit = RateLimitName("network")
private val registrationLimit = RateLimitName("registration")

// Two escaped 4096-character tokens plus the JSON envelope for device rotation.
private const val MAX_REQUEST_BYTES = 16_512L

internal fun Application.buttonApi(store: Store, identity: IdentityVerifier, push: PushSender) {
    install(ContentNegotiation) {
        json()
    }
    install(RequestBodyLimit) {
        bodyLimit { MAX_REQUEST_BYTES }
    }
    install(StatusPages) {
        exception<ApiError> { call, error ->
            error.code?.let { call.response.header("Button-Error", it) }
            call.respond(HttpStatusCode.fromValue(error.status))
        }
        exception<BadRequestException> { call, _ -> call.respond(HttpStatusCode.BadRequest) }
    }
    install(RateLimit) {
        register(peerLimit) {
            rateLimiter(limit = 180, refillPeriod = 1.minutes)
            requestKey { it.request.local.remoteAddress }
        }
        register(registrationLimit) {
            rateLimiter(limit = 40, refillPeriod = 1.minutes)
            requestKey { it.request.local.remoteAddress }
        }
    }
    install(Authentication) {
        bearer("firebase") {
            authenticate { credential ->
                credential.token.takeIf { it.length in 1..8192 }?.let { identity.subject(it) }
            }
        }
    }
    val sendSlots = Semaphore(8)
    routing {
        rateLimit(peerLimit) {
            authenticate("firebase") {
                route("/v1") {
                    rateLimit(registrationLimit) {
                        post("/me") {
                            val request = call.receive<Register>()
                            request.name?.let { validateText(it, 80) }
                            call.respond(db { store.register(call.subject(), request.name) })
                        }
                    }
                    get("/contacts") {
                        call.discardStreamedBody()
                        call.respond(call.asUser(store) { store.contacts(it) })
                    }
                    post("/contacts") {
                        val peer = call.receive<Person>()
                        validateText(peer.userId, 128)
                        validateText(peer.name, 80)
                        call.asUser(store) { store.connect(it, peer) }
                        call.respond(HttpStatusCode.NoContent)
                    }
                    get("/buttons") {
                        call.discardStreamedBody()
                        call.respond(call.asUser(store) { store.buttons(it) })
                    }
                    post("/buttons/join") {
                        val invite = call.receive<JoinButton>()
                        validateText(invite.id, 128)
                        validateText(invite.name, 24)
                        call.respond(call.asUser(store) { store.joinButton(it, invite.id, invite.name) })
                    }
                    route("/buttons/{id}") {
                        get {
                            call.discardStreamedBody()
                            call.respond(call.asUser(store) { store.button(it, call.buttonId()) })
                        }
                        put {
                            val button = call.receive<Button>()
                            if (button.id != call.buttonId() || !uuid.matches(button.id)) throw ApiError(400)
                            validateText(button.title, 24)
                            validateText(button.actionText, 24)
                            validateText(button.notificationText, 200)
                            call.respond(call.asUser(store) { store.putButton(it, button) })
                        }
                        delete {
                            call.discardStreamedBody()
                            call.asUser(store) { store.deleteButton(it, call.buttonId()) }
                            call.respond(HttpStatusCode.NoContent)
                        }
                        post("/press") {
                            call.discardStreamedBody()
                            val report = call.pressButton(store, push, sendSlots)
                            call.respond(report)
                        }
                    }
                    put("/devices") {
                        val device = call.receive<Device>()
                        validateText(device.token, 4096)
                        val packageName = call.devicePackage()
                        call.asUser(store) { store.registerDevice(it, device.token, device.previousToken, packageName) }
                        call.respond(HttpStatusCode.NoContent)
                    }
                    delete("/devices") {
                        val device = call.receive<Device>()
                        validateText(device.token, 4096)
                        call.asUser(store) { store.unregisterDevice(it, device.token) }
                        call.respond(HttpStatusCode.NoContent)
                    }
                }
            }
        }
    }
}

// RequestBodyLimit checks streams without Content-Length only when the handler consumes them.
private suspend fun ApplicationCall.discardStreamedBody() {
    if (request.contentLength() == null) receive<ByteArray>()
}

private suspend fun ApplicationCall.pressButton(
    store: Store,
    push: PushSender,
    sendSlots: Semaphore,
): DeliveryReport {
    val (sender, delivery) = asPerson(store) { person ->
        person to store.preparePush(person.userId, buttonId())
    }
    val press = ButtonPress(sender, delivery.button)
    val results = coroutineScope {
        delivery.devices.map { device ->
            async {
                val result = sendSlots.withPermit { push.send(device, press) }
                if (result == PushResult.UNREGISTERED) {
                    db { store.unregisterDevice(device.userId, device.token) }
                }
                result
            }
        }.awaitAll()
    }
    val accepted = results.count { it == PushResult.SENT }
    return DeliveryReport(accepted, results.size - accepted)
}

private val uuid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

private fun validateText(text: String, max: Int) {
    if (text.isBlank() || text.length > max || text.any { it.isISOControl() }) throw ApiError(400)
}

private fun ApplicationCall.devicePackage(): String {
    val values = request.queryParameters.getAll("packageName") ?: return RELEASE_PACKAGE
    return values.singleOrNull() ?: throw ApiError(400)
}

private fun ApplicationCall.subject(): String = principal<String>() ?: throw ApiError(401)
private fun ApplicationCall.buttonId(): String = parameters["id"] ?: throw ApiError(400)
private suspend fun <T> db(block: () -> T): T = withContext(Dispatchers.IO) { block() }
private suspend fun <T> ApplicationCall.asUser(store: Store, block: (String) -> T): T =
    asPerson(store) { block(it.userId) }

private suspend fun <T> ApplicationCall.asPerson(store: Store, block: (Person) -> T): T {
    val subject = subject()
    return db { block(store.userForSubject(subject)) }
}
