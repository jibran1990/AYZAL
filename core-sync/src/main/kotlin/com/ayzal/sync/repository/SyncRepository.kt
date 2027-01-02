package com.ayzal.sync.repository

import com.ayzal.sync.model.PlaybackPosition
import com.ayzal.sync.model.SyncDevice
import com.ayzal.sync.model.SyncExtension
import com.ayzal.sync.model.SyncProfile
import com.ayzal.sync.model.SyncResult
import com.ayzal.sync.model.SyncSettings
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for cloud synchronization.
 * 
 * Coordinates syncing of settings, extensions, playback positions, and profiles
 * between local storage (DataStore/Room) and a cloud backend.
 * 
 * Supports cross-device resume: when a user watches content on one device,
 * the playback position is synced to the cloud and can be resumed on another
 * device (phone <-> TV).
 */
interface SyncRepository {

    // --- Device Management ---

    /** Register this device with the cloud sync service. */
    suspend fun registerDevice(device: SyncDevice): SyncResult

    /** Get all registered devices for the user. */
    suspend fun getDevices(): List<SyncDevice>

    /** Get the current device's sync state. */
    suspend fun getLocalSyncState(): SyncSettings?

    // --- Playback Position Sync ---

    /** Upload a playback position to the cloud. */
    suspend fun uploadPlaybackPosition(position: PlaybackPosition): SyncResult

    /** Get playback positions for a specific media item across all devices. */
    suspend fun getPlaybackPositions(mediaId: String): List<PlaybackPosition>

    /** Get the best resume position for a media item (highest progress across all devices). */
    suspend fun getResumePosition(mediaId: String): PlaybackPosition?

    /** Get all playback positions (watch history). */
    suspend fun getAllPlaybackPositions(): List<PlaybackPosition>

    // --- Settings Sync ---

    /** Upload settings to the cloud. */
    suspend fun uploadSettings(settings: SyncSettings): SyncResult

    /** Download settings from the cloud for this device. */
    suspend fun downloadSettings(): SyncSettings?

    /** Merge cloud settings with local settings (last-write-wins). */
    suspend fun mergeSettings(cloudSettings: SyncSettings): SyncSettings

    // --- Extension Sync ---

    /** Upload installed extensions to the cloud. */
    suspend fun uploadExtensions(extensions: List<SyncExtension>): SyncResult

    /** Download installed extensions from the cloud. */
    suspend fun downloadExtensions(): List<SyncExtension>

    /** Merge cloud extensions with local extensions. */
    suspend fun mergeExtensions(cloudExtensions: List<SyncExtension>): List<SyncExtension>

    // --- Profile Sync ---

    /** Upload user profile to the cloud. */
    suspend fun uploadProfile(profile: SyncProfile): SyncResult

    /** Download user profile from the cloud. */
    suspend fun downloadProfile(profileId: String): SyncProfile?

    // --- Full Sync ---

    /** Perform a full bidirectional sync of all data. */
    suspend fun fullSync(): SyncResult

    /** Check if sync is needed (based on last sync timestamp). */
    suspend fun isSyncNeeded(): Boolean

    /** Get last sync timestamp. */
    suspend fun getLastSyncTimestamp(): Long

    /** Set auto-sync enabled/disabled. */
    suspend fun setAutoSync(enabled: Boolean)

    /** Check if auto-sync is enabled. */
    suspend fun isAutoSyncEnabled(): Boolean

    /** Observe sync status changes. */
    fun observeSyncStatus(): Flow<SyncStatus>

    /** Observe current sync progress. */
    fun observeSyncProgress(): Flow<Float>

    /** Observe sync errors. */
    fun observeSyncErrors(): Flow<String>
}

/** Sync status for UI observation. */
enum class SyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
    CONFLICT
}