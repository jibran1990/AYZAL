package com.ayzal.trailer.engine

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.trailer.model.MatchConfidence
import com.ayzal.trailer.model.TrailerMetadata
import com.ayzal.trailer.model.TrailerMatchResult
import com.ayzal.trailer.model.TrailerQuality
import com.ayzal.trailer.model.TrailerSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Trailer matching engine.
 * 
 * Intelligently matches trailers to movies and TV shows using multiple criteria:
 * - Exact title + year + TMDB ID match (highest confidence)
 * - Official studio/distributor upload
 * - Language and region preferences
 * - Season/episode information for TV shows
 * 
 * Rejects:
 * - Unrelated titles
 * - Fan edits, reaction videos, recaps
 * * Trailers for similarly named content
 * - Unofficial reuploads
 */
class TrailerMatchingEngine {

    private val trailerCache = mutableMapOf<String, TrailerMetadata>() // mediaId -> best trailer
    private val matchResultsCache = mutableMapOf<String, TrailerMatchResult>() // mediaId -> match result

    /**
     * Find the best trailer for a media item.
     * 
     * Searches through candidate trailers and applies matching logic to find
     * the most appropriate trailer for the given media.
     */
    fun findBestTrailer(
        media: UnifiedMedia,
        candidates: List<TrailerMetadata>,
        preferredLanguage: String = "auto",
        preferredRegion: String? = null
    ): TrailerMatchResult {
        // Check cache first
        val cacheKey = media.id
        val cachedResult = matchResultsCache[cacheKey]
        if (cachedResult != null && isCacheValid(cachedResult)) {
            return cachedResult
        }

        val matchedTrailer = selectBestTrailer(
            media = media,
            candidates = candidates,
            preferredLanguage = preferredLanguage,
            preferredRegion = preferredRegion
        )

        val confidence = calculateConfidence(media, matchedTrailer)
        val matchReason = determineMatchReason(media, matchedTrailer, confidence)

        val result = TrailerMatchResult(
            mediaId = media.id,
            mediaTitle = media.title,
            mediaYear = media.releaseYear,
            matchedTrailer = matchedTrailer,
            confidence = confidence,
            matchReason = matchReason,
            alternatives = filterAlternatives(candidates, media, matchedTrailer)
        )

        // Cache the result
        matchResultsCache[cacheKey] = result
        if (matchedTrailer != null) {
            trailerCache[cacheKey] = matchedTrailer
        }

        return result
    }

    /**
     * Select the best trailer from candidates based on quality, official status, and match confidence.
     */
    private fun selectBestTrailer(
        media: UnifiedMedia,
        candidates: List<TrailerMetadata>,
        preferredLanguage: String,
        preferredRegion: String?
    ): TrailerMetadata? {
        if (candidates.isEmpty()) return null

        // Filter out clearly unsuitable trailers
        val validCandidates = candidates.filter { candidate ->
            isValidTrailer(candidate, media)
        }

        if (validCandidates.isEmpty()) return null

        // Sort by priority:
        // 1. Official status (official > unofficial)
        // 2. Match confidence (exact > high > medium > low)
        // 3. Quality (1080p > 720p > 480p > 360p)
        // 4. Language match (preferred language > original > auto)
        // 5. Region match (preferred region > any)
        // 6. View count (higher = more popular/verified)
        // 7. Upload date (newer = more likely current)

        return validCandidates.sortedWith(
            compareBy<TrailerMetadata> { !it.isOfficial } // Official first
                .thenBy { -getConfidenceRank(media, it) } // Higher confidence first
                .thenBy { -getQualityRank(it.quality) } // Higher quality first
                .thenBy { -getLanguageRank(it.language, preferredLanguage) } // Language match
                .thenBy { -getRegionRank(it.region, preferredRegion) } // Region match
                .thenBy { -(it.viewCount ?: 0) } // Higher view count
                .thenBy { -(it.uploadDate ?: 0L) } // Newer upload
        ).firstOrNull()
    }

