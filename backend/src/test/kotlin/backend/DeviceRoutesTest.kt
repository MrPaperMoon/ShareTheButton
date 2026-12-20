package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.put
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceRoutesTest {
    @Test
    fun tokenConflictIsDistinguishableFromTheDeviceLimitWithoutDisclosingItsOwner() = Store(":memory:").use { store ->
        val alice = store.register("alice", null)
        val bob = store.register("bob", null)
        store.registerDevice(alice.userId, "claimed")
        repeat(8) { store.registerDevice(bob.userId, "device-$it") }
        testApplication {
            application { buttonApi(store, { it }, { _, _ -> PushResult.SENT }) }
            suspend fun conflict(token: String): String? {
                val response = client.put("/v1/devices") {
                    bearerAuth("bob")
                    contentType(ContentType.Application.Json)
                    setBody(Json.encodeToString(Device(token)))
                }
                assertEquals(HttpStatusCode.Conflict, response.status)
                return response.headers["Button-Error"]
            }
            assertEquals("device_token_in_use", conflict("claimed"))
            assertEquals(null, conflict("extra"))
        }
    }

    @Test
    fun rotatesTwoMaxLengthTokensAndRejectsAnInvalidPreviousToken() = Store(":memory:").use { store ->
        store.register("alice", null)
        store.register("bob", null)
        testApplication {
            application { buttonApi(store, { it }, { _, _ -> PushResult.SENT }) }
            suspend fun register(user: String, token: String, previous: String? = null) = client.put("/v1/devices") {
                bearerAuth(user)
                contentType(ContentType.Application.Json)
                setBody(Json.encodeToString(Device(token, previous)))
            }.status

            val old = "\\".repeat(4096)
            val current = "\"".repeat(4096)
            assertEquals(HttpStatusCode.NoContent, register("alice", old))
            assertEquals(HttpStatusCode.BadRequest, register("alice", current, "not a token"))
            assertEquals(HttpStatusCode.Conflict, register("bob", old))
            assertEquals(HttpStatusCode.NoContent, register("alice", current, old))
            assertEquals(HttpStatusCode.NoContent, register("bob", old))
            assertEquals(HttpStatusCode.Conflict, register("bob", current))
            val release = client.delete("/v1/devices") {
                bearerAuth("alice")
                contentType(ContentType.Application.Json)
                setBody(Json.encodeToString(Device(current)))
            }
            assertEquals(HttpStatusCode.NoContent, release.status)
            assertEquals(HttpStatusCode.NoContent, register("bob", current))
        }
    }

    @Test
    fun onlyOwnerCanReleaseDeviceForAnotherAccount() = Store(":memory:").use { store ->
        store.register("alice", null)
        store.register("bob", null)
        testApplication {
            application {
                buttonApi(store, { it.takeIf { uid -> uid == "alice" || uid == "bob" } }, { _, _ -> PushResult.SENT })
            }
            suspend fun device(method: HttpMethod, user: String) = client.request("/v1/devices") {
                this.method = method
                bearerAuth(user)
                contentType(ContentType.Application.Json)
                setBody("""{"token":"installation"}""")
            }.status

            assertEquals(HttpStatusCode.NoContent, device(HttpMethod.Put, "alice"))
            assertEquals(HttpStatusCode.Unauthorized, device(HttpMethod.Delete, "unknown"))
            assertEquals(HttpStatusCode.NoContent, device(HttpMethod.Delete, "bob"))
            assertEquals(HttpStatusCode.Conflict, device(HttpMethod.Put, "bob"))
            assertEquals(HttpStatusCode.NoContent, device(HttpMethod.Delete, "alice"))
            assertEquals(HttpStatusCode.NoContent, device(HttpMethod.Put, "bob"))
        }
    }
}
