package com.ayzal.core.mapping

import com.ayzal.core.model.UnifiedAudioTrack
import com.ayzal.core.model.UnifiedEpisode
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedStream
import com.ayzal.core.model.UnifiedSubtitle

/**
 * Result of mapping provider data to unified models.
 * 
 * @property mapped The successfully mapped unified media items
 * @property errors Any mapping errors that occurred
 * @property providerId The source provider identifier
 * @property ecosystem The source ecosystem (NUVIO, STREMIO, CLOUDSTREAM)
 */
data class MappingResult<T>(
    val mapped: List<T>,
    val errors: List<MappingError> = emptyList(),
    val providerId: String = "",
    val ecosystem: String = ""
)

/**
 * Represents a mapping error for a specific item.
 */
data class MappingError(
    val sourceId: String,
    val error: String,
    val exception: Exception? = null
)

/**
 * Duplicate detection result after merging results from multiple providers.
 * 
 * @property items Deduplicated unified media items
 * @property duplicatesRemoved Number of duplicate items removed
 * @property mergedFrom Map of unified media ID to list of source provider IDs
 */
data class DedupResult(
    val items: List<UnifiedMedia>,
    val duplicatesRemoved: Int,
    val mergedFrom: Map<String, List<String>>
)

/**
 * Duplicate detection engine for unified media items.
 * 
 * Matching priority:
 * 1. External IDs (TMDB, IMDB, TVDB, Trakt) - exact match
 * 2. Title + Year + MediaType - fuzzy match
 * 3. Title only - last resort
 */
class DuplicateDetector {

    /**
     * Deduplicate a list of unified media items.
     * 
     * Items are merged by matching on external IDs first, then by title+year+type.
     * The first occurrence is kept as the canonical item.
     */
    fun deduplicate(items: List<UnifiedMedia>): DedupResult {
        val mergedFrom = mutableMapOf<String, MutableList<String>>()
        val result = mutableListOf<UnifiedMedia>()
        val seenKeys = mutableMapOf<String, Int>() // key -> index in result

        items.forEach { item ->
            val key = computeDedupKey(item)

            if (seenKeys.containsKey(key)) {
                val existingIndex = seenKeys[key]!!
                val existing = result[existingIndex]
                // Merge provider info - add this provider to the merged list
                val providerList = mergedFrom.getOrPut(existing.id) { mutableListOf() }
                if (!providerList.contains(item.providerId)) {
                    providerList.add(item.providerId)
                }
                mergedFrom[existing.id] = providerList
            } else {
                seenKeys[key] = result.size
                result.add(item)
                mergedFrom[item.id] = mutableListOf(item.providerId)
            }
        }

        return DedupResult(
            items = result,
            duplicatesRemoved = items.size - result.size,
            mergedFrom = mergedFrom.mapValues { it.value.toList() }
        )
    }

    /**
     * Compute a deduplication key for a unified media item.
     * Uses external IDs if available, otherwise falls back to title+year+type.
     */
    private fun computeDedupKey(item: UnifiedMedia): String {
        val externalIds = item.externalIds
        val idParts = mutableListOf<String>()

        // Priority 1: External IDs
        if (externalIds.tmdb?.isNotEmpty() == true) {
            idParts.add("tmdb:${externalIds.tmdb}")
        }
        if (externalIds.imdb?.isNotEmpty() == true) {
            idParts.add("imdb:${externalIds.imdb}")
        }
        if (externalIds.tvdb?.isNotEmpty() == true) {
            idParts.add("tvdb:${externalIds.tvdb}")
        }
        if (externalIds.trakt?.isNotEmpty() == true) {
            idParts.add("trakt:${externalIds.trakt}")
        }

        if (idParts.isNotEmpty()) {
            return idParts.joinToString(",")
        }

        // Priority 2: Title + Year + MediaType
        val titleKey = item.title.lowercase().trim().replace(Regex("\\s+"), " ")
        val yearKey = item.releaseYear?.toString() ?: "unknown"
        val typeKey = item.mediaType.name.lowercase()

        return "title:$titleKey|year:$yearKey|type:$typeKey"
    }

    /**
     * Check if two items are duplicates based on external IDs.
     */
    fun areDuplicates(item1: UnifiedMedia, item2: UnifiedMedia): Boolean {
        val ext1 = item1.externalIds
        val ext2 = item2.externalIds

        // Match on any shared external ID
        if (ext1.tmdb != null && ext1.tmdb == ext2.tmdb) return true
        if (ext1.imdb != null && ext1.imdb == ext2.imdb) return true
        if (ext1.tvdb != null && ext1.tvdb == ext2.tvdb) return true
        if (ext1.trakt != null && ext1.trakt == ext2.trakt) return true

        // Match on title + year + type
        return item1.title.lowercase() == item2.title.lowercase() &&
            item1.releaseYear == item2.releaseYear &&
            item1.mediaType == item2.mediaType
    }
}

/**
 * Base interface for all provider result mappers.
 * 
 * Each provider adapter must implement this interface to map its
 * raw results into the common AYZAL unified models.
 */
interface ProviderResultMapper {

    /** The ecosystem this mapper belongs to */
    val ecosystem: String

    /** Map raw catalogue results to unified media */
    fun mapCatalogue(raw: Any, providerId: String): MappingResult<UnifiedMedia>

    /** Map raw metadata result to unified media */
    fun mapMetadata(raw: Any, providerId: String): MappingResult<UnifiedMedia>

    /** Map raw stream results to unified streams */
    fun mapStreams(raw: Any, providerId: String): MappingResult<UnifiedStream>

    /** Map raw subtitle results to unified subtitles */
    fun mapSubtitles(raw: Any, providerId: String): MappingResult<UnifiedSubtitle>

    /** Map raw episode results to unified episodes */
    fun mapEpisodes(raw: Any, providerId: String): MappingResult<UnifiedEpisode>
}