package mrpapermoon.customebutton.data.backend

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import mrpapermoon.customebutton.FakeAuth
import mrpapermoon.customebutton.data.RemoteDataException
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AndroidBackendApiClientTest {
    @Test
    fun droppedConnectionRecoversContactsWithoutReplayingAPress() = runBlocking {
        val reads = AtomicInteger()
        val registrations = AtomicInteger()
        val presses = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/v1/contacts") { exchange ->
            exchange.use {
                // Close the reused socket before replying to the second request.
                if (reads.incrementAndGet() == 2) return@use
                it.sendResponseHeaders(200, 2)
                it.responseBody.write("[]".toByteArray())
            }
        }
        server.createContext("/v1/me") { exchange ->
            exchange.use {
                it.requestBody.readBytes()
                if (registrations.incrementAndGet() == 1) return@use
                val response = """{"userId":"public-id","name":"Alice"}""".toByteArray()
                it.sendResponseHeaders(200, response.size.toLong())
                it.responseBody.write(response)
            }
        }
        server.createContext("/v1/buttons/") { exchange ->
            // The server received the press, but the reply never reached the client.
            exchange.use { presses.incrementAndGet() }
        }
        server.start()
        try {
            val auth = FakeAuth().apply { signInAnonymously() }
            val config = BackendConfig("http://127.0.0.1:${server.address.port}")
            val api = createAndroidBackendApiClient(config, auth)
            val contacts = BackendContactRepository(api, auth)
            assertEquals(emptyList(), contacts.contacts())
            assertEquals(emptyList(), contacts.contacts())
            assertEquals(3, reads.get())

            assertEquals("Alice", contacts.myContact().name)
            assertEquals(2, registrations.get())

            val buttons = BackendButtonRepository(api, auth)
            assertFailsWith<RemoteDataException> { buttons.press("123e4567-e89b-42d3-a456-426614174000") }
            assertEquals(1, presses.get())
        } finally {
            server.stop(0)
        }
    }
}
