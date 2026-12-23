package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.util.AttributeKey
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.util.runCatchingExceptions

/** Only the operation's owner knows whether a lost response permits another attempt. */
internal val ReplaySafe = AttributeKey<Unit>("ReplaySafe")

private val serverCode = Regex("[a-z0-9_]{1,64}")

class BackendApiClient internal constructor(
    private val config: BackendConfig,
    private val auth: AuthRepository,
    private val http: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Throws(ApiFailure::class, RemoteDataException::class, IllegalStateException::class)
    internal suspend inline fun <reified T> call(
        uid: String,
        method: HttpMethod,
        path: String,
        body: String? = null,
        replaySafe: Boolean = false,
    ): T {
        val response = request(method, path, body, uid, replaySafe)
        return try {
            json.decodeFromString(response)
        } catch (error: SerializationException) {
            throw RemoteDataException("Invalid API response", error)
        }
    }

    @Throws(ApiFailure::class, RemoteDataException::class, IllegalStateException::class)
    internal suspend fun request(
        method: HttpMethod,
        path: String,
        body: String?,
        uid: String = auth.requireUser().id,
        replaySafe: Boolean = false,
    ): String {
        val origin = config.origin
        check(origin.isNotBlank()) { "Configure buttonApiOrigin" }
        return runCatchingExceptions {
            val token = auth.getIdToken(uid)
            check(auth.currentUser?.id == uid) { "Account changed" }
            val response = http.request("$origin/v1/$path") {
                this.method = method
                if (replaySafe) attributes.put(ReplaySafe, Unit)
                bearerAuth(token)
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
            if (response.status.value !in 200..299) {
                val code = response.headers["Button-Error"]?.takeIf(serverCode::matches)
                throw ApiFailure(response.status.value, code)
            }
            val text = response.bodyAsText()
            check(auth.currentUser?.id == uid) { "Account changed" }
            text
        }.getOrElse { error ->
            if (error is RemoteDataException || error is IllegalStateException) throw error
            throw RemoteDataException("API request failed", error)
        }
    }
}

@Throws(IllegalStateException::class)
internal fun AuthRepository.requireUser() = checkNotNull(currentUser) { "Sign-in required" }

@Throws(IllegalArgumentException::class, RemoteDataException::class, IllegalStateException::class)
internal inline fun <T> invitation(block: () -> T): T = try {
    block()
} catch (error: ApiFailure) {
    if (error.status == 400 || error.status == 404) throw IllegalArgumentException("Invalid invitation", error)
    throw error
}
