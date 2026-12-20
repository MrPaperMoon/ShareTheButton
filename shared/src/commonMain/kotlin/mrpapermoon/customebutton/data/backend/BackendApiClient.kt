package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.util.runCatchingExceptions

/** @property origin API base URL without a path or trailing slash. */
data class BackendConfig(val origin: String)

/** Machine-readable error without the request URL, response body or credentials. */
internal class ApiFailure(val status: Int, val code: String? = null) : RemoteDataException("API returned HTTP $status")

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
    ): T = try {
        json.decodeFromString(request(method, path, body, uid))
    } catch (error: SerializationException) {
        throw RemoteDataException("Invalid API response", error)
    }

    @Throws(ApiFailure::class, RemoteDataException::class, IllegalStateException::class)
    internal suspend fun request(
        method: HttpMethod,
        path: String,
        body: String?,
        uid: String = auth.requireUser().id,
    ): String {
        val origin = config.origin
        check(origin.isNotBlank()) { "Configure buttonApiOrigin" }
        return runCatchingExceptions {
            val token = auth.getIdToken(uid)
            check(auth.currentUser?.id == uid) { "Account changed" }
            val response = http.request("$origin/v1/$path") {
                this.method = method
                bearerAuth(token)
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
            if (response.status.value !in 200..299) {
                throw ApiFailure(response.status.value, response.headers["Button-Error"])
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
