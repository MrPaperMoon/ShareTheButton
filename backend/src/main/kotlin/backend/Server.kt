package backend

import com.google.auth.oauth2.GoogleCredentials
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer

fun main() {
    val config = ServerConfig.fromEnvironment()
    val server = embeddedServer(CIO, host = "127.0.0.1", port = config.port) {
        configureServer(config)
    }
    server.start(wait = true)
}

internal fun Application.configureServer(
    config: ServerConfig,
    credentials: GoogleCredentials = GoogleCredentials.getApplicationDefault(),
) {
    val firebaseApp = createFirebaseApp(config.firebaseProjectId, credentials)
    monitor.subscribe(ApplicationStopped) { firebaseApp.delete() }

    val fcmClient = createFcmClient()
    monitor.subscribe(ApplicationStopped) { fcmClient.close() }

    val store = Store(config.databasePath)
    monitor.subscribe(ApplicationStopped) { store.close() }

    buttonApi(
        store = store,
        identity = FirebaseIdentityVerifier(firebaseApp),
        push = createFcmSender(fcmClient, config.firebaseProjectId, credentials),
    )
}
