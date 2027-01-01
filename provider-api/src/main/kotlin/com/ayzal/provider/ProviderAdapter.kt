package com.ayzal.provider

import com.ayzal.core.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

/**
 * Interface for all provider adapters (Nuvio, Stremio, Cloudstream).
 * Each adapter must implement this interface to integrate with the unified AYZAL system.
 */
public interface ProviderAdapter {

    /** Ecosystem identifier (NUVIO, STREMIO, CLOUDSTREAM) */
    val ecosystem: String

    /** Provider name as declared by the add-on/extension */
    val name: String

    /** Provider version */
    val version: String

    /** Whether the provider is enabled/active */
    val isEnabled: Boolean

    /** Whether the provider is installed */
    val isInstalled: Boolean

    /** Current health status */
    val healthStatus: ProviderHealth

    /** Supported capabilities */
    val capabilities: ProviderCapabilities

    /** Last successful request timestamp */
    val lastSuccessfulRequest: Long?

    /** Last update check timestamp */
    val lastUpdateCheck: Long?

    /** Available updates */
    val availableUpdates: List<ProviderUpdate>

    /** Refresh provider state */
    fun refresh()

    /** Enable/disable provider */
    fun setEnabled(enabled: Boolean)

    /** Install add-on/extension from URL */
    fun installFromUrl(url: String)

    /** Remove/add-on/extension */
    fun remove()

    /** Get catalogues from the provider */
    fun getCatalogues(): Flow<List<UnifiedMedia>>

    /** Get metadata for a specific media item */
    fun getMetadata(id: String): Flow<UnifiedMedia?>

    /** Get streams for a specific media item */
    fun getStreams(id: String): Flow<List<UnifiedStream>>

    /** Get subtitles for a specific media item */
    fun getSubtitles(id: String): Flow<List<UnifiedSubtitle>>

    /** Search across the provider's catalogue */
    fun search(query: String): Flow<List<UnifiedMedia>>

    /** Check for updates */
    fun checkUpdates(): Flow<List<ProviderUpdate>>
}

/** Provider health status */
enum class ProviderHealth { HEALTHY, DEGRADED, UNHEALTHY, UNKNOWN }

/** Provider capabilities */
@Serializable
data class ProviderCapabilities(
    val supportsCatalogues: Boolean = false,
    val supportsMetadata: Boolean = false,
    val supportsStreams: Boolean = false,
    val supportsSubtitles: Boolean = false,
  val supportsSearch: Boolean = false,
    val supportsConfiguration: Boolean = false
)

/** Provider update information */
@Serializable
data class ProviderUpdate(
    val title: String,
    val currentVersion: String,
    val availableVersion: String,
    val releaseNotes: String?,
    val mandatory: Boolean = false
)

/** Provider status summary */
@Serializable
data class ProviderStatus(
    val name: String,
    val ecosystem: String,
    val version: String,
    val isEnabled: Boolean,
    val isInstalled: Boolean,
    val healthStatus: ProviderHealth,
    val capabilities: ProviderCapabilities
)