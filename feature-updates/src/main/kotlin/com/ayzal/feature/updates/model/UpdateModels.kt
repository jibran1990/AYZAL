package com.ayzal.feature.updates.model

import kotlinx.serialization.Serializable

/**
 * Release channel for update checks.
 */
enum class ReleaseChannel {
    STABLE,
    BETA
}

/**
 * App update information from GitHub Releases API.
 */
@Serializable
data class AppUpdate(
    val version: String,
    val tagName: String,
    val releaseNotes: String?,
    val publishedAt: Long,
    val downloadUrl: String?,
    val sha256Checksum: String?,
    val fileSize: Long?,
    val isPrerelease: Boolean,
    val assets: List<ReleaseAsset>
)

/**
 * Release asset from GitHub API.
 */
@Serializable
data class ReleaseAsset(
    val name: String,
    val browserDownloadUrl: String?,
    val size: Long?,
    val contentType: String?
)

/**
 * Update check result.
 */
@Serializable
data class UpdateCheckResult(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestVersion: String?,
    val update: AppUpdate?,
    val error: String?,
    val checkedAt: Long
)

/**
 * Download progress.
 */
@Serializable
data class DownloadProgress(
    val totalBytes: Long,
    val downloadedBytes: Long,
    val progressPercent: Float,
    val isComplete: Boolean,
    val error: String?
)

/**
 * Update settings.
 */
@Serializable
data class UpdateSettings(
    val autoCheckEnabled: Boolean = true,
    val checkIntervalHours: Int = 24,
    val releaseChannel: ReleaseChannel = ReleaseChannel.STABLE,
    val downloadOverWifiOnly: Boolean = true,
    val lastCheckedAt: Long? = null,
    val remindLaterUntil: Long? = null
)

/**
 * Update installation status.
 */
enum class UpdateStatus {
    IDLE,
    CHECKING,
    DOWNLOADING,
    READY_TO_INSTALL,
    INSTALLING,
    INSTALLED,
    FAILED
}

/**
 * Update manager state.
 */
@Serializable
data class UpdateManagerState(
    val status: UpdateStatus = UpdateStatus.IDLE,
    val currentVersion: String = "1.0.0",
    val latestUpdate: AppUpdate? = null,
    val downloadProgress: DownloadProgress? = null,
    val error: String? = null,
    val settings: UpdateSettings = UpdateSettings()
)