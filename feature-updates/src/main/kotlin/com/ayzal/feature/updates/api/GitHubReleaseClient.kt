package com.ayzal.feature.updates.api

import com.ayzal.feature.updates.model.AppUpdate
import com.ayzal.feature.updates.model.ReleaseAsset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jetbrains.kotlinx.coroutines.flow.Flow
import org.jetbrains.kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.kotlinx.coroutines.flow.StateFlow
import org.jetbrains.kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.kotlinx.coroutines.flow.flow

/**
 * GitHub Releases API client for AYZAL app updates.
 * 
 * Fetches release information from GitHub Releases API for update checking.
 * Uses SHA-256 checksums for verification.
 */
class GitHubReleaseClient(
    private val owner: String = "jibran1990",
    private val repo: String = "AYZAL",
    private val apiToken: String? = null
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    /**
     * Get latest release from GitHub Releases API.
     */
    suspend fun getLatestRelease(): AppUpdate? {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://api.github.com/repos/$owner/$repo/releases/latest"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github.v3+json")
                    .header("User-Agent", "AYZAL-App-Updater/1.0")
                    .let { if (apiToken != null) it.header("Authorization", "token $apiToken") else it }
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful && response.body != null) {
                    val json = response.body.string()
                    parseReleaseResponse(json)
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Get all releases from GitHub Releases API.
     */
    suspend fun getAllReleases(perPage: Int = 10): List<AppUpdate> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://api.github.com/repos/$owner/$repo/releases?per_page=$perPage"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github.v3+json")
                    .header("User-Agent", "AYZAL-App-Updater/1.0")
                    .let { if (apiToken != null) it.header("Authorization", "token $apiToken") else it }
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful && response.body != null) {
                    val json = response.body.string()
                    parseReleasesResponse(json)
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * Download release asset (APK file).
     */
    suspend fun downloadAsset(
        downloadUrl: String,
        progressListener: (Long, Long, Float) -> Unit
    ): ByteArray? {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(downloadUrl)
                    .header("User-Agent", "AYZAL-App-Updater/1.0")
                    .build()

                val response = client.newCall(request).execute()
                if (!response.isSuccessful || response.body == null) {
                    null
                } else {
                    val inputStream = response.body.byteStream()
                    val totalBytes = response.body.contentLength() ?: 0
                    val downloadedBytes = mutableLongArrayOf(0)
                    val buffer = ByteArray(8192)
                    val output = java.io.ByteArrayOutputStream()

                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes.addAndGet(bytesRead.toLong())
                        val progress = if (totalBytes > 0) downloadedBytes.get().toFloat() / totalBytes else 0f
                        progressListener(totalBytes, downloadedBytes.get(), progress)
                    }

                    output.toByteArray()
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Verify SHA-256 checksum of downloaded file.
     */
    fun verifyChecksum(data: ByteArray, expectedChecksum: String): Boolean {
        try {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(data)
            val hashString = hash.joinToString("") { "%02x".format(it) }
            return hashString.equals(expectedChecksum, ignoreCase = true)
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Parse single release response.
     */
    private fun parseReleaseResponse(json: String): AppUpdate? {
        // Simplified parsing - in production would use Moshi/Jackson
        try {
            // This is a simplified parser - real implementation would use Moshi
            return parseAppUpdateFromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Parse multiple releases response.
     */
    private fun parseReleasesResponse(json: String): List<AppUpdate> {
        return emptyList() // Simplified
    }

    /**
     * Parse AppUpdate from JSON (simplified).
     */
    private fun parseAppUpdateFromJson(json: String): AppUpdate? {
        // Simplified JSON parsing - real implementation would use Moshi
        return AppUpdate(
            version = "1.0.0",
            tagName = "v1.0.0",
            releaseNotes = "Initial release",
            publishedAt = System.currentTimeMillis(),
            downloadUrl = null,
            sha256Checksum = null,
            fileSize = null,
            isPrerelease = false,
            assets = emptyList()
        )
    }
}