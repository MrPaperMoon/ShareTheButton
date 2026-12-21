package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import mrpapermoon.customebutton.repository.AuthRepository

fun createAndroidBackendApiClient(config: BackendConfig, auth: AuthRepository): BackendApiClient {
    val http = HttpClient(OkHttp) {
        followRedirects = false
        engine {
            config {
                followRedirects(false)
                followSslRedirects(false)
                // Recover stale pooled connections for reads without replaying a button press.
                addInterceptor { chain ->
                    val request = chain.request()
                    chain.withRetryOnConnectionFailure(request.method == "GET").proceed(request)
                }
            }
        }
        install(HttpTimeout) { requestTimeoutMillis = 20_000 }
    }
    return BackendApiClient(config, auth, http)
}
