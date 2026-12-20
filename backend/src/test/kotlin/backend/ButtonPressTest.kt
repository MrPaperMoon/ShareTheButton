package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ButtonPressTest {
    @Test
    fun pressingMemberIsTheSenderAndEveryDeviceGetsTheRightRecipient() = Store(":memory:").use { store ->
        val owner = store.register("owner", "Alice")
        val sender = store.register("sender", "Bob")
        val peer = store.register("peer", "Carol")
        val outsider = store.register("outsider", "Dave")
        val button = Button(UUID.randomUUID().toString(), -1, "Hug", "Send", "Thinking of you 💜")
        store.putButton(owner.userId, button)
        store.joinButton(sender.userId, button.id, button.title)
        store.joinButton(peer.userId, button.id, button.title)
        store.connect(sender.userId, owner)
        store.connect(sender.userId, peer)
        store.connect(sender.userId, outsider)
        store.registerDevice(owner.userId, "first")
        store.registerDevice(owner.userId, "second")
        store.registerDevice(peer.userId, "expired")
        store.registerDevice(peer.userId, "temporary")
        store.registerDevice(sender.userId, "self")
        store.registerDevice(outsider.userId, "not-a-member")
        val sent = ConcurrentHashMap<String, ButtonPress>()

        testApplication {
            application {
                buttonApi(store, { it }) { token, press ->
                    sent[token] = press
                    when (token) {
                        "expired" -> PushResult.UNREGISTERED
                        "temporary" -> PushResult.FAILED
                        else -> PushResult.SENT
                    }
                }
            }
            suspend fun tap(subject: String) = client.post("/v1/buttons/${button.id}/press") {
                bearerAuth(subject)
                setBody("""{"senderId":"fake","senderName":"Impostor","notificationText":"fake"}""")
            }
            assertEquals(HttpStatusCode.NotFound, tap("outsider").status)
            val response = tap("sender")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(DeliveryReport(2, 2), Json.decodeFromString<DeliveryReport>(response.bodyAsText()))
            assertEquals(setOf("first", "second", "expired", "temporary"), sent.keys)
            val id = UUID.fromString(sent.getValue("first").id).toString()
            val expected = ButtonPress(id, sender, owner.userId, button)
            assertEquals(expected, sent["first"])
            assertEquals(expected, sent["second"])
            assertEquals(expected.copy(recipientId = peer.userId), sent["temporary"])
            assertEquals(sent["temporary"], sent["expired"])
            sent.clear()
            assertEquals(HttpStatusCode.OK, tap("sender").status)
            assertEquals(setOf("first", "second", "temporary"), sent.keys)
            assertNotEquals(id, sent.getValue("first").id)
        }
    }
}
