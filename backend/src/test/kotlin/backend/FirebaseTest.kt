package backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirebaseTest {
    private val button = Button("button-id", -142, "Есть минутка?", "Ping", "Посмотри на кнопку 💜", "heart")
    private val press = ButtonPress(Person("sender-id", "Алиса"), button, sentAt = 1_797_000_000_123L)
    private val device = PushDevice("recipient-id", "installation")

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
    fun sendsOneHighPriorityDataMessageWithPublicSenderAndButtonSnapshot() = runBlocking {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("https://fcm.googleapis.com/v1/projects/demo-button/messages:send", request.url.toString())
            assertEquals("Bearer test-credential", request.headers[HttpHeaders.Authorization])
            val message = Json.parseToJsonElement((request.body as TextContent).text)
                .jsonObject.getValue("message").jsonObject
            assertEquals("installation", message.getValue("token").jsonPrimitive.content)
            assertFalse("notification" in message)
            val android = message.getValue("android").jsonObject
            assertEquals("HIGH", android.getValue("priority").jsonPrimitive.content)
            assertEquals("0s", android.getValue("ttl").jsonPrimitive.content)
            assertEquals("mrpapermoon.customebutton", android.getValue("restricted_package_name").jsonPrimitive.content)
            val data = message.getValue("data").jsonObject
            assertTrue(data.values.all { it.jsonPrimitive.isString })
            assertEquals(
                mapOf(
                    "type" to "button_press",
                    "pressId" to press.id,
                    "sentAt" to "1797000000123",
                    "icon" to "heart",
                    "senderId" to press.sender.userId,
                    "senderName" to press.sender.name,
                    "recipientId" to device.userId,
                    "buttonId" to button.id,
                    "title" to button.title,
                    "notificationText" to button.notificationText,
                    "color" to button.color.toString(),
                ),
                data.mapValues { it.value.jsonPrimitive.content },
            )
            respond("""{"name":"projects/demo-button/messages/message-id"}""")
        }
        HttpClient(engine).use { client ->
            val sender = FcmSender(client, "demo-button") { "test-credential" }
            assertEquals(PushResult.SENT, sender.send(device, press))
        }
    }

    @Test
    fun onlyPermanentFcmTokenFailureUnregistersAnInstallation() = runBlocking {
        val unregistered = """
            {"error":{"details":[{
                "@type":"type.googleapis.com/google.firebase.fcm.v1.FcmError",
                "errorCode":"UNREGISTERED"
            }]}}
        """.trimIndent()
        suspend fun outcome(status: HttpStatusCode, body: String): PushResult =
            HttpClient(MockEngine { respond(body, status) }).use { client ->
                FcmSender(client, "demo-button") { "test-credential" }.send(device, press)
            }
        assertEquals(PushResult.UNREGISTERED, outcome(HttpStatusCode.NotFound, unregistered))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.NotFound, "{}"))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.NotFound, "Not Found"))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.NotFound, unregistered.replace("FcmError", "Other")))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.TooManyRequests, unregistered))
        assertEquals(PushResult.FAILED, outcome(HttpStatusCode.ServiceUnavailable, "{}"))
    }
}
