package backend

import com.google.auth.oauth2.AccessToken
import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.testing.testApplication
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.util.Date
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServerTest {
    private val env = mapOf("FIREBASE_PROJECT_ID" to "demo-button")
    private val credentials = GoogleCredentials.create(AccessToken("test", Date(Long.MAX_VALUE)))

    @Test
    fun readsDefaultsAndOverrides() {
        val defaults = ServerConfig.fromEnvironment(env)
        assertEquals("demo-button", defaults.firebaseProjectId)
        assertEquals("data/buttons.db", defaults.databasePath)
        assertEquals(8080, defaults.port)

        val custom = ServerConfig.fromEnvironment(env + mapOf("BUTTON_DB" to "local.db", "PORT" to "8081"))
        assertEquals("local.db", custom.databasePath)
        assertEquals(8081, custom.port)
    }

    @Test
    fun rejectsInvalidConfigurationBeforeOpeningResources() {
        assertFailsWith<IllegalArgumentException> { ServerConfig.fromEnvironment(emptyMap()) }
        for (invalid in listOf(
            "FIREBASE_PROJECT_ID" to "bad",
            "FIREBASE_AUTH_EMULATOR_HOST" to "localhost:9099",
            "BUTTON_DB" to " ",
            "PORT" to "invalid",
            "PORT" to "65536",
        )) {
            assertFailsWith<IllegalArgumentException> { ServerConfig.fromEnvironment(env + invalid) }
        }
    }

    @Test
    fun releasesFirebaseWhenDatabaseDirectoryCannotBeCreated() {
        val file = Files.createTempFile("button-server-", ".file")
        try {
            val config = ServerConfig.fromEnvironment(env + ("BUTTON_DB" to file.resolve("buttons.db").toString()))
            val server = embeddedServer(CIO, host = "127.0.0.1", port = 0) {
                configureServer(config, credentials)
            }
            assertFailsWith<FileAlreadyExistsException> { server.start(wait = false) }
            assertTrue(FirebaseApp.getApps().none { it.name == "share-the-button" })
        } finally {
            Files.deleteIfExists(file)
        }
    }

    @Test
    fun canRestartWithTheSameFirebaseAppAndDatabase() {
        val directory = Files.createTempDirectory("button-server-")
        val database = directory.resolve("data/buttons.db")
        val config = ServerConfig.fromEnvironment(env + ("BUTTON_DB" to database.toString()))
        try {
            repeat(2) {
                testApplication {
                    application { configureServer(config, credentials) }
                    assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/buttons").status)
                    assertTrue(Files.isRegularFile(database))
                }
                assertTrue(FirebaseApp.getApps().none { it.name == "share-the-button" })
            }
        } finally {
            Files.deleteIfExists(database)
            Files.deleteIfExists(database.resolveSibling("buttons.db.profiles.db"))
            Files.deleteIfExists(database.parent)
            Files.deleteIfExists(directory)
        }
    }
}
