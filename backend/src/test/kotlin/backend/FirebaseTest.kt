package backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirebaseTest {
    private val button = Button("example-id", 0, "Есть минутка?", "Ping", "Посмотри на кнопку")

    @Test
    fun usesVerifiedDefaultTenantSubjectAcrossGuestAndGoogleProviders() {
        fun claims(provider: String) = mapOf("firebase" to mapOf("sign_in_provider" to provider))
        assertEquals("verified-uid", acceptedSubject("verified-uid", claims("anonymous")))
        assertEquals("verified-uid", acceptedSubject("verified-uid", claims("google.com")))
        assertNull(acceptedSubject("", claims("google.com")))
        assertNull(acceptedSubject("uid", claims("custom")))
        assertNull(acceptedSubject("uid", mapOf("email" to "test@example.org")))
        val tenant = mapOf("sign_in_provider" to "google.com", "tenant" to "other")
        assertNull(acceptedSubject("uid", mapOf("firebase" to tenant)))
    }

    @Test
    fun onlyPermanentFcmTokenFailureUnregistersAnInstallation() = runBlocking {
        val unregistered = """
            {"error":{"details":[
                {"@type":"type.googleapis.com/google.firebase.fcm.v1.FcmError","errorCode":"UNREGISTERED"}
            ]}}
        """.trimIndent()

        suspend fun outcome(status: HttpStatusCode, body: String): PushResult =
            HttpClient(MockEngine { respond(body, status) }).use { client ->
                FcmSender(client, "demo-button") { "test-credential" }.send("token", button)
            }
        assertEquals(PushResult.UNREGISTERED, outcome(HttpStatusCode.NotFound, unregistered))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.NotFound, "{}"))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.NotFound, "Not Found"))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.NotFound, unregistered.replace("FcmError", "Other")))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.TooManyRequests, unregistered))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.ServiceUnavailable, "{}"))
    }
}
