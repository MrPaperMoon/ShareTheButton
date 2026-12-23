package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import mrpapermoon.customebutton.repository.AuthRepository
import java.io.EOFException
import java.net.SocketException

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
                request.attributes.contains(ReplaySafe) && generateSequence(error) { it.cause }.any {
                    it is SocketException || it is EOFException
                }
            }
            delayMillis { 0L }
        }
        install(HttpTimeout) { requestTimeoutMillis = 20_000 }
    }
    return BackendApiClient(config, auth, http)
}
