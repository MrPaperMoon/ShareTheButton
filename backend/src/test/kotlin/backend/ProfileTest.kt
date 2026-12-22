package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileTest {
    private val avatar = Avatar(0xFFFFCCDD.toInt(), 0xFF112233.toInt(), "🧑🏽‍🚀")

    @Test
    fun legacyAccountGetsOnePendingProfileAndSkipSurvivesRestart() {
        val db = Files.createTempFile("legacy-user", ".db")
        val profiles = Path.of("$db.profiles.db")
        try {
            DriverManager.getConnection("jdbc:sqlite:$db").use { connection ->
                connection.createStatement().use { sql ->
                    sql.execute("PRAGMA user_version = 1")
                    sql.execute("CREATE TABLE users (id TEXT PRIMARY KEY, subject TEXT, name TEXT)")
                    sql.execute("INSERT INTO users VALUES ('u', 'alice', 'Guest 123456789012')")
                }
            }
            val pending = Store(db.toString()).use {
                assertTrue(it.notifications("u", null).items.isEmpty())
                it.profile("u")
            }
            assertFalse(pending.setupCompleted)
            assertEquals("Guest 123456789012", pending.name)
            assertTrue(pending.avatar.text.isNotBlank())
            Store(db.toString()).use {
                assertEquals(pending, it.profile("u"))
                assertEquals(400, assertFailsWith<ApiError> {
                    it.updateProfile("u", ProfilePatch(skip = true, name = "Ignored"))
                }.status)
                assertFalse(it.profile("u").setupCompleted)
                it.updateProfile("u", ProfilePatch(skip = true))
            }
            Store(db.toString()).use {
                assertEquals(pending.copy(setupCompleted = true), it.profile("u"))
            }
            assertFalse(nameChanged(profiles))
            Store(db.toString()).use {
                it.updateProfile("u", ProfilePatch(name = "Alice"))
                it.updateProfile("u", ProfilePatch(status = "🏝"))
            }
            assertTrue(nameChanged(profiles))
        } finally {
            Files.deleteIfExists(profiles)
            Files.deleteIfExists(db)
        }
    }

    private fun nameChanged(path: Path) = DriverManager.getConnection("jdbc:sqlite:$path").use { connection ->
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT name_changed FROM details WHERE uid = 'u'").use {
                assertTrue(it.next())
                it.getBoolean(1)
            }
        }
    }

    @Test
    fun setupAndSingleFieldChangesAreAtomicAndValidateGraphemes() = Store(":memory:").use { store ->
        assertEquals(400, assertFailsWith<ApiError> { store.register("alice", "x".repeat(17)) }.status)
        val user = store.register("alice", null)
        assertTrue(user.name.length <= 16)
        val id = user.userId
        assertFalse(store.profile(id).setupCompleted)
        assertFailsWith<ApiError> { store.updateProfile(id, ProfilePatch(status = "alone")) }
        val name = "🦊".repeat(16)
        val status = "👨‍👩‍👧‍👦".repeat(48)
        val original = store.updateProfile(id, ProfilePatch(name, status, avatar))
        assertEquals(Profile(name, status, avatar, true), original)
        for (invalid in listOf(
            ProfilePatch(name = " "), ProfilePatch(name = name + "a"), ProfilePatch(status = status + "a"),
            ProfilePatch(status = "a\nb"), ProfilePatch(status = "a\u2029b"),
            ProfilePatch(avatar = avatar.copy(text = "🦊".repeat(17))),
            ProfilePatch(avatar = avatar.copy(background = 0)),
            ProfilePatch(name = "Other", status = "a\rb"),
        )) {
            assertEquals(400, assertFailsWith<ApiError> { store.updateProfile(id, invalid) }.status)
            assertEquals(original, store.profile(id))
        }
        val renamed = store.updateProfile(id, ProfilePatch(name = "Alice"))
        assertEquals(original.copy(name = "Alice"), renamed)
        assertEquals("Alice", store.userForSubject("alice").name)
        val cleared = store.updateProfile(id, ProfilePatch(status = ""))
        assertEquals(renamed.copy(status = ""), cleared)
        val changed = avatar.copy(text = "Ж".repeat(16))
        assertEquals(cleared.copy(avatar = changed), store.updateProfile(id, ProfilePatch(avatar = changed)))
    }

    @Test
    fun profileRoutesUseOnlyTheAuthenticatedAccount() = Store(":memory:").use { store ->
        val alice = store.register("alice", null)
        val bob = store.register("bob", null)
        testApplication {
            application { buttonApi(store, { it }, { _, _ -> error("Unexpected push") }) }
            assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/me/profile").status)
            val read = client.get("/v1/me/profile") { bearerAuth("alice") }
            assertEquals(store.profile(alice.userId), Json.decodeFromString<Profile>(read.bodyAsText()))
            val saved = client.patch("/v1/me/profile") {
                bearerAuth("alice")
                contentType(ContentType.Application.Json)
                setBody(Json.encodeToString(ProfilePatch("Alice", "☕", avatar)))
            }
            assertEquals(HttpStatusCode.OK, saved.status)
            assertEquals(Profile("Alice", "☕", avatar, true), Json.decodeFromString<Profile>(saved.bodyAsText()))
            assertFalse(store.profile(bob.userId).setupCompleted)
            assertEquals(bob.name, store.profile(bob.userId).name)
        }
    }
}
