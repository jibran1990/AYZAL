package com.ayzal.core.network

import com.ayzal.core.model.*
import com.ayzal.provider.ProviderAdapter
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jetbrains.kotlinx.coroutines.Dispatchers
import org.jetbrains.kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeOutException

/**
 * Network client for making HTTP requests to provider APIs.
 * Uses OkHttp with logging interceptor for debugging.
 */
class NetworkClient(
    private val timeoutSeconds: Int = 30,
    private val logging: Boolean = true
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(timeoutSeconds.toLong(), java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(timeoutSeconds.toLong(), java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(timeoutSeconds.toLong(), java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private val loggingInterceptor = if (logging) {
        okhttp3.loggingInterceptor.HttpLoggingInterceptor().apply {
            level = okhttp3.loggingInterceptor.HttpLoggingInterceptor.Level.BASIC
        }
    } else {
        okhttp3.loggingInterceptor.HttpLoggingInterceptor {}
    }

    /**
     * Make an HTTP GET request.
     */
    suspend fun get(url: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                if (response.isSuccessful && response.body != null) {
                    response.body?.string()
                } else {
                    null
                }
            } catch (e: IOException) {
                throw NetworkException("HTTP request failed: ${e.message}", e)
            } catch (e: Exception) {
                throw NetworkException("Request error: ${e.message}", e)
            }
        }
    }

    /**
     * Make an HTTP GET request and return parsed JSON.
     */
    suspend fun <T : Any> getJson(url: String, parser: (String) -> T): T? {
        return withContext(Dispatchers.IO) {
            try {
                val json = get(url)
                if (json != null) {
                    parser(json)
                } else {
                    null
                }
            } catch (e: Exception) {
                throw NetworkException("JSON parse error: ${e.message}", e)
            }
        }
    }

    /**
     * Make an HTTP request with custom headers.
     */
    suspend fun getWithHeaders(url: String, headers: Map<String, String>): String? {
        return withContext(Dispatchers.IO) {
            try {
                val request = newBuilder(url).headers(headers).build()
                val response = client.newCall(request).execute()
                if (response.isSuccessful && response.body != null) {
                    response.body?.string()
                } else {
                    null
                }
            } catch (e: IOException) {
                throw NetworkException("HTTP request with headers failed: ${e.message}", e)
            }
        }
    }

    private fun newBuilder(url: String): okhttp3.Request.Builder {
        return okhttp3.Request.Builder().url(url)
    }

    /** Exception types for network operations */
    class NetworkException(msg: String, cause: Throwable?) : Exception(msg, cause) {
        constructor cause: Throwable() : this("Network error", cause)
    }
}

/**
 * Result wrapper for network operations with error handling.
 */
sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class Error(val exception: Exception) : NetworkResult<T>()
}

/**
 * Protocol for provider result mapping.
 * Adapters must map their results into the common AYZAL models.
 */
protocol ProviderResultMapper {
    /** Map add-on manifest to UnifiedMedia list */
    fun mapManifestToMedia(raw: Any): List<UnifiedMedia>

    /** Map raw metadata to UnifiedMedia */
    fun mapMetadataToMedia(raw: Any): UnifiedMedia?

    /** Map raw stream data to UnifiedStream */
    fun mapStreamToUnified(raw: Any): UnifiedStream

    /** Map raw subtitle data to UnifiedSubtitle */
    fun mapSubtitleToUnified(raw: Any): UnifiedSubtitle
}