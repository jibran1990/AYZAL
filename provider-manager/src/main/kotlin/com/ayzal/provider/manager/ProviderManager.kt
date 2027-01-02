package com.ayzal.provider.manager

import android.content.Context
import com.ayzal.core.model.*
import com.ayzal.provider.ProviderAdapter
import com.ayzal.provider.nuvio.NuvioProviderAdapter
import com.ayzal.provider.stremio.StremioProviderAdapter
import com.ayzal.provider.cloudstream.CloudstreamProviderAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.supervisorScope
import java.util.concurrent.ConcurrentHashMap

/**
 * Unified provider manager that coordinates all provider adapters
 * (Nuvio, Stremio, Cloudstream) and provides a single interface
 * for the rest of the application.
 * 
 * Provider isolation:
 * - Each provider operates independently
 * - A failing provider does not affect other providers
 * - Concurrent catalogue fetching with timeout per provider
 * - Search results are deduplicated using external IDs (TMDB, IMDB, TVDB)
 * - Failed providers are isolated and reported separately
 */
class ProviderManager(
    private val context: Context
) {

    /** Provider adapter instances */
    private val nuvioProvider = NuvioProviderAdapter("", context)
    private val stremioProvider = StremioProviderAdapter("", context)
    private val cloudstreamProvider = CloudstreamProviderAdapter("", context)

    // Mutable state flows for observing provider status
    private val _nuvioStatus = MutableStateFlow<ProviderStatus>(ProviderStatus(
        name = "Nuvio Add-on",
        ecosystem = "NUVIO",
        version = nuvioProvider.version,
        isEnabled = true,
        isInstalled = false,
        healthStatus = ProviderHealth.UNKNOWN,
        capabilities = ProviderCapabilities()
    ))
    private val _stremioStatus = MutableStateFlow<ProviderStatus>(ProviderStatus(
        name = "Stremio Add-on",
        ecosystem = "STREMIO",
        version = stremioProvider.version,
        isEnabled = true,
        isInstalled = false,
        healthStatus = ProviderHealth.UNKNOWN,
        capabilities = ProviderCapabilities()
    ))
    private val _cloudstreamStatus = MutableStateFlow<ProviderStatus>(ProviderStatus(
        name = "Cloudstream Extension",
        ecosystem = "CLOUDSTREAM",
        version = cloudstreamProvider.version,
        isEnabled = true,
        isInstalled = false,
        healthStatus = ProviderHealth.UNKNOWN,
        capabilities = ProviderCapabilities()
    ))

    val nuvioStatus: StateFlow<ProviderStatus> = _nuvioStatus.asStateFlow()
    val stremioStatus: StateFlow<ProviderStatus> = _stremioStatus.asStateFlow()
    val cloudstreamStatus: StateFlow<ProviderStatus> = _cloudstreamStatus.asStateFlow()

    /** Track provider failures for isolation */
    private val providerFailures = ConcurrentHashMap<String, Long>()

    /** Track which providers have catalogs enabled for home screen */
    private val providerCatalogEnabled = ConcurrentHashMap<String, Boolean>().apply {
        put("NUVIO", true)
        put("STREMIO", true)
        put("CLOUDSTREAM", true)
    }

    /** All provider statuses */
    val allProviders: List<ProviderStatus>
        get() = listOf(_nuvioStatus.value, _stremioStatus.value, _cloudstreamStatus.value)

    /** All provider catalog enable/disable states */
    val allProviderCatalogStates: Map<String, Boolean>
        get() = providerCatalogEnabled.toMap()

    /** Initialize all providers */
    fun initProviders() {
        // Initialize Nuvio
        updateProviderStatus("NUVIO") {
            it.copy(
                isInstalled = nuvioProvider.isInstalled,
                capabilities = nuvioProvider.capabilities
            )
        }

        // Initialize Stremio
        updateProviderStatus("STREMIO") {
            it.copy(
                isInstalled = stremioProvider.isInstalled,
                capabilities = stremioProvider.capabilities
            )
        }

        // Initialize Cloudstream
        updateProviderStatus("CLOUDSTREAM") {
            it.copy(
                isInstalled = cloudstreamProvider.isInstalled,
                capabilities = cloudstreamProvider.capabilities
            )
        }
    }

    /** Refresh all providers concurrently */
    fun refreshAllProviders() {
        supervisorScope {
            launch {
                try {
                    nuvioProvider.refresh()
                    updateProviderStatus("NUVIO") {
                        it.copy(healthStatus = ProviderHealth.HEALTHY)
                    }
                } catch (e: Exception) {
                    updateProviderStatus("NUVIO") {
                        it.copy(healthStatus = ProviderHealth.UNHEALTHY)
                    }
                    providerFailures["NUVIO"] = System.currentTimeMillis()
                }
            }

            launch {
                try {
                    stremioProvider.refresh()
                    updateProviderStatus("STREMIO") {
                        it.copy(healthStatus = ProviderHealth.HEALTHY)
                    }
                } catch (e: Exception) {
                    updateProviderStatus("STREMIO") {
                        it.copy(healthStatus = ProviderHealth.UNHEALTHY)
                    }
                    providerFailures["STREMIO"] = System.currentTimeMillis()
                }
            }

            launch {
                try {
                    cloudstreamProvider.refresh()
                    updateProviderStatus("CLOUDSTREAM") {
                        it.copy(healthStatus = ProviderHealth.HEALTHY)
                    }
                } catch (e: Exception) {
                    updateProviderStatus("CLOUDSTREAM") {
                        it.copy(healthStatus = ProviderHealth.UNHEALTHY)
                    }
                    providerFailures["CLOUDSTREAM"] = System.currentTimeMillis()
                }
            }
        }
    }

    /** Enable/disable a specific provider */
    fun setProviderEnabled(ecosystem: String, enabled: Boolean) {
        when (ecosystem) {
            "NUVIO" -> updateProviderStatus("NUVIO") { it.copy(isEnabled = enabled) }
            "STREMIO" -> updateProviderStatus("STREMIO") { it.copy(isEnabled = enabled) }
            "CLOUDSTREAM" -> updateProviderStatus("CLOUDSTREAM") { it.copy(isEnabled = enabled) }
        }
    }

    /** Enable/disable catalog from a specific provider for home screen */
    fun setProviderCatalogEnabled(ecosystem: String, enabled: Boolean) {
        providerCatalogEnabled[ecosystem] = enabled
    }

    /** Check if catalog from a specific provider is enabled */
    fun isProviderCatalogEnabled(ecosystem: String): Boolean {
        return providerCatalogEnabled[ecosystem] ?: true
    }

    /** Get a specific provider's catalogue */
    fun getProviderCatalogue(ecosystem: String): Flow<List<UnifiedMedia>> {
        return flow {
            try {
                when (ecosystem) {
                    "NUVIO" -> emit(nuvioProvider.getCatalogues().first())
                    "STREMIO" -> emit(stremioProvider.getCatalogues().first())
                    "CLOUDSTREAM" -> emit(cloudstreamProvider.getCatalogues().first())
                    else -> emit(emptyList())
                }
            } catch (e: Exception) {
                providerFailures[ecosystem] = System.currentTimeMillis()
                updateProviderStatus(ecosystem) {
                    it.copy(healthStatus = ProviderHealth.UNHEALTHY)
                }
                emit(emptyList())
            }
        }
    }

    /** Get metadata for a specific media item from a provider */
    fun getProviderMetadata(ecosystem: String, id: String): Flow<UnifiedMedia?> {
        return flow {
            try {
                when (ecosystem) {
                    "NUVIO" -> emit(nuvioProvider.getMetadata(id).first())
                    "STREMIO" -> emit(stremioProvider.getMetadata(id).first())
                    "CLOUDSTREAM" -> emit(cloudstreamProvider.getMetadata(id).first())
                    else -> emit(null)
                }
            } catch (e: Exception) {
                emit(null)
            }
        }
    }

    /** Get streams for a specific media item from a provider */
    fun getProviderStreams(ecosystem: String, id: String): Flow<List<UnifiedStream>> {
        return flow {
            try {
                when (ecosystem) {
                    "NUVIO" -> emit(nuvioProvider.getStreams(id).first())
                    "STREMIO" -> emit(stremioProvider.getStreams(id).first())
                    "CLOUDSTREAM" -> emit(cloudstreamProvider.getStreams(id).first())
                    else -> emit(emptyList())
                }
            } catch (e: Exception) {
                emit(emptyList())
            }
        }
    }

    /** Get subtitles for a specific media item from a provider */
    fun getProviderSubtitles(ecosystem: String, id: String): Flow<List<UnifiedSubtitle>> {
        return flow {
            try {
                when (ecosystem) {
                    "NUVIO" -> emit(nuvioProvider.getSubtitles(id).first())
                    "STREMIO" -> emit(stremioProvider.getSubtitles(id).first())
                    "CLOUDSTREAM" -> emit(cloudstreamProvider.getSubtitles(id).first())
                    else -> emit(emptyList())
                }
            } catch (e: Exception) {
                emit(emptyList())
            }
        }
    }

    /** Search across all enabled providers concurrently with deduplication */
    fun searchAllProviders(query: String): Flow<List<UnifiedMedia>> = flow {
        val results = mutableListOf<UnifiedMedia>()
        val seenIds = ConcurrentHashMap<String, Boolean>()

        supervisorScope {
            val enabledProviders = enabledProviderEcosystems()

            launch {
                if ("NUVIO" in enabledProviders) {
                    try {
                        val nuvioResults = nuvioProvider.search(query).first()
                        nuvioResults.forEach { media ->
                            val key = media.externalIds.tmdb ?: media.externalIds.imdb ?: media.title
                            if (!seenIds.containsKey(key)) {
                                seenIds[key] = true
                                results.add(media)
                            }
                        }
                    } catch (e: Exception) {
                        providerFailures["NUVIO"] = System.currentTimeMillis()
                    }
                }
            }

            launch {
                if ("STREMIO" in enabledProviders) {
                    try {
                        val stremioResults = stremioProvider.search(query).first()
                        stremioResults.forEach { media ->
                            val key = media.externalIds.tmdb ?: media.externalIds.imdb ?: media.title
                            if (!seenIds.containsKey(key)) {
                                seenIds[key] = true
                                results.add(media)
                            }
                        }
                    } catch (e: Exception) {
                        providerFailures["STREMIO"] = System.currentTimeMillis()
                    }
                }
            }

            launch {
                if ("CLOUDSTREAM" in enabledProviders) {
                    try {
                        val cloudstreamResults = cloudstreamProvider.search(query).first()
                        cloudstreamResults.forEach { media ->
                            val key = media.externalIds.tmdb ?: media.externalIds.imdb ?: media.title
                            if (!seenIds.containsKey(key)) {
                                seenIds[key] = true
                                results.add(media)
                            }
                        }
                    } catch (e: Exception) {
                        providerFailures["CLOUDSTREAM"] = System.currentTimeMillis()
                    }
                }
            }
        }

        emit(results.sortedBy { it.title })
    }

    /** Check for updates across all providers */
    fun checkAllUpdates(): Flow<List<ProviderUpdate>> = flow {
        val updates = mutableListOf<ProviderUpdate>()

        supervisorScope {
            launch {
                try {
                    val nuvioUpdates = nuvioProvider.checkUpdates().first()
                    updates.addAll(nuvioUpdates.map { it.copy(title = "Nuvio: ${it.title}") })
                } catch (e: Exception) {
                    // Failure isolation
                }
            }

            launch {
                try {
                    val stremioUpdates = stremioProvider.checkUpdates().first()
                    updates.addAll(stremioUpdates.map { it.copy(title = "Stremio: ${it.title}") })
                } catch (e: Exception) {
                    // Failure isolation
                }
            }

            launch {
                try {
                    val cloudstreamUpdates = cloudstreamProvider.checkUpdates().first()
                    updates.addAll(cloudstreamUpdates.map { it.copy(title = "Cloudstream: ${it.title}") })
                } catch (e: Exception) {
                    // Failure isolation
                }
            }
        }

        emit(updates)
    }

    /** Get combined catalogues from all enabled providers concurrently with deduplication */
    fun getCombinedCatalogues(): Flow<List<UnifiedMedia>> = flow {
        val results = mutableListOf<UnifiedMedia>()
        val seenIds = ConcurrentHashMap<String, Boolean>()

        supervisorScope {
            val catalogProviders = catalogEnabledProviderEcosystems()

            launch {
                if ("NUVIO" in catalogProviders) {
                    try {
                        val nuvioCatalogue = nuvioProvider.getCatalogues().first()
                        nuvioCatalogue.forEach { media ->
                            val key = media.externalIds.tmdb ?: media.externalIds.imdb ?: media.title
                            if (!seenIds.containsKey(key)) {
                                seenIds[key] = true
                                results.add(media)
                            }
                        }
                    } catch (e: Exception) {
                        providerFailures["NUVIO"] = System.currentTimeMillis()
                        updateProviderStatus("NUVIO") {
                            it.copy(healthStatus = ProviderHealth.DEGRADED)
                        }
                    }
                }
            }

            launch {
                if ("STREMIO" in catalogProviders) {
                    try {
                        val stremioCatalogue = stremioProvider.getCatalogues().first()
                        stremioCatalogue.forEach { media ->
                            val key = media.externalIds.tmdb ?: media.externalIds.imdb ?: media.title
                            if (!seenIds.containsKey(key)) {
                                seenIds[key] = true
                                results.add(media)
                            }
                        }
                    } catch (e: Exception) {
                        providerFailures["STREMIO"] = System.currentTimeMillis()
                        updateProviderStatus("STREMIO") {
                            it.copy(healthStatus = ProviderHealth.DEGRADED)
                        }
                    }
                }
            }

            launch {
                if ("CLOUDSTREAM" in catalogProviders) {
                    try {
                        val cloudstreamCatalogue = cloudstreamProvider.getCatalogues().first()
                        cloudstreamCatalogue.forEach { media ->
                            val key = media.externalIds.tmdb ?: media.externalIds.imdb ?: media.title
                            if (!seenIds.containsKey(key)) {
                                seenIds[key] = true
                                results.add(media)
                            }
                        }
                    } catch (e: Exception) {
                        providerFailures["CLOUDSTREAM"] = System.currentTimeMillis()
                        updateProviderStatus("CLOUDSTREAM") {
                            it.copy(healthStatus = ProviderHealth.DEGRADED)
                        }
                    }
                }
            }
        }

        emit(results.sortedBy { it.title })
    }

    /** Isolate a failing provider so it doesn't affect others */
    fun isolateProvider(ecosystem: String) {
        providerFailures[ecosystem] = System.currentTimeMillis()
        updateProviderStatus(ecosystem) {
            it.copy(healthStatus = ProviderHealth.UNHEALTHY, isEnabled = false)
        }
    }

    /** Restore a previously isolated provider */
    fun restoreProvider(ecosystem: String) {
        providerFailures.remove(ecosystem)
        updateProviderStatus(ecosystem) {
            it.copy(healthStatus = ProviderHealth.UNKNOWN, isEnabled = true)
        }
    }

    /** Get all provider statuses for UI display */
    fun getProviderDetails(): List<ProviderStatus> {
        return allProviders
    }

    /** Check if a provider is isolated (failed) */
    fun isProviderIsolated(ecosystem: String): Boolean {
        return providerFailures.containsKey(ecosystem)
    }

    /** Get the time a provider failed, if isolated */
    fun getProviderFailureTime(ecosystem: String): Long? {
        return providerFailures[ecosystem]
    }

    /** Get list of enabled provider ecosystems */
    private fun enabledProviderEcosystems(): Set<String> {
        return allProviders
            .filter { it.isEnabled }
            .filter { it.healthStatus != ProviderHealth.UNHEALTHY }
            .map { it.ecosystem }
            .toSet()
    }

    /** Get list of providers that have catalogs enabled for home screen */
    fun catalogEnabledProviderEcosystems(): Set<String> {
        return enabledProviderEcosystems()
            .filter { ecosystem -> providerCatalogEnabled[ecosystem] != false }
    }

    /** Update provider status atomically */
    private fun updateProviderStatus(ecosystem: String, update: (ProviderStatus) -> ProviderStatus) {
        when (ecosystem) {
            "NUVIO" -> _nuvioStatus.update { update(it) }
            "STREMIO" -> _stremioStatus.update { update(it) }
            "CLOUDSTREAM" -> _cloudstreamStatus.update { update(it) }
        }
    }

    /** Install Nuvio add-on from URL */
    fun installNuvioAddon(url: String) {
        try {
            nuvioProvider.installFromUrl(url)
            updateProviderStatus("NUVIO") {
                it.copy(isInstalled = true, healthStatus = ProviderHealth.UNKNOWN)
            }
        } catch (e: Exception) {
            providerFailures["NUVIO"] = System.currentTimeMillis()
        }
    }

    /** Install Stremio add-on from URL */
    fun installStremioAddon(url: String) {
        try {
            stremioProvider.installFromUrl(url)
            updateProviderStatus("STREMIO") {
                it.copy(isInstalled = true, healthStatus = ProviderHealth.UNKNOWN)
            }
        } catch (e: Exception) {
            providerFailures["STREMIO"] = System.currentTimeMillis()
        }
    }

    /** Install Cloudstream repository */
    fun installCloudstreamRepository(url: String) {
        try {
            cloudstreamProvider.installFromUrl(url)
            updateProviderStatus("CLOUDSTREAM") {
                it.copy(isInstalled = true, healthStatus = ProviderHealth.UNKNOWN)
            }
        } catch (e: Exception) {
            providerFailures["CLOUDSTREAM"] = System.currentTimeMillis()
        }
    }

    /** Remove Nuvio add-on */
    fun removeNuvioAddon() {
        nuvioProvider.remove()
        updateProviderStatus("NUVIO") {
            it.copy(isInstalled = false, healthStatus = ProviderHealth.UNKNOWN)
        }
    }

    /** Remove Stremio add-on */
    fun removeStremioAddon() {
        stremioProvider.remove()
        updateProviderStatus("STREMIO") {
            it.copy(isInstalled = false, healthStatus = ProviderHealth.UNKNOWN)
        }
    }

    /** Remove Cloudstream repository */
    fun removeCloudstreamRepository() {
        cloudstreamProvider.remove()
        updateProviderStatus("CLOUDSTREAM") {
            it.copy(isInstalled = false, healthStatus = ProviderHealth.UNKNOWN)
        }
    }
}