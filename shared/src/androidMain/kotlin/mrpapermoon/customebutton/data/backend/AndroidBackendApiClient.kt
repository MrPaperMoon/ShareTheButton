package mrpapermoon.customebutton.data.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpMethod
import mrpapermoon.customebutton.repository.AuthRepository
import java.io.EOFException
import java.net.SocketException
import okhttp3.RequestBody
import okio.BufferedSink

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
                // OkHttp can follow a 503 with Retry-After: 0 even when connection retries are off.
                addInterceptor { chain ->
                    val request = chain.request()
                    val body = request.body ?: return@addInterceptor chain.proceed(request)
                    val singleAttempt = request.newBuilder()
                        .method(request.method, SingleAttemptBody(body))
                        .build()
                    chain.proceed(singleAttempt)
                }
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

/** A press uses an empty POST body. It has the same delivery constraint as a JSON write. */
private class SingleAttemptBody(private val delegate: RequestBody) : RequestBody() {
    override fun isOneShot(): Boolean = true
    override fun contentType() = delegate.contentType()
    override fun contentLength(): Long = delegate.contentLength()
    override fun writeTo(sink: BufferedSink) = delegate.writeTo(sink)
}
