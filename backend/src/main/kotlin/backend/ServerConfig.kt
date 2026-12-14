package backend

internal class ServerConfig private constructor(
    val firebaseProjectId: String,
    val databasePath: String,
    val port: Int,
) {
    companion object {
        fun fromEnvironment(env: Map<String, String> = System.getenv()): ServerConfig {
            val firebaseProjectId = requireNotNull(env["FIREBASE_PROJECT_ID"]) { "Set FIREBASE_PROJECT_ID" }
            require(firebaseProjectId.matches(Regex("[a-z][a-z0-9-]{4,28}[a-z0-9]"))) {
                "Invalid Firebase project ID"
            }
            require(env["FIREBASE_AUTH_EMULATOR_HOST"].isNullOrEmpty()) {
                "The server requires signed Firebase ID tokens"
            }

            val databasePath = env["BUTTON_DB"] ?: "data/buttons.db"
            require(databasePath.isNotBlank()) { "BUTTON_DB must not be blank" }

            val port = (env["PORT"] ?: "8080").toIntOrNull()
            require(port != null && port in 0..65535) { "PORT must be an integer between 0 and 65535" }

            return ServerConfig(firebaseProjectId, databasePath, port)
        }
    }
}
