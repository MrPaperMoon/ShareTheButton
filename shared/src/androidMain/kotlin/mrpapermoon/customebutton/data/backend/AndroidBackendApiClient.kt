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
                retryOnConnectionFailure(false)
            }
        }
        install(HttpTimeout) { requestTimeoutMillis = 20_000 }
    }
    return BackendApiClient(config, auth, http)
}
