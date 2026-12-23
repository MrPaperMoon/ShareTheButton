package backend

import java.nio.file.Files
import java.sql.DriverManager
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class StoreTest {
    @Test
    fun migratingVersionOnePreservesTheButtonAndItsMembersAcrossRestarts() = withDatabase { path ->
        val card = button()
        val owner = randomId()
        val member = randomId()
        DriverManager.getConnection("jdbc:sqlite:$path").use { db ->
            db.createStatement().use { sql ->
                sql.execute(
                    """CREATE TABLE buttons (
                           id TEXT PRIMARY KEY NOT NULL, owner TEXT NOT NULL, color INTEGER NOT NULL,
                           title TEXT NOT NULL, action_text TEXT NOT NULL, notification_text TEXT NOT NULL
                       )"""
                )
                sql.execute("CREATE TABLE memberships (uid TEXT NOT NULL, button_id TEXT NOT NULL)")
                sql.execute("CREATE TABLE devices (token TEXT PRIMARY KEY NOT NULL, uid TEXT NOT NULL)")
                sql.execute(
                    """INSERT INTO buttons VALUES ('${card.id}', '$owner', -1, 'Hug', 'Send', 'Thinking of you')"""
                )
                sql.execute("INSERT INTO memberships VALUES ('$owner', '${card.id}'), ('$member', '${card.id}')")
                sql.execute("PRAGMA user_version = 1")
            }
        }
        val edited = card.copy(notificationText = "See you soon")
        Store(path).use { store ->
            assertEquals(card, store.button(owner, card.id))
            assertEquals(listOf(card), store.buttons(member))
            store.putButton(owner, edited)
        }
        DriverManager.getConnection("jdbc:sqlite:$path").use { db ->
            db.createStatement().use { sql ->
                sql.executeQuery("PRAGMA user_version").use { rows ->
                    assertTrue(rows.next())
                    assertEquals(3, rows.getInt(1))
                }
            }
        }
        Store(path).use { store ->
            assertEquals(edited, store.button(member, card.id))
        }
    }

    @Test
    fun exactInviteCreatesOneMutualContactAndRemainsValidAfterRestart() = withDatabase { path ->
        val person = Store(path).use { store ->
            val me = store.register("alice-auth", "Alice")
            val peer = store.register("bob-auth", "Bob & Co")
            assertNotEquals("alice-auth", me.userId)
            assertEquals(me, store.register("alice-auth", "Other name"))
            assertEquals(401, assertFailsWith<ApiError> { store.userForSubject("unknown") }.status)
            val wrongName = peer.copy(name = "bob & co")
            val wrongId = peer.copy(userId = randomId())
            assertEquals(404, assertFailsWith<ApiError> { store.connect(me.userId, wrongName) }.status)
            assertEquals(404, assertFailsWith<ApiError> { store.connect(me.userId, wrongId) }.status)
            assertTrue(store.contacts(me.userId).isEmpty())
            assertTrue(store.contacts(peer.userId).isEmpty())
            store.connect(me.userId, peer)
            store.connect(me.userId, peer)
            store.connect(peer.userId, me)
            me
        }
        Store(path).use { store ->
            val peer = store.userForSubject("bob-auth")
            assertEquals(listOf(person), store.contacts(peer.userId))
            assertEquals(listOf(peer), store.contacts(person.userId))
        }
    }

    @Test
    fun failedMatchesConsumeBudgetAcrossConnectionsAndRestarts() = withDatabase { path ->
        val person = Store(path).use { store ->
            val actor = store.register("guest", null)
            val peer = Person(randomId(), "Unknown")
            repeat(20) {
                assertEquals(404, assertFailsWith<ApiError> { store.connect(actor.userId, peer) }.status)
            }
            actor
        }
        Store(path).use { store ->
            val realPeer = store.register("peer", null)
            assertNotEquals(person.name, realPeer.name)
            assertEquals(429, assertFailsWith<ApiError> { store.connect(person.userId, realPeer) }.status)
            store.connect(realPeer.userId, person)
            assertEquals(listOf(realPeer), store.contacts(person.userId))
        }
    }

    @Test
    fun membershipAndOwnershipControlReadsWritesAndCascadingDelete() = Store(":memory:").use { store ->
        val owner = store.register("owner", null).userId
        val member = store.register("member", null).userId
        val card = button()
        assertEquals(card, store.putButton(owner, card))
        assertEquals(404, assertFailsWith<ApiError> { store.button(member, card.id) }.status)
        assertEquals(404, assertFailsWith<ApiError> { store.joinButton(member, card.id, "Other") }.status)
        assertTrue(store.buttons(member).isEmpty())
        assertEquals(card, store.joinButton(member, card.id, card.title))
        store.joinButton(member, card.id, card.title)
        assertEquals(404, assertFailsWith<ApiError> { store.putButton(member, card.copy(title = "Other")) }.status)
        assertEquals(404, assertFailsWith<ApiError> { store.deleteButton(member, card.id) }.status)
        val edited = card.copy(title = "New name")
        store.putButton(owner, edited)
        assertEquals(listOf(edited), store.buttons(member))
        assertEquals(400, assertFailsWith<ApiError> { store.putButton(owner, edited.copy(title = " ")) }.status)
        assertEquals(edited, store.button(member, card.id))
        store.deleteButton(owner, card.id)
        assertTrue(store.buttons(member).isEmpty())
        assertTrue(store.buttons(owner).isEmpty())
    }

    @Test
    fun deliveryRequiresBothContactAndButtonMembershipAndBindsDeviceToOwner() = Store(":memory:").use { store ->
        val sender = store.register("sender", null)
        val recipient = store.register("recipient", null)
        val outsider = store.register("outsider", null)
        val friend = store.register("friend", null)
        val card = store.putButton(sender.userId, button())
        store.joinButton(recipient.userId, card.id, card.title)
        store.joinButton(outsider.userId, card.id, card.title)
        store.connect(sender.userId, recipient)
        store.connect(sender.userId, friend)
        listOf(sender, recipient, outsider, friend).forEach { store.registerDevice(it.userId, it.userId) }
        assertEquals(409, assertFailsWith<ApiError> { store.registerDevice(outsider.userId, recipient.userId) }.status)
        store.unregisterDevice(outsider.userId, recipient.userId)
        val target = PushDevice(recipient.userId, recipient.userId, "mrpapermoon.customebutton")
        assertEquals(PushDelivery(card, listOf(target)), store.preparePush(sender.userId, card.id))
        assertEquals(404, assertFailsWith<ApiError> { store.preparePush(friend.userId, card.id) }.status)
        store.unregisterDevice(recipient.userId, recipient.userId)
        repeat(9) { assertTrue(store.preparePush(sender.userId, card.id).devices.isEmpty()) }
        assertEquals(429, assertFailsWith<ApiError> { store.preparePush(sender.userId, card.id) }.status)
    }

    @Test
    fun rotatingATokenAtCapacityIsAtomicAndCannotRemoveAnotherUsersDevice() = Store(":memory:").use { store ->
        val alice = store.register("alice", null).userId
        val bob = store.register("bob", null).userId
        repeat(8) { store.registerDevice(alice, "old-$it") }
        store.registerDevice(bob, "other")
        assertEquals(409, assertFailsWith<ApiError> { store.registerDevice(alice, "other", "old-0") }.status)
        assertEquals(409, assertFailsWith<ApiError> { store.registerDevice(bob, "old-0") }.status)
        assertEquals(409, assertFailsWith<ApiError> { store.registerDevice(alice, "new", "other") }.status)
        store.registerDevice(alice, "new", "old-0")
        store.registerDevice(alice, "new", "old-0")
        store.registerDevice(bob, "old-0")
        assertEquals(409, assertFailsWith<ApiError> { store.registerDevice(alice, "other") }.status)
        assertEquals(409, assertFailsWith<ApiError> { store.registerDevice(bob, "new") }.status)
    }

    @Test
    fun concurrentCreationAcrossConnectionsHasOneOwner() = withDatabase { path ->
        Store(path).use { first ->
            Store(path).use { second ->
                val a = first.register("a", null)
                val b = second.register("b", null)
                val card = button()
                val pool = Executors.newFixedThreadPool(2)
                val start = CountDownLatch(1)
                try {
                    val results = listOf(first to a, second to b).map { (store, actor) ->
                        pool.submit<Boolean> {
                            start.await()
                            try {
                                store.putButton(actor.userId, card)
                                true
                            } catch (e: ApiError) {
                                assertEquals(404, e.status)
                                false
                            }
                        }
                    }
                    start.countDown()
                    assertEquals(1, results.count { it.get(10, TimeUnit.SECONDS) })
                    assertEquals(listOf(card), first.buttons(a.userId) + second.buttons(b.userId))
                } finally {
                    pool.shutdownNow()
                }
            }
        }
    }

    private fun withDatabase(block: (String) -> Unit) {
        val db = Files.createTempFile("buttons-test-", ".sqlite")
        try {
            block(db.toString())
        } finally {
            Files.deleteIfExists(db)
        }
    }

    private fun randomId() = UUID.randomUUID().toString()
    private fun button() = Button(randomId(), -1, "Hug", "Send", "Thinking of you")
}