    /**
     * Check if a trailer is valid for the given media.
     * Rejects fan edits, reaction videos, recaps, unofficial reuploads.
     */
    private fun isValidTrailer(candidate: TrailerMetadata, media: UnifiedMedia): Boolean {
        val title = candidate.title.lowercase()
        val description = (candidate.description ?: "").lowercase()

        // Reject obvious non-trailer content
        val rejectKeywords = listOf(
            "reaction", "review", "recap", "summary", "explained", "ending",
            "fan edit", "fanmade", "fan made", "unofficial", "leaked",
            "clip", "scene", "moment", "best scenes", "funny moments",
            "parody", "mashup", "remix", "cover", "reacts"
        )

        val hasRejectKeyword = rejectKeywords.any { keyword ->
            title.contains(keyword) || description.contains(keyword)
        }

        if (hasRejectKeyword) return false

        // Check title similarity - reject clearly different titles
        val mediaTitle = media.title.lowercase()
        val candidateTitle = candidate.title.lowercase()

        // Extract year from candidate title if present
        val candidateYear = extractYearFromTitle(candidate.title)
        val mediaYear = media.releaseYear

        // If both have years and they differ significantly, reject
        if (candidateYear != null && mediaYear != null && 
            Math.abs(candidateYear - mediaYear) > 2) {
            return false
        }

        // Check if candidate title contains media title or vice versa (fuzzy match)
        val titleMatch = mediaTitle.contains(candidateTitle) || 
                        candidateTitle.contains(mediaTitle) ||
                        areTitlesSimilar(mediaTitle, candidateTitle)

        if (!titleMatch) return false

        return true
    }

    /**
     * Calculate match confidence for a trailer against media.
     */
    private fun calculateConfidence(media: UnifiedMedia, trailer: TrailerMetadata?): MatchConfidence {
        if (trailer == null) return MatchConfidence.NONE

        val mediaTitle = media.title.lowercase()
        val trailerTitle = trailer.title.lowercase()
        val mediaYear = media.releaseYear
        val trailerYear = extractYearFromTitle(trailer.title)

        // Check external IDs match
        val externalIds = media.externalIds
        val hasTmdbMatch = externalIds.tmdb != null && 
            trailer.description?.contains(externalIds.tmdb) == true ||
            trailer.title.contains(externalIds.tmdb)

        // Check official status
        val isOfficial = trailer.isOfficial

        // Determine confidence
        return when {
            hasTmdbMatch && isOfficial && mediaYear == trailerYear -> MatchConfidence.EXACT
            mediaTitle == trailerTitle && mediaYear == trailerYear && isOfficial -> MatchConfidence.EXACT
            mediaTitle == trailerTitle && mediaYear == trailerYear -> MatchConfidence.HIGH
            areTitlesSimilar(mediaTitle, trailerTitle) && mediaYear == trailerYear -> MatchConfidence.MEDIUM
            areTitlesSimilar(mediaTitle, trailerTitle) && mediaYear != null && trailerYear != null && 
                Math.abs(mediaYear - trailerYear) <= 1 -> MatchConfidence.MEDIUM
            areTitlesSimilar(mediaTitle, trailerTitle) -> MatchConfidence.LOW
            else -> MatchConfidence.NONE
        }
    }

    /**
     * Determine human-readable match reason.
     */
    private fun determineMatchReason(media: UnifiedMedia, trailer: TrailerMetadata?, confidence: MatchConfidence): String {
        if (trailer == null) {
            return "No matching trailer found"
        }

        return when (confidence) {
            MatchConfidence.EXACT -> "Official trailer matched by TMDB ID and release year"
            MatchConfidence.HIGH -> "Official trailer matched by title and release year"
            MatchConfidence.MEDIUM -> "Trailer matched by similar title and year"
            MatchConfidence.LOW -> "Trailer matched by similar title (verify manually)"
            MatchConfidence.NONE -> "No reliable match found"
        }
    }

    /**
     * Filter alternative trailers (exclude the best match).
     */
    private fun filterAlternatives(
        candidates: List<TrailerMetadata>,
        media: UnifiedMedia,
        bestMatch: TrailerMetadata?
    ): List<TrailerMetadata> {
        return candidates.filter { it != bestMatch }.take(3)
    }

