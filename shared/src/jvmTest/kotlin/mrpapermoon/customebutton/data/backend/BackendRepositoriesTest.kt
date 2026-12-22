package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.FakeAuth
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.DeliveryReport
import mrpapermoon.customebutton.repository.ProfilePatch
import mrpapermoon.customebutton.repository.PushRepository
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.usecase.SignInUseCase
import mrpapermoon.customebutton.usecase.SyncPushTokenUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackendRepositoriesTest {
    private val config = BackendConfig("https://example.test")
    private val auth = FakeAuth()
    private val button = SharedButton("123e4567-e89b-42d3-a456-426614174000", -1, "Hello", "Tap", "Hi")
    private val profile = Contact("public-id", "Alice")

    @Test
    fun failedRegistrationReusesAuthAndPublishesOnlyConfirmedAccount() = runTest {
        val session = FakeSession()
        var attempts = 0
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/v1/me", request.url.encodedPath)
            val userId = if (attempts < 2) "guest" else "google"
            assertEquals("Bearer test-$userId", request.headers[HttpHeaders.Authorization])
            if (++attempts == 1) respond("", HttpStatusCode.ServiceUnavailable)
            else respond(Json.encodeToString(profile))
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val signIn = SignInUseCase(auth, BackendContactRepository(api, auth), session)
            assertFailsWith<ApiFailure> { signIn.enterAsGuest() }
            assertNull(session.uid.value)
            signIn.enterAsGuest()
            assertEquals("guest", session.uid.value)
            assertEquals(1, auth.anonymousAttempts)
            signIn.enterWithGoogle("id-token")
            assertEquals("google", session.uid.value)
            assertEquals(3, attempts)
        }
    }

    @Test
    fun notificationsUseTheSignedInAccountAndExclusiveCursor() = runTest {
        val uid = auth.signInAnonymously().id
        val cursors = mutableListOf<String?>()
        val engine = MockEngine { request ->
            assertEquals("Bearer test-guest", request.headers[HttpHeaders.Authorization])
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/v1/me/notifications", request.url.encodedPath)
            val before = request.url.parameters["before"]
            cursors += before
            if (before == null) respond(
                """{"items":[{"id":7,"incoming":true,"peerName":"Sam","title":"Hi","message":"👋","sentAtMillis":123}],"nextBefore":7}"""
            ) else respond("""{"items":[]}""")
        }
        HttpClient(engine).use { client ->
            val repository = BackendNotificationHistoryRepository(BackendApiClient(config, auth, client))
            val first = repository.load(uid, null)
            assertEquals(7L, first.nextBefore)
            assertEquals("👋", first.items.single().message)
            assertTrue(first.items.single().incoming)
            val last = repository.load(uid, first.nextBefore)
            assertTrue(last.items.isEmpty())
            assertNull(last.nextBefore)
            assertFailsWith<IllegalStateException> { repository.load("someone-else", null) }
            assertEquals(listOf(null, "7"), cursors)
        }
    }

    @Test
    fun profileUsesAuthenticatedAccountAndSendsOnlyEditedFields() = runTest {
        val uid = auth.signInAnonymously().id
        val json = """
            {"name":"Sam","status":"","avatar":{"background":-1,"foreground":-2,"text":"☀"},"setupCompleted":true}
        """.trimIndent()
        val changes = mutableListOf<String>()
        val engine = MockEngine { request ->
            assertEquals("Bearer test-guest", request.headers[HttpHeaders.Authorization])
            assertEquals("/v1/me/profile", request.url.encodedPath)
            if (request.method == HttpMethod.Patch) changes += (request.body as TextContent).text
            else assertEquals(HttpMethod.Get, request.method)
            respond(json)
        }
        HttpClient(engine).use { client ->
            val repository = BackendProfileRepository(BackendApiClient(config, auth, client))
            val profile = repository.load(uid)
            assertTrue(profile.setupCompleted)
            assertEquals("☀", profile.avatar.text)
            assertEquals(profile, repository.update(uid, ProfilePatch(skip = true)))
            repository.update(uid, ProfilePatch(status = ""))
            auth.signOut()
            assertFailsWith<IllegalStateException> { repository.update(uid, ProfilePatch(name = "other")) }
            assertEquals(listOf("""{"skip":true}""", """{"status":""}"""), changes)
        }
    }

    @Test
    fun syncRequiresStableRegisteredSessionAndUsesCurrentToken() = runTest {
        val session = FakeSession()
        val push = object : PushRepository {
            var reads = 0
            override suspend fun getToken(): String {
                if (++reads == 1) session.uid.value = null
                return "token-$reads"
            }
            override suspend fun deleteToken() = Unit
        }
        val calls = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            assertEquals("/v1/devices", request.url.encodedPath)
            assertEquals("Bearer test-guest", request.headers[HttpHeaders.Authorization])
            assertEquals("""{"token":"token-2"}""", (request.body as TextContent).text)
            calls += request.method
            respond("", HttpStatusCode.NoContent)
        }
        HttpClient(engine).use { client ->
            val devices = BackendDeviceRepository(BackendApiClient(config, auth, client))
            val sync = SyncPushTokenUseCase(session, push, devices)
            sync()
            assertEquals(0, push.reads)
            session.markRegistered(auth.signInAnonymously().id)
            sync()
            assertTrue(calls.isEmpty())
            session.markRegistered("guest")
            sync()
            devices.unregisterDevice("token-2")
            assertEquals(listOf(HttpMethod.Put, HttpMethod.Delete), calls)
        }
    }

    @Test
    fun buttonsAndContactsUseAuthenticatedRoutesAndCacheIsScopedToAccount() = runTest {
        auth.signInAnonymously()
        val card = Json.encodeToString(button)
        val engine = MockEngine { request ->
            assertEquals("Bearer test-guest", request.headers[HttpHeaders.Authorization])
            when (request.method.value + " " + request.url.encodedPath) {
                "GET /v1/buttons" -> respond("[]")
                "GET /v1/buttons/${button.id}" -> respond(card)
                "PUT /v1/buttons/${button.id}" -> {
                    assertEquals(card, (request.body as TextContent).text)
                    respond(card)
                }
                "POST /v1/buttons/join" -> {
                    assertEquals("""{"id":"${button.id}","name":"Hello"}""", (request.body as TextContent).text)
                    respond(card)
                }
                "POST /v1/buttons/${button.id}/press" -> respond("""{"accepted":1,"failed":0}""")
                "POST /v1/contacts" -> {
                    assertEquals(Json.encodeToString(profile), (request.body as TextContent).text)
                    respond("", HttpStatusCode.NoContent)
                }
                "GET /v1/contacts" -> respond(Json.encodeToString(listOf(profile)))
                else -> error("Unexpected route")
            }
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val buttons = BackendButtonRepository(api, auth)
            val contacts = BackendContactRepository(api, auth)
            buttons.load()
            assertTrue(buttons.buttons.first().isEmpty())
            buttons.add(button.toEntity())
            assertEquals(listOf(button), buttons.buttons.first())
            assertEquals(button, buttons.get(button.id)?.toButton())
            assertEquals(button, buttons.join(button.id, button.title))
            assertEquals(listOf(button), buttons.buttons.first())
            assertEquals(DeliveryReport(1, 0), buttons.press(button.id))
            contacts.connect(profile)
            assertEquals(listOf(profile), contacts.contacts())
            auth.signInWithGoogle("different-account")
            assertTrue(buttons.buttons.first().isEmpty())
        }
    }

    @Test
    fun invalidInvitationsAndLateAccountResponsesDoNotUpdateCache() = runTest {
        auth.signInAnonymously()
        val engine = MockEngine { request ->
            if (request.method == HttpMethod.Post) {
                respond("", HttpStatusCode.NotFound)
            } else {
                auth.signOut()
                respond(Json.encodeToString(listOf(button)))
            }
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val buttons = BackendButtonRepository(api, auth)
            val contacts = BackendContactRepository(api, auth)
            assertFailsWith<IllegalArgumentException> { buttons.join(button.id, "wrong") }
            assertFailsWith<IllegalArgumentException> { contacts.connect(profile) }
            assertFailsWith<IllegalStateException> { buttons.load() }
            auth.signInAnonymously()
            assertTrue(buttons.buttons.first().isEmpty())
        }
    }

    private class FakeSession : SessionRepository {
        val uid = MutableStateFlow<String?>(null)
        override fun activeUserIds() = uid
        override suspend fun markRegistered(userId: String) {
            uid.value = userId
        }
    }
}
