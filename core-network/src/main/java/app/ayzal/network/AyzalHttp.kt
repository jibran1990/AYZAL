package app.ayzal.network

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

val AyzalJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
}

data class HttpResult(
    val code: Int,
    val body: String,
    val contentType: String?,
    val finalUrl: String,
    val headers: Map<String, String>,
) {
    val isSuccessful: Boolean get() = code in 200..299
    fun json(): JsonElement = AyzalJson.parseToJsonElement(body)
}

class HttpStatusException(val code: Int, url: String) : IOException("HTTP $code from $url")

/**
 * Small OkHttp wrapper with real coroutine cancellation and per-request timeouts.
 * Used by every provider adapter.
 */
class AyzalHttp(
    val client: OkHttpClient = defaultClient(),
) {
    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Long? = null,
        userAgent: String = DEFAULT_USER_AGENT,
    ): HttpResult {
        val builder = Request.Builder().url(url).header("User-Agent", userAgent)
        for ((k, v) in headers) {
            if (k.isNotBlank() && v.isNotBlank()) builder.header(k, v)
        }
        val request = builder.build()
        val call = client.newCall(request)
        if (timeoutMs != null) {
            call.timeout().timeout(timeoutMs, TimeUnit.MILLISECONDS)
        }
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        response.use { r ->
                            val body = r.body?.string().orEmpty()
                            val headerMap = buildMap {
                                for (name in r.headers.names()) {
                                    put(name, r.headers[name].orEmpty())
                                }
                            }
                            cont.resume(
                                HttpResult(
                                    code = r.code,
                                    body = body,
                                    contentType = r.header("Content-Type"),
                                    finalUrl = r.request.url.toString(),
                                    headers = headerMap,
                                ),
                            )
                        }
                    } catch (t: Throwable) {
                        if (cont.isActive) cont.resumeWithException(if (t is IOException) t else IOException(t))
                    }
                }
            })
        }
    }

    suspend fun getOk(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Long? = null,
    ): HttpResult {
        val result = get(url, headers, timeoutMs)
        if (!result.isSuccessful) throw HttpStatusException(result.code, url)
        return result
    }

    fun shutdown() {
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    companion object {
        const val DEFAULT_USER_AGENT = "AYZAL/1.0 (Android)"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }
}
