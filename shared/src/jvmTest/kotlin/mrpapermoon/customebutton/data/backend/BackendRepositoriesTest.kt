package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.FakeAuth
import mrpapermoon.customebutton.data.MemoryPreferences
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.DeliveryReport
import mrpapermoon.customebutton.repository.PushRepository
import mrpapermoon.customebutton.repository.RegisteredAccount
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
    private val packageName = "mrpapermoon.customebutton.debug"
    private val auth = FakeAuth()
    private val button = SharedButton("123e4567-e89b-42d3-a456-426614174000", -1, "Hello", "Tap", "Hi")
    private val profile = Contact("public-id", "Alice")

    @Test
    fun includesTheServerCodeButNotTheResponseBodyInDiagnostics() = runTest {
        auth.signInAnonymously()
        val engine = MockEngine {
            respond("private body", HttpStatusCode.Conflict, headersOf("Button-Error", "device_token_in_use"))
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val error = assertFailsWith<ApiFailure> { BackendContactRepository(api, auth).contacts() }
            assertEquals("API returned HTTP 409 (device_token_in_use)", error.message)
        }
    }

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
            assertNull(session.account.value)
            signIn.enterAsGuest()
            assertEquals(RegisteredAccount("guest", profile.userId), session.account.value)
            assertEquals(1, auth.anonymousAttempts)
            signIn.enterWithGoogle("id-token")
            assertEquals(RegisteredAccount("google", profile.userId), session.account.value)
            assertEquals(3, attempts)
        }
    }

    @Test
    fun syncRequiresStableRegisteredSessionAndUsesCurrentToken() = runTest {
        val session = FakeSession()
        val push = object : PushRepository {
            var reads = 0
            override suspend fun getToken(): String {
                if (++reads == 1) session.account.value = null
                return "token-$reads"
            }
            override suspend fun deleteToken() = Unit
        }
        val calls = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            val query = if (request.method == HttpMethod.Put) "?packageName=$packageName" else ""
            assertEquals("${config.origin}/v1/devices$query", request.url.toString())
            assertEquals("Bearer test-guest", request.headers[HttpHeaders.Authorization])
            assertEquals("""{"token":"token-2"}""", (request.body as TextContent).text)
            calls += request.method
            respond("", HttpStatusCode.NoContent)
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val devices = BackendDeviceRepository(api, MemoryPreferences(), packageName)
            val sync = SyncPushTokenUseCase(session, push, devices, BackendContactRepository(api, auth))
            sync(notificationsEnabled = true)
            assertEquals(0, push.reads)
            session.markRegistered(auth.signInAnonymously().id, profile.userId)
            sync(notificationsEnabled = true)
            assertTrue(calls.isEmpty())
            session.markRegistered("guest", profile.userId)
            sync(notificationsEnabled = true)
            sync(notificationsEnabled = false)
            assertEquals(listOf(HttpMethod.Put, HttpMethod.Delete), calls)
        }
    }

    @Test
    fun tokenRotationRetriesWithTheLastConfirmedTokenAndOnlyUnregistersOnce() = runTest {
        val saved = MemoryPreferences()
        val uid = auth.signInAnonymously().id
        val requests = mutableListOf<String>()
        val engine = MockEngine { request ->
            requests += "${request.method.value} ${(request.body as TextContent).text}"
            if (requests.size == 2) respond("", HttpStatusCode.ServiceUnavailable)
            else respond("", HttpStatusCode.NoContent)
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            BackendDeviceRepository(api, saved, packageName).registerDevice(uid, "first")
            val devices = BackendDeviceRepository(api, saved, packageName)
            assertFailsWith<ApiFailure> { devices.registerDevice(uid, "lost") }
            devices.registerDevice(uid, "latest")
            devices.unregisterDevice("other")
            devices.unregisterDevice(uid)
            devices.unregisterDevice(uid)
            assertEquals(
                listOf(
                    """PUT {"token":"first"}""",
                    """PUT {"token":"lost","previousToken":"first"}""",
                    """PUT {"token":"latest","previousToken":"first"}""",
                    """DELETE {"token":"latest"}""",
                ),
                requests,
            )
        }
    }

    @Test
    fun freshInstallRecoversFromTokenOwnershipConflictButDoesNotRotateAtTheDeviceLimit() = runTest {
        val session = FakeSession()
        session.markRegistered(auth.signInAnonymously().id, profile.userId)
        val push = object : PushRepository {
            var deletions = 0
            override suspend fun getToken() = "token-$deletions"
            override suspend fun deleteToken() { deletions++ }
        }
        val requests = mutableListOf<String>()
        val engine = MockEngine { request ->
            requests += (request.body as TextContent).text
            when (requests.size) {
                1 -> respond("", HttpStatusCode.Conflict, headersOf("Button-Error", "device_token_in_use"))
                2 -> respond("", HttpStatusCode.NoContent)
                else -> respond("", HttpStatusCode.Conflict)
            }
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val devices = BackendDeviceRepository(api, MemoryPreferences(), packageName)
            val sync = SyncPushTokenUseCase(session, push, devices, BackendContactRepository(api, auth))
            sync(notificationsEnabled = true)
            assertFailsWith<ApiFailure> { sync(notificationsEnabled = true) }
            assertEquals(1, push.deletions)
            assertEquals(
                listOf("""{"token":"token-0"}""", """{"token":"token-1"}""", """{"token":"token-1"}"""),
                requests,
            )
        }
    }

    @Test
    fun upgradesLegacySessionsAndObtainsAFreshTokenWhenTheAccountChanges() = runTest {
        val session = FakeSession()
        val push = object : PushRepository {
            var token = "guest-token"
            override suspend fun getToken() = token
            override suspend fun deleteToken() {
                token = "google-token"
            }
        }
        val requests = mutableListOf<String>()
        val engine = MockEngine { request ->
            val bearer = request.headers[HttpHeaders.Authorization]
            requests += "$bearer ${request.url.encodedPath} ${(request.body as TextContent).text}"
            if (request.url.encodedPath == "/v1/me") respond(Json.encodeToString(profile))
            else respond("", HttpStatusCode.NoContent)
        }
        HttpClient(engine).use { client ->
            val api = BackendApiClient(config, auth, client)
            val devices = BackendDeviceRepository(api, MemoryPreferences(), packageName)
            val sync = SyncPushTokenUseCase(session, push, devices, BackendContactRepository(api, auth))
            session.account.value = RegisteredAccount(auth.signInAnonymously().id)
            sync(notificationsEnabled = false)
            assertTrue(requests.isEmpty())
            sync(notificationsEnabled = true)
            assertEquals(profile.userId, session.account.value?.contactId)
            session.markRegistered(auth.signInWithGoogle("token").id, "different")
            sync(notificationsEnabled = true)
            assertEquals(
                listOf(
                    """Bearer test-guest /v1/me {}""",
                    """Bearer test-guest /v1/devices {"token":"guest-token"}""",
                    """Bearer test-google /v1/devices {"token":"google-token"}""",
                ),
                requests,
            )
        }
    }

    @Test
    fun buttonsAndContactsUseAuthenticatedRoutesAndCacheIsScopedToAccount() = runTest {
        auth.signInAnonymously()
        val card = Json.encodeToString(button)
        assertTrue("\"icon\"" !in card)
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
        val account = MutableStateFlow<RegisteredAccount?>(null)
        override fun activeAccounts() = account
        override suspend fun markRegistered(userId: String, contactId: String) {
            account.value = RegisteredAccount(userId, contactId)
        }
    }
}
