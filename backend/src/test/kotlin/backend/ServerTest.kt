package backend

import kotlin.test.Test
import kotlin.test.assertFailsWith

class ServerTest {
    @Test
    fun rejectsFirebaseAuthEmulator() {
        val environment = mapOf(
            "FIREBASE_PROJECT_ID" to "demo-button",
            "FIREBASE_AUTH_EMULATOR_HOST" to "localhost:9099",
        )
        ServerConfig.fromEnvironment(environment - "FIREBASE_AUTH_EMULATOR_HOST")
        assertFailsWith<IllegalArgumentException> { ServerConfig.fromEnvironment(environment) }
    }
}
