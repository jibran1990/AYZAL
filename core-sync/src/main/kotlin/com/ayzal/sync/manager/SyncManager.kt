package com.ayzal.sync.manager

import android.content.Context
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.sync.model.PlaybackPosition
import com.ayzal.sync.model.SyncDevice
import com.ayzal.sync.model.SyncSettings
import com.ayzal.sync.repository.SyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * SyncManager coordinates cross-device synchronization for AYZAL.
 * 
 * Features:
 * - Playback position sync (resume where you left off on phone/TV)
 * - Settings sync across devices
 * - Extension sync across devices
 * - Profile sync (watch history, watchlist)
 * - Auto-sync with WorkManager-compatible scheduling
 */
class SyncManager(
    private val context: Context,
    private val syncRepository: SyncRepository
) {

    private val _isSyncing = MutableStateFlow(false)
    private val _lastSyncError = MutableStateFlow<String?>(null)
    private val _syncStatus = MutableStateFlow<SyncManagerStatus>(SyncManagerStatus.IDLE)

    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()
    val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()
    val syncStatus: StateFlow<SyncManagerStatus> = _syncStatus.asStateFlow()

    private var deviceRegistered = false

    /**
     * Initialize sync for this device. Should be called on app startup.
     */
    suspend fun init(deviceName: String, deviceType: String) {
        _syncStatus.value = SyncManagerStatus.INITIALIZING

        try {
            // Register device if not already registered
            val device = SyncDevice(
                deviceId = getDeviceId(),
                deviceName = deviceName,
                deviceType = when (deviceType) {
                    "TV" -> com.ayzal.sync.model.DeviceType.TV
                    "TABLET" -> com.ayzal.sync.model.DeviceType.TABLET
                    else -> com.ayzal.sync.model.DeviceType.PHONE
                },
                lastSyncedAt = System.currentTimeMillis(),
                isActive = true
            )

            val result = syncRepository.registerDevice(device)
            deviceRegistered = result.success

            if (result.success) {
                _syncStatus.value = SyncManagerStatus.READY
                // Perform initial sync
                syncAll()
            } else {
                _syncStatus.value = SyncManagerStatus.ERROR
                _lastSyncError.value = result.message
            }
        } catch (e: Exception) {
            _syncStatus.value = SyncManagerStatus.ERROR
            _lastSyncError.value = e.message
        }
    }

    /**
     * Save playback position when user pauses or stops watching.
     * This position will be synced to the cloud and available on other devices.
     */
    suspend fun savePlaybackPosition(
        media: UnifiedMedia,
        positionMs: Long,
        durationMs: Long,
        providerId: String,
        providerName: String,
        season: Int? = null,
        episode: Int? = null,
        isCompleted: Boolean = false
    ) {
        val position = PlaybackPosition(
            mediaId = media.id,
            mediaTitle = media.title,
            mediaType = media.mediaType.name,
            providerId = providerId,
            providerName = providerName,
            positionMs = positionMs,
            durationMs = durationMs,
            deviceId = getDeviceId(),
            deviceName = getDeviceName(),
            updatedAt = System.currentTimeMillis(),
            season = season,
            episode = episode,
            isCompleted = isCompleted,
            resumePrompt = !isCompleted && positionMs > 0
        )

        val result = syncRepository.uploadPlaybackPosition(position)

        if (!result.success) {
            _lastSyncError.value = result.message
        }
    }

    /**
     * Get the resume position for a media item from the cloud.
     * Returns the highest progress position across all devices.
     * 
     * Use this when a user selects content to offer "Resume from X minutes"
     * if they watched it on another device.
     */
    suspend fun getResumePosition(mediaId: String): PlaybackPosition? {
        return syncRepository.getResumePosition(mediaId)
    }

    /**
     * Get all playback positions (cross-device watch history).
     */
    suspend fun getWatchHistory(): List<PlaybackPosition> {
        return syncRepository.getAllPlaybackPositions()
    }

    /**
     * Sync all data (settings, extensions, playback positions) with the cloud.
     */
    suspend fun syncAll() {
        if (!_isSyncing.value) {
            _isSyncing.value = true
            _syncStatus.value = SyncManagerStatus.SYNCING

            try {
                val result = syncRepository.fullSync()
                _syncStatus.value = if (result.success) SyncManagerStatus.SYNCED else SyncManagerStatus.ERROR
                _lastSyncError.value = result.message
            } catch (e: Exception) {
                _syncStatus.value = SyncManagerStatus.ERROR
                _lastSyncError.value = e.message
            } finally {
                _isSyncing.value = false
            }
        }
    }

    /**
     * Sync settings to the cloud.
     */
    suspend fun syncSettings(settings: SyncSettings) {
        val result = syncRepository.uploadSettings(settings)
        if (!result.success) {
            _lastSyncError.value = result.message
        }
    }

    /**
     * Download settings from the cloud.
     */
    suspend fun downloadSettings(): SyncSettings? {
        return syncRepository.downloadSettings()
    }

    /**
     * Sync extensions (installed providers) to the cloud.
     */
    suspend fun syncExtensions(extensions: List<com.ayzal.sync.model.SyncExtension>) {
        val result = syncRepository.uploadExtensions(extensions)
        if (!result.success) {
            _lastSyncError.value = result.message
        }
    }

    /**
     * Download extensions from the cloud.
     * Returns the list of extensions installed on other devices.
     */
    suspend fun downloadExtensions(): List<com.ayzal.sync.model.SyncExtension> {
        return syncRepository.downloadExtensions()
    }

    /**
     * Sync user profile (watch history, watchlist) to the cloud.
     */
    suspend fun syncProfile(profile: com.ayzal.sync.model.SyncProfile) {
        val result = syncRepository.uploadProfile(profile)
        if (!result.success) {
            _lastSyncError.value = result.message
        }
    }

    /**
     * Check if sync is needed and perform it if auto-sync is enabled.
     */
    suspend fun maybeAutoSync() {
        val isNeeded = syncRepository.isSyncNeeded()
        val isAutoSync = syncRepository.isAutoSyncEnabled()

        if (isNeeded && isAutoSync) {
            syncAll()
        }
    }

    /**
     * Set auto-sync preference.
     */
    suspend fun setAutoSync(enabled: Boolean) {
        syncRepository.setAutoSync(enabled)
    }

    /**
     * Check if auto-sync is enabled.
     */
    suspend fun isAutoSyncEnabled(): Boolean {
        return syncRepository.isAutoSyncEnabled()
    }

    // --- Private Helpers ---

    private suspend fun getDeviceId(): String {
        return com.ayzal.sync.repository.SyncRepositoryImpl.Companion.generateDeviceId(context)
    }

    private suspend fun getDeviceName(): String {
        // Return a friendly name based on device type
        return when {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q ->
                android.content.pm.PackageManager.FEATURE_LEANBACK
            else -> false
        }.let { isTv ->
            if (isTv) "AYZAL TV" else "AYZAL Phone"
        }
    }
}

/** Sync manager status for UI observation. */
enum class SyncManagerStatus {
    IDLE,
    INITIALIZING,
    READY,
    SYNCING,
    SYNCED,
    ERROR,
    CONFLICT
}