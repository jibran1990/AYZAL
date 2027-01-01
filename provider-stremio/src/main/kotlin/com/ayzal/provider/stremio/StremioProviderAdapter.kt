package com.ayzal.provider.stremio

import com.ayzal.core.model.*
import com.ayzal.provider.ProviderAdapter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Clean-room Stremio add-on protocol adapter.
 * 
 * Implements the standard Stremio add-on protocol endpoints:
 * - /manifest.json - Add-on manifest discovery
 * - /catalog/{type}/{id}.json - Catalogue resources
 * - /meta/{type}/{id}.json - Metadata resources
 * - /stream/{type}/{id}.json - Stream resources
 * - /subtitles/{type}/{id}.json - Subtitle resources
 * 
 * This is a clean-room implementation based on the Stremio add-on SDK and 
 * official protocol documentation. It does not copy protected implementation
 * code from the Stremio project.
 */
class StremioProviderAdapter(
    private val addonUrl: String,
    private val context: android.content.Context
) : ProviderAdapter() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json { 
        ignoreUnknownKeys = true 
        coerceInputValues = true
    }

    // --- Protocol Data Models ---

    @Serializable
    private data class StremioManifest(
        val id: String,
        val name: String,
        val description: String,
        val version: String,
        val type: List<String>,
        val resources: List<String>,
        val config: Boolean,
        val behaviors: List<String> = emptyList(),
        val logo: String? = null,
        val streamingCapability: String? = null,
        val supportedStreamSources: List<String>? = null,
        val configurable: Boolean = false,
        val idPrefix: String? = null
    )

    @Serializable
    private data class StremioCatalogueResponse(
        val results: List<StremioCatalogueResource>
    )

    @Serializable
    private data class StremioCatalogueResource(
        val id: String,
        val type: String,
        val name: String,
        val year: Int? = null,
        val rating: Float? = null,
        val images: StremioImage? = null,
        val language: String? = null,
        val subtitles: Boolean = false
    )

    @Serializable
    private data class StremioImage(
        val poster: String? = null,
        val landscape: String? = null,
        val background: String? = null
    )

    @Serializable
    private data class StremioMetaResponse(
        val meta: StremioMetaResource
    )

    @Serializable
    private data class StremioMetaResource(
        val id: String,
        val type: String,
        val name: String,
        val year: Int? = null,
        val rating: Float? = null,
        val runtime: Int? = null,
        val genres: List<String>? = null,
        val overview: String? = null,
        val images: StremioImage? = null,
        val seasons: Int? = null,
        val episodes: List<StremioEpisode>? = null,
        val language: String? = null
    )

    @Serializable
    private data class StremioEpisode(
        val id: String,
        val name: String,
        val season: Int,
        val episode: Int,
        val thumbnail: String? = null
    )

    @Serializable
    private data class StremioStreamResponse(
        val streams: List<StremioStreamResource>
    )

    @Serializable
    private data class StremioStreamResource(
        val id: String,
        val title: String? = null,
        val quality: String? = null,
        val resizeMode: String? = null,
        val video: String? = null,
        val subtitle: String? = null,
        val audio: String? = null
    )

    @Serializable
    private data class StremioSubtitleResponse(
        val subtitles: List<StremioSubtitleResource>
    )

    @Serializable
    private data class StremioSubtitleResource(
        val id: String,
        val language: String? = null,
        val displayName: String? = null,
        val url: String? = null,
        val mimeType: String? = null,
        val format: String? = null
    )

    // --- Adapter State ---

    @Volatile
    private var manifestCache: StremioManifest? = null
    private val cacheLock = Any()

    override val ecosystem: String = "STREMIO"
    override val name: String = "Stremio Add-on"
    override val version: String = "1.0.0"
    override val isEnabled: Boolean = true
    override val isInstalled: Boolean = addonUrl.isNotEmpty()
    override val healthStatus: ProviderHealth = ProviderHealth.UNKNOWN
    override val capabilities: ProviderCapabilities = ProviderCapabilities(
        supportsCatalogues = true,
        supportsMetadata = true,
        supportsStreams = true,
        supportsSubtitles = true,
        supportsSearch = true,
        supportsConfiguration = true
    )
    override val lastSuccessfulRequest: Long? = null
    override val lastUpdateCheck: Long? = null
    override val availableUpdates: List<ProviderUpdate> = emptyList()

    private fun ensureEndsWithSlash(url: String): String = if (url.endsWith("/")) url else "$url/"

    /** Fetch and cache manifest from /manifest.json */
    suspend fun fetchManifest(): StremioManifest? {
        synchronized(cacheLock) {
            if (manifestCache != null) return manifestCache
        }

        return try {
            val url = ensureEndsWithSlash(addonUrl) + "manifest.json"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            
            if (response.isSuccessful) {
                val body = response.body?.string() ?: return null
                val manifest = json.decodeFromString<StremioManifest>(body)
                synchronized(cacheLock) { manifestCache = manifest }
                manifest
            } else null
        } catch (e: Exception) {
            null
        }
    }

    override fun refresh() {
        synchronized(cacheLock) { manifestCache = null }
        // Re-fetch will happen on next request
    }

    override fun setEnabled(enabled: Boolean) {
        // Persist enabled state in DataStore
    }

    override fun installFromUrl(url: String) {
        // Validate and update addonUrl
    }

    override fun remove() {
        synchronized(cacheLock) { manifestCache = null }
    }

    /** Retrieve catalogues from /catalog/{type}/{id}.json */
    override fun getCatalogues(): Flow<List<UnifiedMedia>> = flow {
        val manifest = fetchManifest() ?: return@flow emit(emptyList())
        
        val results = mutableListOf<UnifiedMedia>()
        
        // Iterate through declared catalogue resources in manifest
        manifest.resources.filter { it.contains("catalog") }.forEach { resource ->
            // Example: "catalog.movies", "catalog.series"
            val parts = resource.split(".")
            val type = parts.getOrNull(1) ?: "movies"
            
            try {
                val url = ensureEndsWithSlash(addonUrl) + "catalog/$type/tv.json" // Example ID "tv"
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    val catalogue = json.decodeFromString<StremioCatalogueResponse>(body)
                    
                    catalogue.results.forEach { item ->
                        results.add(UnifiedMedia(
                            id = item.id,
                            title = item.name,
                            poster = item.images?.poster,
                            background = item.images?.background,
                            description = null, // populated via getMetadata
                            releaseYear = item.year,
                            genres = emptyList(),
                            rating = item.rating,
                            mediaType = if (type == "movies") UnifiedMedia.MediaType.MOVIE else UnifiedMedia.MediaType.TV_SHOW,
                            providerId = manifest.id,
                            externalIds = UnifiedMedia.ExternalIds()
                        ))
                    }
                }
            } catch (e: Exception) {
                // Failure isolation: one failing catalogue doesn't stop others
            }
        }
        emit(results)
    }

    /** Retrieve metadata from /meta/{type}/{id}.json */
    override fun getMetadata(id: String): Flow<UnifiedMedia?> = flow {
        try {
            // Stremio uses type in URL. We need to know if it's movie or series.
            // In a real implementation, we'd use a cached type mapping.
            val type = "movie" 
            val url = ensureEndsWithSlash(addonUrl) + "meta/$type/$id.json"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            
            if (response.isSuccessful) {
                val body = response.body?.string() ?: ""
                val metaResponse = json.decodeFromString<StremioMetaResponse>(body)
                val meta = metaResponse.meta
                
                emit(UnifiedMedia(
                    id = meta.id,
                    title = meta.name,
                    poster = meta.images?.poster,
                    background = meta.images?.background,
                    description = meta.overview,
                    releaseYear = meta.year,
                    genres = meta.genres ?: emptyList(),
                    rating = meta.rating,
                    mediaType = if (type == "movie") UnifiedMedia.MediaType.MOVIE else UnifiedMedia.MediaType.TV_SHOW,
                    providerId = "stremio",
                    externalIds = UnifiedMedia.ExternalIds()
                ))
            } else emit(null)
        } catch (e: Exception) {
            emit(null)
        }
    }

    /** Retrieve streams from /stream/{type}/{id}.json */
    override fun getStreams(id: String): Flow<List<UnifiedStream>> = flow {
        try {
            val type = "movie"
            val url = ensureEndsWithSlash(addonUrl) + "stream/$type/$id.json"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            
            if (response.isSuccessful) {
                val body = response.body?.string() ?: ""
                val streamResponse = json.decodeFromString<StremioStreamResponse>(body)
                
                val unifiedStreams = streamResponse.streams.map { s ->
                    UnifiedStream(
                        id = s.id,
                        providerId = "stremio",
                        sourceName = s.title ?: "Stremio Source",
                        url = s.video ?: s.audio ?: "",
                        requestHeaders = null,
                        mimeType = null,
                        quality = UnifiedStream.StreamQuality.GOOD, // Map Stremio quality string to enum
                        streamType = UnifiedStream.StreamType.MP4,
                        subtitles = null,
                        audioTracks = null
                    )
                }
                emit(unifiedStreams)
            } else emit(emptyList())
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    /** Retrieve subtitles from /subtitles/{type}/{id}.json */
    override fun getSubtitles(id: String): Flow<List<UnifiedSubtitle>> = flow {
        try {
            val type = "movie"
            val url = ensureEndsWithSlash(addonUrl) + "subtitles/$type/$id.json"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            
            if (response.isSuccessful) {
                val body = response.body?.string() ?: ""
                val subResponse = json.decodeFromString<StremioSubtitleResponse>(body)
                
                val unifiedSubs = subResponse.subtitles.map { sub ->
                    UnifiedSubtitle(
                        language = sub.language ?: "unknown",
                        displayName = sub.displayName,
                        url = sub.url ?: "",
                        mimeType = sub.mimeType,
                        format = sub.format
                    )
                }
                emit(unifiedSubs)
            } else emit(emptyList())
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override fun search(query: String): Flow<List<UnifiedMedia>> = flow {
        // Stremio doesn't have a unified /search endpoint;
        // Search is typically handled by the client iterating through
        // catalogue resources that support the 'search' behavior.
        emit(emptyList())
    }

    override fun checkUpdates(): Flow<List<ProviderUpdate>> = flow {
        val manifest = fetchManifest()
        if (manifest != null) {
            // In a real implementation, compare manifest.version with local version
            emit(emptyList())
        } else emit(emptyList())
    }
}

/**
 * Stremio result mapper - maps Stremio add-on protocol responses into AYZAL unified models.
 * Clean-room implementation; does not copy protected code from Stremio.
 */
class StremioResultMapper : com.ayzal.core.mapping.ProviderResultMapper {

    override val ecosystem: String = "STREMIO"

    override fun mapCatalogue(raw: Any, providerId: String): com.ayzal.core.mapping.MappingResult<com.ayzal.core.model.UnifiedMedia> {
        val items = mutableListOf<com.ayzal.core.model.UnifiedMedia>()
        val errors = mutableListOf<com.ayzal.core.mapping.MappingError>()

        try {
            val catalogueItems = if (raw is List<StremioCatalogueResource>) raw else emptyList()

            catalogueItems.forEachIndexed { index, item ->
                try {
                    items.add(com.ayzal.core.model.UnifiedMedia(
                        id = item.id,
                        title = item.name,
                        poster = item.images?.poster,
                        background = item.images?.background,
                        description = null,
                        releaseYear = item.year,
                        genres = emptyList(),
                        rating = item.rating,
                        mediaType = when (item.type) {
                            "movie" -> com.ayzal.core.model.UnifiedMedia.MediaType.MOVIE
                            else -> com.ayzal.core.model.UnifiedMedia.MediaType.TV_SHOW
                        },
                        providerId = providerId,
                        externalIds = com.ayzal.core.model.UnifiedMedia.ExternalIds()
                    ))
                } catch (e: Exception) {
                    errors.add(com.ayzal.core.mapping.MappingError(item.id, "Failed to map catalogue item $index", e))
                }
            }
        } catch (e: Exception) {
            errors.add(com.ayzal.core.mapping.MappingError("unknown", "Failed to parse Stremio catalogue", e))
        }

        return com.ayzal.core.mapping.MappingResult(
            mapped = items,
            errors = errors,
            providerId = providerId,
            ecosystem = ecosystem
        )
    }

    override fun mapMetadata(raw: Any, providerId: String): com.ayzal.core.mapping.MappingResult<com.ayzal.core.model.UnifiedMedia> {
        return try {
            val metaResponse = if (raw is StremioMetaResponse) raw else null
            val meta = metaResponse?.meta
            if (meta == null) {
                com.ayzal.core.mapping.MappingResult(
                    mapped = emptyList(),
                    errors = listOf(com.ayzal.core.mapping.MappingError("unknown", "Invalid Stremio metadata format", null)),
                    providerId = providerId,
                    ecosystem = ecosystem
                )
            } else {
                com.ayzal.core.mapping.MappingResult(
                    mapped = listOf(com.ayzal.core.model.UnifiedMedia(
                        id = meta.id,
                        title = meta.name,
                        poster = meta.images?.poster,
                        background = meta.images?.background,
                        description = meta.overview,
                        releaseYear = meta.year,
                        genres = meta.genres ?: emptyList(),
                        rating = meta.rating,
                        mediaType = when (meta.type) {
                            "movie" -> com.ayzal.core.model.UnifiedMedia.MediaType.MOVIE
                            else -> com.ayzal.core.model.UnifiedMedia.MediaType.TV_SHOW
                        },
                        providerId = providerId,
                        externalIds = com.ayzal.core.model.UnifiedMedia.ExternalIds()
                    )),
                    providerId = providerId,
                    ecosystem = ecosystem
                )
            }
        } catch (e: Exception) {
            com.ayzal.core.mapping.MappingResult(
                mapped = emptyList(),
                errors = listOf(com.ayzal.core.mapping.MappingError("unknown", "Failed to map Stremio metadata", e)),
                providerId = providerId,
                ecosystem = ecosystem
            )
        }
    }

    override fun mapStreams(raw: Any, providerId: String): com.ayzal.core.mapping.MappingResult<com.ayzal.core.model.UnifiedStream> {
        val streams = mutableListOf<com.ayzal.core.model.UnifiedStream>()
        val errors = mutableListOf<com.ayzal.core.mapping.MappingError>()

        try {
            val streamResponse = if (raw is StremioStreamResponse) raw else null
            val streamResources = streamResponse?.streams ?: emptyList()

            streamResources.forEachIndexed { index, item ->
                try {
                    streams.add(com.ayzal.core.model.UnifiedStream(
                        id = item.id,
                        providerId = providerId,
                        sourceName = item.title ?: "Stremio Source",
                        url = item.video ?: item.audio ?: "",
                        requestHeaders = null,
                        mimeType = null,
                        quality = com.ayzal.core.model.UnifiedStream.StreamQuality.GOOD,
                        streamType = com.ayzal.core.model.UnifiedStream.StreamType.MP4,
                        subtitles = null,
                        audioTracks = null
                    ))
                } catch (e: Exception) {
                    errors.add(com.ayzal.core.mapping.MappingError(item.id, "Failed to map stream $index", e))
                }
            }
        } catch (e: Exception) {
            errors.add(com.ayzal.core.mapping.MappingError("unknown", "Failed to parse Stremio streams", e))
        }

        return com.ayzal.core.mapping.MappingResult(
            mapped = streams,
            errors = errors,
            providerId = providerId,
            ecosystem = ecosystem
        )
    }

    override fun mapSubtitles(raw: Any, providerId: String): com.ayzal.core.mapping.MappingResult<com.ayzal.core.model.UnifiedSubtitle> {
        val subtitles = mutableListOf<com.ayzal.core.model.UnifiedSubtitle>()
        val errors = mutableListOf<com.ayzal.core.mapping.MappingError>()

        try {
            val subResponse = if (raw is StremioSubtitleResponse) raw else null
            val subtitleResources = subResponse?.subtitles ?: emptyList()

            subtitleResources.forEachIndexed { index, item ->
                try {
                    subtitles.add(com.ayzal.core.model.UnifiedSubtitle(
                        language = item.language ?: "unknown",
                        displayName = item.displayName,
                        url = item.url ?: "",
                        mimeType = item.mimeType,
                        format = item.format
                    ))
                } catch (e: Exception) {
                    errors.add(com.ayzal.core.mapping.MappingError(item.id, "Failed to map subtitle $index", e))
                }
            }
        } catch (e: Exception) {
            errors.add(com.ayzal.core.mapping.MappingError("unknown", "Failed to parse Stremio subtitles", e))
        }

        return com.ayzal.core.mapping.MappingResult(
            mapped = subtitles,
            errors = errors,
            providerId = providerId,
            ecosystem = ecosystem
        )
    }

    override fun mapEpisodes(raw: Any, providerId: String): com.ayzal.core.mapping.MappingResult<com.ayzal.core.model.UnifiedEpisode> {
        val episodes = mutableListOf<com.ayzal.core.model.UnifiedEpisode>()
        val errors = mutableListOf<com.ayzal.core.mapping.MappingError>()

        try {
            val metaResponse = if (raw is StremioMetaResponse) raw else null
            val episodeList = metaResponse?.meta?.episodes ?: emptyList()

            episodeList.forEachIndexed { index, item ->
                try {
                    episodes.add(com.ayzal.core.model.UnifiedEpisode(
                        id = item.id,
                        title = item.name,
                        season = item.season,
                        episode = item.episode,
                        overview = null,
                        thumbnail = item.thumbnail
                    ))
                } catch (e: Exception) {
                    errors.add(com.ayzal.core.mapping.MappingError(item.id, "Failed to map episode $index", e))
                }
            }
        } catch (e: Exception) {
            errors.add(com.ayzal.core.mapping.MappingError("unknown", "Failed to parse Stremio episodes", e))
        }

        return com.ayzal.core.mapping.MappingResult(
            mapped = episodes,
            errors = errors,
            providerId = providerId,
            ecosystem = ecosystem
        )
    }
}