package backend

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceRoutesTest {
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
