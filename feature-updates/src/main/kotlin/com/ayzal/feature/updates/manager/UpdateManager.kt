package com.ayzal.feature.updates.manager

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.ayzal.feature.updates.api.GitHubReleaseClient
import com.ayzal.feature.updates.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * App Update Manager for built-in update centre.
 * 
 * Handles checking, downloading, verifying, and installing AYZAL updates
 * from GitHub Releases API.
 * 
 * Features:
 * - Automatic and manual update checks
 * - Stable/Beta channel selection
 * - SHA-256 checksum verification
 * - Download progress tracking
 * - Android package installation via PackageInstaller
 * - Preserves user data and settings
 */
class UpdateManager(
    private val context: Context,
    private val githubClient: GitHubReleaseClient
) {

    private val _state = MutableStateFlow(UpdateManagerState())
    val state: StateFlow<UpdateManagerState> = _state.asStateFlow()

    private var downloadManager: DownloadManager? = null
    private var downloadId: Long = -1

    /**
     * Initialize update manager.
     */
    fun init() {
        loadSettings()
    }

    /**
     * Check for updates (manual or automatic).
     */
    suspend fun checkForUpdates(): UpdateCheckResult {
        _state.value = _state.value.copy(status = UpdateStatus.CHECKING)

        return withContext(Dispatchers.IO) {
            try {
                val latestRelease = githubClient.getLatestRelease()
                val currentVersion = _state.value.currentVersion

                val result = if (latestRelease != null) {
                    val hasUpdate = isNewerVersion(latestRelease.version, currentVersion)
                    UpdateCheckResult(
                        hasUpdate = hasUpdate,
                        currentVersion = currentVersion,
                        latestVersion = latestRelease.version,
                        update = latestRelease,
                        error = null,
                        checkedAt = System.currentTimeMillis()
                    )
                } else {
                    UpdateCheckResult(
                        hasUpdate = false,
                        currentVersion = currentVersion,
                        latestVersion = null,
                        update = null,
                        error = null,
                        checkedAt = System.currentTimeMillis()
                    )
                }

                // Update state
                _state.value = _state.value.copy(
                    status = UpdateStatus.IDLE,
                    latestUpdate = result.update,
                    settings = _state.value.settings.copy(lastCheckedAt = result.checkedAt)
                )

                // Save settings
                saveSettings()

                result
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    status = UpdateStatus.IDLE,
                    error = e.message
                )
                UpdateCheckResult(
                    hasUpdate = false,
                    currentVersion = _state.value.currentVersion,
                    latestVersion = null,
                    update = null,
                    error = e.message,
                    checkedAt = System.currentTimeMillis()
                )
            }
        }
    }

    /**
     * Download update APK.
     */
    suspend fun downloadUpdate(update: AppUpdate): DownloadProgress {
        _state.value = _state.value.copy(status = UpdateStatus.DOWNLOADING)

        return withContext(Dispatchers.IO) {
            try {
                val downloadUrl = update.downloadUrl ?: return DownloadProgress(
                    totalBytes = 0,
                    downloadedBytes = 0,
                    progressPercent = 0f,
                    isComplete = false,
                    error = "No download URL available"
                )

                val fileName = "ayzal-${update.version}.apk"
                val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)

                val data = githubClient.downloadAsset(downloadUrl) { total, downloaded, progress ->
                    _state.value = _state.value.copy(
                        downloadProgress = DownloadProgress(
                            totalBytes = total,
                            downloadedBytes = downloaded,
                            progressPercent = progress,
                            isComplete = false,
                            error = null
                        )
                    )
                }

                if (data == null) {
                    _state.value = _state.value.copy(
                        status = UpdateStatus.FAILED,
                        error = "Download failed"
                    )
                    DownloadProgress(
                        totalBytes = 0,
                        downloadedBytes = 0,
                        progressPercent = 0f,
                        isComplete = false,
                        error = "Download failed"
                    )
                } else {
                    // Write to file
                    file.writeBytes(data)

                    // Verify checksum if available
                    if (update.sha256Checksum != null && !githubClient.verifyChecksum(data, update.sha256Checksum)) {
                        file.delete()
                        _state.value = _state.value.copy(
                            status = UpdateStatus.FAILED,
                            error = "Checksum verification failed"
                        )
                        DownloadProgress(
                            totalBytes = update.fileSize ?: data.size,
                            downloadedBytes = data.size,
                            progressPercent = 100f,
                            isComplete = false,
                            error = "Checksum verification failed"
                        )
                    } else {
                        _state.value = _state.value.copy(
                            status = UpdateStatus.READY_TO_INSTALL,
                            downloadProgress = DownloadProgress(
                                totalBytes = update.fileSize ?: data.size,
                                downloadedBytes = data.size,
                                progressPercent = 100f,
                                isComplete = true,
                                error = null
                            )
                        )
                        DownloadProgress(
                            totalBytes = update.fileSize ?: data.size,
                            downloadedBytes = data.size,
                            progressPercent = 100f,
                            isComplete = true,
                            error = null
                        )
                    }
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    status = UpdateStatus.FAILED,
                    error = e.message
                )
                DownloadProgress(
                    totalBytes = 0,
                    downloadedBytes = 0,
                    progressPercent = 0f,
                    isComplete = false,
                    error = e.message
                )
            }
        }
    }

    /**
     * Install downloaded update.
     * Requires user confirmation on Android.
     */
    fun installUpdate(activity: Activity, update: AppUpdate) {
        val fileName = "ayzal-${update.version}.apk"
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)

        if (!file.exists()) {
            _state.value = _state.value.copy(
                status = UpdateStatus.FAILED,
                error = "Update file not found"
            )
            return
        }

        _state.value = _state.value.copy(status = UpdateStatus.INSTALLING)

        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW)
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive")
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

            activity.startActivity(intent)

            _state.value = _state.value.copy(status = UpdateStatus.INSTALLED)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                status = UpdateStatus.FAILED,
                error = e.message
            )
        }
    }

    /**
     * Check if update is available.
     */
    fun hasUpdateAvailable(): Boolean {
        return _state.value.latestUpdate != null &&
            isNewerVersion(_state.value.latestUpdate!!.version, _state.value.currentVersion)
    }

    /**
     * Get available update.
     */
    fun getAvailableUpdate(): AppUpdate? {
        return _state.value.latestUpdate
    }

    /**
     * Set update settings.
     */
    fun setSettings(settings: UpdateSettings) {
        _state.value = _state.value.copy(settings = settings)
        saveSettings()
    }

    /**
     * Get current settings.
     */
    fun getSettings(): UpdateSettings {
        return _state.value.settings
    }

    /**
     * Retry failed download.
     */
    suspend fun retryDownload(): DownloadProgress? {
        val update = _state.value.latestUpdate
        if (update == null) return null
        return downloadUpdate(update)
    }

    /**
     * Clear error state.
     */
    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    /**
     * Release resources.
     */
    fun release() {
        _state.value = _state.value.copy(status = UpdateStatus.IDLE)
    }

    // --- Private Helpers ---

    private suspend fun loadSettings() {
        // Load from DataStore/SharedPreferences
        // For now, use defaults
    }

    private suspend fun saveSettings() {
        // Save to DataStore/SharedPreferences
    }

    /**
     * Compare version strings (simple semantic versioning).
     */
    private fun isNewerVersion(newVersion: String, currentVersion: String): Boolean {
        val newParts = newVersion.replace("v", "").split(".")
        val currentParts = currentVersion.replace("v", "").split(".")

        for (i in newParts.indices) {
            val newPart = newParts[i].toIntOrNull() ?: 0
            val currentPart = if (i < currentParts.size) currentParts[i].toIntOrNull() ?: 0 else 0
            if (newPart > currentPart) return true
            if (newPart < currentPart) return false
        }
        return false
    }
}

/**
 * FileProvider authority for AYZAL updates.
 */
object UpdateFileProvider {
    const val AUTHORITY = "com.ayzal.app.update.provider"
}