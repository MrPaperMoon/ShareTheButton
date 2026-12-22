package backend

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.bodylimit.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.ratelimit.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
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

internal fun Application.buttonApi(store: Store, identity: IdentityVerifier, push: PushSender) {
    install(ContentNegotiation) { json() }
    install(RequestBodyLimit) { bodyLimit { 8_192L } }
    install(StatusPages) {
        exception<ApiError> { call, error -> call.respond(HttpStatusCode.fromValue(error.status)) }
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
                    get("/me/profile") {
                        call.respond(call.asUser(store) { store.profile(it) })
                    }
                    patch("/me/profile") {
                        val patch = call.receive<ProfilePatch>()
                        call.respond(call.asUser(store) { store.updateProfile(it, patch) })
                    }
                    get("/me/notifications") {
                        val before = call.request.queryParameters["before"]?.let { value ->
                            value.toLongOrNull()?.takeIf { it > 0 } ?: throw ApiError(400)
                        }
                        call.respond(call.asUser(store) { store.notifications(it, before) })
                    }
                    get("/contacts") {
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
                            call.asUser(store) { store.deleteButton(it, call.buttonId()) }
                            call.respond(HttpStatusCode.NoContent)
                        }
                        post("/press") {
                            val (sender, delivery) = call.asUser(store) { it to store.preparePush(it, call.buttonId()) }
                            val accepted = coroutineScope {
                                delivery.devices.map { device ->
                                    async {
                                        val result = sendSlots.withPermit { push.send(device.token, delivery.button) }
                                        if (result == PushResult.UNREGISTERED) db {
                                            store.unregisterDevice(device.userId, device.token)
                                        }
                                        device.userId.takeIf { result == PushResult.SENT }
                                    }
                                }.awaitAll().filterNotNull()
                            }
                            if (accepted.isNotEmpty()) db {
                                store.recordNotifications(sender, delivery.button, accepted.toSet())
                            }
                            call.respond(DeliveryReport(accepted.size, delivery.devices.size - accepted.size))
                        }
                    }
                    put("/devices") {
                        val device = call.receive<Device>()
                        validateText(device.token, 4096)
                        call.asUser(store) { store.registerDevice(it, device.token) }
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

private val uuid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

private fun validateText(text: String, max: Int) {
    if (text.isBlank() || text.length > max || text.any { it.isISOControl() }) throw ApiError(400)
}

private fun ApplicationCall.subject(): String = principal<String>() ?: throw ApiError(401)
private fun ApplicationCall.buttonId(): String = parameters["id"] ?: throw ApiError(400)
private suspend fun <T> db(block: () -> T): T = withContext(Dispatchers.IO) { block() }
private suspend fun <T> ApplicationCall.asUser(store: Store, block: (String) -> T): T {
    val subject = subject()
    return db { block(store.userForSubject(subject).userId) }
}
