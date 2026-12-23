package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import io.ktor.utils.io.ByteReadChannel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class ButtonRoutesTest {
    @Test
    fun membersSeeTheLastValidButtonAfterSharingAndEdits() = Store(":memory:").use { store ->
        store.register("alice", null)
        store.register("bob", null)
        val id = UUID.randomUUID().toString()
        val path = "/v1/buttons/$id"
        val fields = """"id":"$id","color":-1,"title":"Hug","actionText":"Send""""
        val original = Json.parseToJsonElement("""{$fields,"notificationText":"Hello"}""").jsonObject
        val shared = Json.parseToJsonElement("""{$fields,"notificationText":"See you soon"}""").jsonObject
        val edited = Json.parseToJsonElement("""{$fields,"notificationText":"I am here"}""").jsonObject
        testApplication {
            application { buttonApi(store, { it }, { _, _ -> PushResult.SENT }) }
            suspend fun save(body: String) = client.put(path) {
                bearerAuth("alice")
                contentType(ContentType.Application.Json)
                setBody(body)
            }

            assertEquals(original, save(original.toString()).button())
            assertEquals(shared, save(shared.toString()).button())
            val joined = client.post("/v1/buttons/join") {
                bearerAuth("bob")
                contentType(ContentType.Application.Json)
                setBody("""{"id":"$id","name":"Hug"}""")
            }
            assertEquals(shared, joined.button())
            assertEquals(edited, save(edited.toString()).button())
            assertEquals(HttpStatusCode.BadRequest, save("""{$fields,"notificationText":""}""").status)
            assertEquals(HttpStatusCode.BadRequest, save("""{$fields,"notificationText":null}""").status)
            assertEquals(edited, client.get(path) { bearerAuth("bob") }.button())
            val list = client.get("/v1/buttons") { bearerAuth("bob") }
            val onlyButton = Json.parseToJsonElement(list.bodyAsText()).jsonArray.single().jsonObject
            assertEquals(edited, onlyButton)
        }
    }

    @Test
    fun registrationAndTokenRotationHaveTheSameBodyLimit() = Store(":memory:").use { store ->
        testApplication {
            application { buttonApi(store, { it }, { _, _ -> PushResult.SENT }) }
            suspend fun register(size: Int) = client.post("/v1/me") {
                bearerAuth("alice")
                contentType(ContentType.Application.Json)
                setBody("{}".padEnd(size))
            }.status

            assertEquals(HttpStatusCode.OK, register(16_512))
            assertEquals(HttpStatusCode.PayloadTooLarge, register(16_513))
            val devices = client.put("/v1/devices") {
                bearerAuth("alice")
                contentType(ContentType.Application.Json)
                setBody("""{"token":"abc"}""".padEnd(16_513))
            }
            assertEquals(HttpStatusCode.PayloadTooLarge, devices.status)
            val streamedJson = client.post("/v1/me") {
                bearerAuth("alice")
                contentType(ContentType.Application.Json)
                setBody(ByteReadChannel("{}".padEnd(16_513).encodeToByteArray()))
            }
            assertEquals(HttpStatusCode.PayloadTooLarge, streamedJson.status)
        }
    }

    @Test
    fun theBodyLimitIsCheckedBeforeDeliveryEvenWhenThePressNeedsNoBody() = Store(":memory:").use { store ->
        val sender = store.register("alice", null)
        val recipient = store.register("bob", null)
        val button = Button(UUID.randomUUID().toString(), -1, "Call", "Send", "Hello")
        store.putButton(sender.userId, button)
        store.joinButton(recipient.userId, button.id, button.title)
        store.connect(sender.userId, recipient)
        store.registerDevice(recipient.userId, "installation")
        val sent = mutableListOf<ButtonPress>()
        testApplication {
            application {
                buttonApi(store, { it }) { _, press ->
                    sent += press
                    PushResult.SENT
                }
            }
            val path = "/v1/buttons/${button.id}/press"
            val oversized = client.post(path) {
                bearerAuth("alice")
                setBody("я".repeat(8_256) + "!")
            }
            suspend fun stream(size: Int) = client.post(path) {
                bearerAuth("alice")
                setBody(ByteReadChannel(ByteArray(size)))
            }.status

            assertEquals(HttpStatusCode.PayloadTooLarge, oversized.status)
            assertEquals(HttpStatusCode.PayloadTooLarge, stream(16_513))
            assertEquals(0, sent.size)
            assertEquals(HttpStatusCode.OK, stream(16_512))
            assertEquals(HttpStatusCode.OK, client.post(path) { bearerAuth("alice") }.status)
            assertEquals(listOf(button, button), sent.map { it.button })
        }
    }

    private suspend fun HttpResponse.button(): JsonObject {
        assertEquals(HttpStatusCode.OK, status)
        return Json.parseToJsonElement(bodyAsText()).jsonObject
    }
}
