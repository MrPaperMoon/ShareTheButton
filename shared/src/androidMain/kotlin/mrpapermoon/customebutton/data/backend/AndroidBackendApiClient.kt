package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpMethod
import mrpapermoon.customebutton.repository.AuthRepository
import java.io.EOFException
import java.net.SocketException

/**
 * Builds the Android API client. A disconnected GET can be attempted once more.
 * A write, including a press with a lost response, is never replayed automatically.
 */
fun createAndroidBackendApiClient(config: BackendConfig, auth: AuthRepository): BackendApiClient {
    val http = HttpClient(OkHttp) {
        followRedirects = false
        engine {
            config {
                followRedirects(false)
                followSslRedirects(false)
                retryOnConnectionFailure(false)
            }
        }
        install(HttpRequestRetry) {
            noRetry()
            retryOnExceptionIf(maxRetries = 1) { request, error ->
                request.method == HttpMethod.Get && generateSequence(error) { it.cause }.any {
                    it is EOFException || it is SocketException
                }
            }
            delayMillis { 0L }
        }
        install(HttpTimeout) { requestTimeoutMillis = 20_000 }
    }
    return BackendApiClient(config, auth, http)
}
