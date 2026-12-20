package backend

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

fun interface IdentityVerifier {
    suspend fun subject(token: String): String?
}

fun interface PushSender {
    suspend fun send(token: String, press: ButtonPress): PushResult
}

enum class PushResult { SENT, UNREGISTERED, FAILED }

internal fun createFirebaseApp(projectId: String, credentials: GoogleCredentials): FirebaseApp {
    val options = FirebaseOptions.builder()
        .setCredentials(credentials)
        .setProjectId(projectId)
        .setConnectTimeout(5_000)
        .setReadTimeout(10_000)
        .setWriteTimeout(10_000)
        .build()
    return FirebaseApp.initializeApp(options, "share-the-button")
}

internal fun createFcmClient() = HttpClient(CIO) {
    followRedirects = false
    install(HttpTimeout) {
        connectTimeoutMillis = 5_000
        requestTimeoutMillis = 10_000
        socketTimeoutMillis = 10_000
    }
}

internal fun createFcmSender(
    client: HttpClient,
    projectId: String,
    credentials: GoogleCredentials,
): PushSender {
    val messagingCredentials = credentials.createScoped(
        listOf("https://www.googleapis.com/auth/firebase.messaging")
    )
    return FcmSender(client, projectId) {
        withContext(Dispatchers.IO) {
            messagingCredentials.refreshIfExpired()
            checkNotNull(messagingCredentials.accessToken).tokenValue
        }
    }
}

internal class FirebaseIdentityVerifier(app: FirebaseApp) : IdentityVerifier {
    private val auth = FirebaseAuth.getInstance(app)

    override suspend fun subject(token: String): String? {
        if (token.isBlank() || token.length > 16_384) return null
        return withContext(Dispatchers.IO) {
            try {
                // The SDK validates the RS256 signature, project audience and issuer, UID and
                // token times. The additional account lookup rejects revoked and disabled users.
                val verified = auth.verifyIdToken(token, true)
                acceptedSubject(verified.uid, verified.claims)
            } catch (error: FirebaseAuthException) {
                when (error.authErrorCode) {
                    AuthErrorCode.EXPIRED_ID_TOKEN, AuthErrorCode.INVALID_ID_TOKEN,
                    AuthErrorCode.REVOKED_ID_TOKEN, AuthErrorCode.TENANT_ID_MISMATCH,
                    AuthErrorCode.USER_DISABLED, AuthErrorCode.USER_NOT_FOUND -> null
                    else -> throw ApiError(503)
                }
            }
        }
    }
}

/** Called only on verified claims. Tenant accounts have a different UID namespace. */
internal fun acceptedSubject(uid: String, claims: Map<String, Any?>): String? {
    val identity = claims["firebase"] as? Map<*, *> ?: return null
    if (identity.containsKey("tenant")) return null
    return when (identity["sign_in_provider"]) {
        "anonymous", "google.com" -> uid.takeIf { it.isNotBlank() && it.length <= 128 }
        else -> null
    }
}

internal class FcmSender(
    private val http: HttpClient,
    projectId: String,
    private val accessToken: suspend () -> String,
) : PushSender {
    private val endpoint = "https://fcm.googleapis.com/v1/projects/$projectId/messages:send"

    override suspend fun send(token: String, press: ButtonPress): PushResult {
        val payload = buildJsonObject {
            putJsonObject("message") {
                put("token", token)
                // Data-only so Android can check the recipient and build the same private
                // notification tap in foreground and background, without an auto-posted copy.
                putJsonObject("android") {
                    put("priority", "HIGH")
                    put("restricted_package_name", "mrpapermoon.customebutton")
                }
                putJsonObject("data") {
                    put("type", "button_press")
                    put("pressId", press.id)
                    put("senderId", press.sender.userId)
                    put("senderName", press.sender.name)
                    put("recipientId", press.recipientId)
                    put("buttonId", press.button.id)
                    put("title", press.button.title)
                    put("notificationText", press.button.notificationText)
                    put("color", press.button.color.toString())
                }
            }
        }
        return try {
            val response = http.post(endpoint) {
                bearerAuth(accessToken())
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            when {
                response.status == HttpStatusCode.OK -> PushResult.SENT
                response.status == HttpStatusCode.NotFound && isUnregistered(response.bodyAsText()) ->
                    PushResult.UNREGISTERED
                else -> PushResult.FAILED
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // Upstream errors can contain credentials or device identifiers. Return status only.
            PushResult.FAILED
        }
    }

    private fun isUnregistered(body: String): Boolean {
        val root = try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (_: SerializationException) {
            null
        }
        val error = root?.get("error") as? JsonObject ?: return false
        val details = error["details"] as? JsonArray ?: return false
        return details.filterIsInstance<JsonObject>().any { detail ->
            detail["@type"] == JsonPrimitive("type.googleapis.com/google.firebase.fcm.v1.FcmError") &&
                detail["errorCode"] == JsonPrimitive("UNREGISTERED")
        }
    }
}
