package com.ayzal.trailer.model

import com.ayzal.core.model.UnifiedMedia
import kotlinx.serialization.Serializable

/**
 * Trailer source types.
 */
enum class TrailerSource {
    YOUTUBE,
    VIMEO,
    STUDIO_DIRECT,
    TMDB,
    UNKNOWN
}

/**
 * Trailer quality levels.
 */
enum class TrailerQuality {
    UHD_4K,      // 3840x2160
    FULL_HD_1080P, // 1920x1080
    HD_720P,     // 1280x720
    SD_480P,     // 854x480
    SD_360P,     // 640x360
    UNKNOWN
}

/**
 * Trailer match confidence level.
 */
enum class MatchConfidence {
    EXACT,           // Exact title + year + TMDB ID match
    HIGH,            // Exact title + year match
    MEDIUM,          // Title + year match with minor differences
    LOW,             // Title match only (risk of false positive)
    NONE             // No match
}

/**
 * Trailer metadata model.
 * 
 * Represents a trailer candidate from any source.
 * Does NOT cache the actual video file - only metadata.
 */
@Serializable
data class TrailerMetadata(
    val trailerId: String,           // Unique identifier within the source
    val source: TrailerSource,       // Where the trailer comes from
    val title: String,               // Trailer title
    val description: String?,        // Trailer description
    val videoUrl: String,            // Direct URL to video (or YouTube video ID)
    val thumbnailUrl: String?,       // Thumbnail image URL
    val durationSeconds: Int?,       // Duration in seconds
    val quality: TrailerQuality,     // Video quality
    val language: String?,           // Audio language
    val region: String?,             // Region restriction
    val isOfficial: Boolean,         // Official studio/distributor upload
    val uploadDate: Long?,           // Upload timestamp
    val viewCount: Int?,             // View count
    val matchedMediaId: String?,     // Which AYZAL media this matches
    val matchConfidence: MatchConfidence, // How confident we are in the match
    val matchedTitle: String?,       // Title used for matching
    val matchedYear: Int?,           // Year used for matching
    val matchedTmdbId: String?,      // TMDB ID used for matching
    val cachedAt: Long = System.currentTimeMillis() // When this metadata was cached
)

/**
 * Trailer match result.
 */
@Serializable
data class TrailerMatchResult(
    val mediaId: String,
    val mediaTitle: String,
    val mediaYear: Int?,
    val matchedTrailer: TrailerMetadata?,
    val confidence: MatchConfidence,
    val matchReason: String,
    val alternatives: List<TrailerMetadata> = emptyList()
)

/**
 * Trailer cache entry.
 * 
 * Stores trailer metadata in local storage (NOT video files).
 */
@Serializable
data class TrailerCacheEntry(
    val mediaId: String,
    val trailer: TrailerMetadata,
    val cachedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86400000 // 24 hours
)

/**
 * Trailer playback state.
 */
enum class TrailerPlaybackState {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    STOPPED,
    ERROR
}

/**
 * User trailer preferences.
 */
@Serializable
data class TrailerPreferences(
    val autoPlay: Boolean = true,
    val autoSound: Boolean = true,
    val previewStartDelaySeconds: Int = 3, // 2, 3, 5, or 8
    val preferredQuality: TrailerQuality = TrailerQuality.FULL_HD_1080P,
    val trailerLanguage: String = "auto", // "auto", "original", or language code
    val dataSaver: Boolean = false,
    val isEnabled: Boolean = true
)