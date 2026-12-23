package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationHistoryTest {
    private val button = Button(UUID.randomUUID().toString(), -1, "Hug", "Send", "Thinking of you 💜")

    @Test
    fun pressRecordsEachAcceptedPersonOnceAndOnlyForParticipants() = Store(":memory:").use { store ->
        val alice = store.register("alice", "Alice")
        val bob = store.register("bob", "Bob")
        val carol = store.register("carol", "Carol")
        val dave = store.register("dave", "Dave")
        val outsider = store.register("outsider", "Outsider")
        store.putButton(alice.userId, button)
        for (person in listOf(bob, carol, dave, outsider)) {
            store.joinButton(person.userId, button.id, button.title)
            if (person != outsider) store.connect(alice.userId, person)
        }
        store.registerDevice(alice.userId, "alice")
        store.registerDevice(bob.userId, "bob-1")
        store.registerDevice(bob.userId, "bob-2")
        store.registerDevice(bob.userId, "stale")
        store.registerDevice(carol.userId, "failed")
        store.registerDevice(dave.userId, "dave")
        store.registerDevice(outsider.userId, "outsider")

        testApplication {
            application {
                buttonApi(store, { it }) { token, _ ->
                    when (token) {
                        "stale" -> PushResult.UNREGISTERED
                        "failed" -> PushResult.FAILED
                        "outsider" -> error("Not a contact")
                        else -> PushResult.SENT
                    }
                }
            }

            val path = "/v1/me/notifications"
            suspend fun history(account: String): List<NotificationEntry> {
                val response = client.get(path) { bearerAuth(account) }
                assertEquals(HttpStatusCode.OK, response.status)
                return Json.decodeFromString<NotificationPage>(response.bodyAsText()).items
            }

            suspend fun press(account: String): DeliveryReport {
                val response = client.post("/v1/buttons/${button.id}/press") { bearerAuth(account) }
                assertEquals(HttpStatusCode.OK, response.status)
                return Json.decodeFromString(response.bodyAsText())
            }

            assertEquals(HttpStatusCode.Unauthorized, client.get(path).status)
            assertEquals(HttpStatusCode.BadRequest, client.get("$path?before=-1") { bearerAuth("bob") }.status)
            assertTrue(history("alice").isEmpty())
            assertEquals(DeliveryReport(0, 0), press("outsider"))
            assertEquals(DeliveryReport(3, 2), press("alice"))
            val sent = history("alice")
            assertEquals(setOf("Bob", "Dave"), sent.map { it.peerName }.toSet())
            assertTrue(sent.all { !it.incoming && it.sentAtMillis > 0 })
            val received = history("bob").single()
            assertEquals(sent.single { it.peerName == "Bob" }.copy(incoming = true, peerName = "Alice"), received)
            assertEquals(button.title, received.title)
            assertEquals(button.notificationText, received.message)
            assertTrue(history("carol").isEmpty())
            assertTrue(history("outsider").isEmpty())
            assertEquals(DeliveryReport(1, 0), press("bob"))
            assertEquals(listOf(false, true), history("bob").map { it.incoming })
            val previous = history("alice")
            assertEquals(listOf(true, false, false), previous.map { it.incoming })

            store.unregisterDevice(bob.userId, "bob-1")
            store.unregisterDevice(bob.userId, "bob-2")
            store.unregisterDevice(dave.userId, "dave")
            assertEquals(DeliveryReport(0, 1), press("alice"))
            assertEquals(previous, history("alice"))
            assertTrue(history("carol").isEmpty())
        }
    }

    @Test
    fun cursorKeepsOlderEntriesStableAcrossRestartsAndNewPresses() {
        val db = Files.createTempFile("history", ".db")
        try {
            val page = Store(db.toString()).use { store ->
                val sender = store.register("sender", "Sam").userId
                val recipient = store.register("recipient", "Jo").userId
                store.putButton(sender, button)
                repeat(35) { store.recordNotifications(sender, button.copy(title = "Tap $it"), setOf(recipient)) }
                store.deleteButton(sender, button.id)
                val avatar = store.profile(recipient).avatar
                store.updateProfile(recipient, ProfilePatch("Joey", "Hi", avatar))
                store.notifications(sender, null)
            }
            assertEquals(30, page.items.size)
            assertEquals("Tap 34", page.items.first().title)
            Store(db.toString()).use { store ->
                val sender = store.userForSubject("sender").userId
                val recipient = store.userForSubject("recipient").userId
                store.recordNotifications(recipient, button, setOf(sender))
                val older = store.notifications(sender, checkNotNull(page.nextBefore))
                assertEquals((4 downTo 0).map { "Tap $it" }, older.items.map { it.title })
                assertTrue(older.items.all { it.peerName == "Jo" })
                assertEquals("Joey", store.notifications(sender, null).items.first().peerName)
                assertNull(older.nextBefore)
                assertEquals(35, (page.items + older.items).distinctBy { it.id }.size)
            }
        } finally {
            Files.deleteIfExists(Path.of("$db.profiles.db"))
            Files.deleteIfExists(db)
        }
    }
}
