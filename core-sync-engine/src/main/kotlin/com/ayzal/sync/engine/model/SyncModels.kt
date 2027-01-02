package com.ayzal.sync.engine.model

import com.ayzal.core.model.UnifiedMedia
import kotlinx.serialization.Serializable

/**
 * Sync entity types.
 * 
 * Represents the different types of data that can be synchronized
 * between devices via the cloud.
 */
enum class SyncEntityType {
    PLAYBACK_POSITION,
    WATCH_HISTORY,
    MY_LIST,
    PROVIDER_CONFIG,
    EXTENSION_CONFIG,
    PROFILE_SETTINGS,
    USER_PREFERENCES
}

/**
 * Sync operation type.
 */
enum class SyncOperation {
    CREATE,
    UPDATE,
    DELETE
}

/**
 * Sync entity - represents a piece of data to be synchronized.
 */
@Serializable
data class SyncEntity(
    val entityId: String,
    val entityType: SyncEntityType,
    val operation: SyncOperation,
    val data: String, // JSON serialized data
    val version: Int,
    val lastModifiedAt: Long,
    val deviceId: String,
    val checksum: String?
)

/**
 * Sync result for a single entity.
 */
@Serializable
data class SyncEntityResult(
    val entityId: String,
    val entityType: SyncEntityType,
    val success: Boolean,
    val error: String?,
    val serverVersion: Int?
)

/**
 * Sync batch result.
 */
@Serializable
data class SyncBatchResult(
    val batchId: String,
    val totalEntities: Int,
    val successfulEntities: Int,
    val failedEntities: Int,
    val conflicts: List<SyncConflict>,
    val errors: List<String>,
    val completedAt: Long
)

/**
 * Sync conflict - represents a conflict between local and server data.
 */
@Serializable
data class SyncConflict(
    val entityId: String,
    val entityType: SyncEntityType,
    val localData: String,
    val serverData: String,
    val localVersion: Int,
    val serverVersion: Int,
    val localLastModified: Long,
    val serverLastModified: Long,
    val resolution: SyncConflictResolution? = null
)

/**
 * Conflict resolution strategy.
 */
enum class SyncConflictResolution {
    SERVER_WINS,
    LOCAL_WINS,
    NEWEST_WINS,
    MANUAL
}

/**
 * Playback position sync data.
 */
@Serializable
data class PlaybackPositionSync(
    val mediaId: String,
    val mediaTitle: String,
    val mediaType: String, // "MOVIE" or "TV_SHOW"
    val providerId: String,
    val providerName: String,
    val positionMs: Long,
    val durationMs: Long,
    val season: Int?,
    val episode: Int?,
    val isCompleted: Boolean,
    val lastWatchedAt: Long,
    val deviceId: String,
    val deviceName: String
)

/**
 * Watch history entry sync data.
 */
@Serializable
data class WatchHistorySync(
    val mediaId: String,
    val mediaTitle: String,
    val mediaType: String,
    val providerId: String,
    val positionMs: Long,
    val durationMs: Long,
    val season: Int?,
    val episode: Int?,
    val isCompleted: Boolean,
    val watchedAt: Long,
    val deviceId: String
)

/**
 * My List entry sync data.
 */
@Serializable
data class MyListSync(
    val mediaId: String,
    val mediaTitle: String,
    val mediaType: String,
    val providerId: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseYear: Int?,
    val genres: List<String>,
    val rating: Float?,
    val addedAt: Long,
    val deviceId: String
)

/**
 * Provider configuration sync data.
 * 
 * Non-sensitive configuration only - credentials are stored separately
 * with encryption.
 */
@Serializable
data class ProviderConfigSync(
    val providerId: String,
    val providerName: String,
    val providerType: String, // "NUVIO", "STREMIO", "CLOUDSTREAM"
    val addonUrl: String?,
    val repositoryUrl: String?,
    val isEnabled: Boolean,
    val capabilities: String, // JSON serialized
    val lastRefreshed: Long?,
    val deviceId: String
)

/**
 * Extension configuration sync data.
 */
@Serializable
data class ExtensionConfigSync(
    val extensionId: String,
    val extensionName: String,
    val ecosystem: String, // "NUVIO", "STREMIO", "CLOUDSTREAM"
    val version: String?,
    val isEnabled: Boolean,
    val configuration: String?, // JSON serialized config
    val catalogueUrls: List<String>,
    val lastUpdated: Long?,
    val deviceId: String
)

/**
 * User preferences sync data.
 */
@Serializable
data class UserPreferenceSync(
    val preferenceKey: String,
    val preferenceValue: String,
    val preferenceType: String, // "STRING", "INT", "BOOLEAN", "FLOAT"
    val deviceId: String
)

/**
 * Sync status.
 */
enum class SyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    SYNC_ERROR,
    CONFLICT_DETECTED,
    OFFLINE
}

/**
 * Sync session information.
 */
@Serializable
data class SyncSession(
    val sessionId: String,
    val accountId: String,
    val deviceId: String,
    val startedAt: Long,
    val completedAt: Long?,
    val status: SyncStatus,
    val entitiesSynced: Int,
    val conflictsResolved: Int,
    val errors: List<String>
)