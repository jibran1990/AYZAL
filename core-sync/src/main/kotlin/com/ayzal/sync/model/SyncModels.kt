package com.ayzal.sync.model

import com.ayzal.core.model.UnifiedMedia
import kotlinx.serialization.Serializable
import kotlinx.serialization.serialName

/**
 * Cloud sync data models for cross-device synchronization.
 * 
 * These models are serialized to JSON and synced with a cloud backend
 * (Firebase, Supabase, or custom REST API).
 * 
 * All sync uses last-write-wins conflict resolution based on updatedAt timestamps.
 */

/** Represents a device that can sync with the cloud. */
@Serializable
@serialName("Device")
data class SyncDevice(
    val deviceId: String,          // Unique device identifier
    val deviceName: String,        // Human-readable name (e.g., "Living Room TV")
    val deviceType: DeviceType,    // PHONE, TV, TABLET
    val lastSyncedAt: Long,        // Last successful sync timestamp (ms)
    val isActive: Boolean          // Whether this device is currently active
)

/** Device type enumeration. */
@Serializable
@serialName("DeviceType")
enum class DeviceType {
    @serialName("PHONE") PHONE,
    @serialName("TV") TV,
    @serialName("TABLET") TABLET
}

/** Sync status enumeration. */
@Serializable
@serialName("SyncStatus")
enum class SyncStatus {
    @serialName("SYNCED") SYNCED,
    @serialName("PENDING") PENDING,
    @serialName("CONFLICT") CONFLICT,
    @serialName("ERROR") ERROR
}

/**
 * Playback position record for cross-device resume.
 * 
 * When a user watches content on one device, the position is synced to the cloud.
 * When they open the same content on another device, they can resume from where
 * they left off.
 */
@Serializable
@serialName("PlaybackPosition")
data class PlaybackPosition(
    val mediaId: String,           // UnifiedMedia id
    val mediaTitle: String,        // Title for display
    val mediaType: String,         // "MOVIE" or "TV_SHOW"
    val providerId: String,        // Provider ecosystem (NUVIO, STREMIO, CLOUDSTREAM)
    val providerName: String,      // Human-readable provider name
    val positionMs: Long,          // Current playback position in milliseconds
    val durationMs: Long,          // Total duration in milliseconds
    val deviceId: String,          // Device where this position was recorded
    val deviceName: String,        // Device name
    val updatedAt: Long,           // Last update timestamp (ms)
    val season: Int? = null,       // Season number for TV shows
    val episode: Int? = null,      // Episode number for TV shows
    val isCompleted: Boolean = false, // Whether the content was fully watched
    val resumePrompt: Boolean = true  // Whether to show resume prompt
)

/**
 * Settings record for cross-device sync.
 * 
 * User preferences that should be the same on all devices.
 */
@Serializable
@serialName("Settings")
data class SyncSettings(
    val deviceId: String,
    val theme: String,             // "ayzaal", "dark", "cinematic"
    val language: String,          // "en", "es", "fr", etc.
    val defaultSubtitleLanguage: String,
    val defaultAudioLanguage: String,
    val playbackQuality: String,   // "Poor", "Fair", "Good", "HD", "FULL_HD", "UHD"
    val autoPlayNext: Boolean,
    val skipIntro: Boolean,
    val skipOutro: Boolean,
    val updatedAt: Long
)

/**
 * Extension/provider record for cross-device sync.
 * 
 * Tracks which providers are installed on each device so they can be
 * automatically installed on other devices.
 */
@Serializable
@serialName("Extension")
data class SyncExtension(
    val extensionId: String,       // Unique extension identifier
    val extensionName: String,     // Human-readable name
    val ecosystem: String,         // "NUVIO", "STREMIO", "CLOUDSTREAM"
    val addonUrl: String?,         // Add-on manifest URL (Nuvio/Stremio)
    val repositoryUrl: String?,    // Repository URL (Cloudstream)
    val isEnabled: Boolean,
    val version: String?,
    val deviceId: String,          // Device where this extension is installed
    val updatedAt: Long
)

/**
 * Profile sync record.
 * 
 * User profiles and their watch history/watchlist synced across devices.
 */
@Serializable
@serialName("Profile")
data class SyncProfile(
    val profileId: String,
    val profileName: String,
    val isKidsProfile: Boolean,
    val avatarId: String,
    val watchHistory: List<SyncPlaybackHistory>,
    val watchlist: List<SyncWatchlistItem>,
    val updatedAt: Long
)

@Serializable
@serialName("PlaybackHistory")
data class SyncPlaybackHistory(
    val mediaId: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long,
    val completedAt: Long?,
    val deviceId: String
)

@Serializable
@serialName("WatchlistItem")
data class SyncWatchlistItem(
    val mediaId: String,
    val title: String,
    val mediaType: String,
    val addedAt: Long,
    val deviceId: String
)

/**
 * Sync response from cloud server.
 */
@Serializable
@serialName("SyncResponse")
data class SyncResponse(
    val status: SyncStatus,
    val serverTimestamp: Long,
    val conflicts: List<SyncConflict>?,
    val message: String?
)

@Serializable
@serialName("SyncConflict")
data class SyncConflict(
    val entityType: String,        // "playback", "settings", "extension", "profile"
    val entityId: String,
    val localValue: String?,       // JSON of local version
    val remoteValue: String?,      // JSON of remote version
    val resolvedValue: String?     // JSON of resolved version (if auto-resolved)
)

/**
 * Local sync state stored in DataStore.
 */
@Serializable
@serialName("LocalSyncState")
data class LocalSyncState(
    val lastSyncTimestamp: Long = 0,
    val syncIntervalMinutes: Int = 30,
    val autoSyncEnabled: Boolean = true,
    val syncOnWifiOnly: Boolean = true,
    val deviceId: String = "",
    val deviceName: String = "",
    val deviceType: String = "PHONE"
)

/**
 * Result of a sync operation.
 */
@Serializable
@serialName("SyncResult")
data class SyncResult(
    val success: Boolean,
    val syncedEntities: Int,
    val errors: List<String>,
    val message: String?
)