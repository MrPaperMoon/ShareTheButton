package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ButtonPressTest {
    @Test
    fun repeatedPressesOfTheSameButtonInOneMillisecondHaveDistinctIds() {
        val sender = Person(UUID.randomUUID().toString(), "Alice")
        val button = Button(UUID.randomUUID().toString(), -1, "Hug", "Send", "Hello")
        val first = ButtonPress(sender, button, sentAt = 1_797_000_000_123L)
        val second = ButtonPress(sender, button, sentAt = first.sentAt)
        assertNotEquals(first.id, second.id)
    }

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
        val sent = ConcurrentHashMap<PushDevice, ButtonPress>()
        val first = PushDevice(owner.userId, "first", "mrpapermoon.customebutton")
        val second = PushDevice(owner.userId, "second", "mrpapermoon.customebutton.debug")
        val expired = PushDevice(peer.userId, "expired", "mrpapermoon.customebutton")
        val temporary = PushDevice(peer.userId, "temporary", "mrpapermoon.customebutton")

        testApplication {
            application {
                buttonApi(store, { it }) { device, press ->
                    sent[device] = press
                    when (device.token) {
                        "expired" -> PushResult.UNREGISTERED
                        "temporary" -> PushResult.FAILED
                        else -> PushResult.SENT
                    }
                }
            }
            suspend fun updatePackage(query: String) = client.put("/v1/devices?$query") {
                bearerAuth("owner")
                contentType(ContentType.Application.Json)
                setBody(Json.encodeToString(Device("second")))
            }.status
            val debug = "packageName=${second.packageName}"
            assertEquals(HttpStatusCode.NoContent, updatePackage(debug))
            assertEquals(HttpStatusCode.BadRequest, updatePackage("packageName=other.app"))
            assertEquals(HttpStatusCode.BadRequest, updatePackage("$debug&packageName=${first.packageName}"))

            suspend fun tap(subject: String) = client.post("/v1/buttons/${button.id}/press") {
                bearerAuth(subject)
                setBody("""{"senderId":"fake","senderName":"Impostor","notificationText":"fake"}""")
            }
            assertEquals(HttpStatusCode.NotFound, tap("outsider").status)
            val before = System.currentTimeMillis()
            val response = tap("sender")
            val after = System.currentTimeMillis()
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(DeliveryReport(2, 2), Json.decodeFromString<DeliveryReport>(response.bodyAsText()))
            assertEquals(setOf(first, second, expired, temporary), sent.keys)
            val press = sent.getValue(first)
            val id = UUID.fromString(press.id)
            assertEquals(press.id, id.toString())
            assertEquals(8, id.version())
            assertEquals(2, id.variant())
            assertEquals(sender, press.sender)
            assertEquals(button, press.button)
            assertTrue(press.sentAt in before..after)
            sent.values.forEach { assertSame(press, it) }
            sent.clear()
            assertEquals(HttpStatusCode.OK, tap("sender").status)
            assertEquals(setOf(first, second, temporary), sent.keys)
            assertNotEquals(press.id, sent.getValue(first).id)
        }
    }
}