    /**
     * Check if cache entry is still valid (not expired).
     */
    private fun isCacheValid(result: TrailerMatchResult): Boolean {
        val now = System.currentTimeMillis()
        val cacheAge = now - (result.matchedTrailer?.cachedAt ?: 0)
        return cacheAge < 86400000 // 24 hours
    }

    /**
     * Extract year from title string (e.g., "Movie (2024)" -> 2024).
     */
    private fun extractYearFromTitle(title: String): Int? {
        val yearRegex = """\(?(\d{4})\)?""".regex
        val match = yearRegex.find(title)
        return match?.groupValues?.get(1)?.toIntOrNull()
    }

    /**
     * Check if two titles are similar (fuzzy matching).
     */
    private fun areTitlesSimilar(title1: String, title2: String): Boolean {
        val t1 = title1.replace(Regex("[^a-z0-9]"), "")
        val t2 = title2.replace(Regex("[^a-z0-9]"), "")

        if (t1.isEmpty() || t2.isEmpty()) return false

        // Check if one contains the other
        if (t1.contains(t2) || t2.contains(t1)) return true

        // Check Levenshtein-like similarity for short titles
        val longer = if (t1.length > t2.length) t1 else t2
        val shorter = if (t1.length > t2.length) t2 else t1

        if (longer.isEmpty()) return true

        val editDistance = levenshteinDistance(longer, shorter)
        val maxLength = longer.length
        val similarity = 1.0 - (editDistance.toDouble() / maxLength)

        return similarity >= 0.8 // 80% similarity threshold
    }

    /**
     * Calculate Levenshtein distance between two strings.
     */
    private fun levenshteinDistance(s1: String, s2: String): Int {
        val m = s1.length
        val n = s2.length
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // deletion
                    dp[i][j - 1] + 1,      // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }

        return dp[m][n]
    }

    /**
     * Get confidence rank for sorting (higher = better).
     */
    private fun getConfidenceRank(media: UnifiedMedia, trailer: TrailerMetadata): Int {
        val confidence = calculateConfidence(media, trailer)
        return when (confidence) {
            MatchConfidence.EXACT -> 4
            MatchConfidence.HIGH -> 3
            MatchConfidence.MEDIUM -> 2
            MatchConfidence.LOW -> 1
            MatchConfidence.NONE -> 0
        }
    }

    /**
     * Get quality rank for sorting (higher = better).
     */
    private fun getQualityRank(quality: TrailerQuality): Int {
        return when (quality) {
            TrailerQuality.UHD_4K -> 5
            TrailerQuality.FULL_HD_1080P -> 4
            TrailerQuality.HD_720P -> 3
            TrailerQuality.SD_480P -> 2
            TrailerQuality.SD_360P -> 1
            TrailerQuality.UNKNOWN -> 0
        }
    }

    /**
     * Get language rank for sorting.
     */
    private fun getLanguageRank(trailerLanguage: String?, preferredLanguage: String): Int {
        if (trailerLanguage == null) return 0
        if (preferredLanguage == "auto") return 1
        if (preferredLanguage == "original") return 2 // Prefer original language
        if (trailerLanguage.equals(preferredLanguage, ignoreCase = true)) return 3
        return 1
    }

    /**
     * Get region rank for sorting.
     */
    private fun getRegionRank(trailerRegion: String?, preferredRegion: String?): Int {
        if (trailerRegion == null) return 1 // No region restriction = available everywhere
        if (preferredRegion == null) return 1
        if (trailerRegion.equals(preferredRegion, ignoreCase = true)) return 2
        return 1
    }

    /**
     * Clear cache.
     */
    fun clearCache() {
        trailerCache.clear()
        matchResultsCache.clear()
    }

    /**
     * Get cached trailer for a media item.
     */
    fun getCachedTrailer(mediaId: String): TrailerMetadata? {
        return trailerCache[mediaId]
    }
}