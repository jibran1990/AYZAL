package com.ayzal.core.model

/**
 * Unified internal model for media content, shared across all provider ecosystems.
 */
package com.ayzal.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.Serializable.SerializationPrefix
import kotlinx.serialization.json.JsonConfiguration
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonIgnore
import kotlinx.serialization.UnknownPolymorphismStrategy

/**
 * Unified media model representing movies and series across all provider ecosystems.
 */
@Serializable
data class UnifiedMedia(
    val id: String,
    val title: String,
    val poster: String?,           // Poster artwork URL
    val background: String?,       // Backdrop/hero artwork URL
    val description: String?,      // Overview/synopsis
    val releaseYear: Int?,         // Release year
    val genres: List<String>,      // Genre labels
    val rating: Float?,            // Rating score
    val mediaType: MediaType,      // Movie or TV Show
    val providerId: String,        // Source provider identifier
    val externalIds: ExternalIds   // External IDs (TMDB, etc.)
) : Comparable<UnifiedMedia> {
    override fun compareTo(other: UnifiedMedia): Int {
        return title.compareTo(other.title)
    }

    enum class MediaType { MOVIE, TV_SHOW, EPISODE, SEASON }

    data class ExternalIds(
        val tmdb: String? = null,
        val imdb: String? = null,
        val tvdb: String? = null,
        val trakt: String? = null
    )
}

/**
 * Unified episode model representing a TV episode.
 */
@Serializable
data class UnifiedEpisode(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val overview: String?,
    val thumbnail: String?
) : Comparable<UnifiedEpisode> {
    override fun compareTo(other: UnifiedEpisode): Int {
        if (season != other.season) return season - other.season
        return episode - other.episode
    }
}

/**
 * Unified stream model representing a video stream source.
 */
@Serializable
data class UnifiedStream(
    val id: String,
    val providerId: String,
    val sourceName: String,
    val url: String,
    val requestHeaders: Map<String, String>?,
    val mimeType: String?,
    val quality: StreamQuality,
    val streamType: StreamType,
    val subtitles: List<UnifiedSubtitle>?,
    val audioTracks: List<UnifiedAudioTrack>?
) : Comparable<UnifiedStream> {
    override fun compareTo(other: UnifiedStream): Int {
        return quality.compareTo(other.quality)
    }
}

/**
 * Unified audio track model.
 */
@Serializable
data class UnifiedAudioTrack(
    val id: String,
    val language: String,
    val displayName: String?,
    val isDefault: Boolean = false
)

/**
 * Unified subtitle model.
 */
@Serializable
data class UnifiedSubtitle(
    val language: String,
    val displayName: String?,
    val url: String,
    val mimeType: String?,
    val format: String?   // e.g. "ass", "srt", "vtt"
)

/**
 * Stream quality levels.
 */
enum class StreamQuality { POOR, FAIR, GOOD, HD, FULL_HD, UHD }

/**
 * Stream type categories.
 */
enum class StreamType { HLS, DASH, MP4, MKV, WEBM }

/**
 * Skeleton loading state model.
 */
@Serializable
data class SkeletonLoadingState(
    val isLoading: Boolean = true,
    val progress: Float = 0.0f
)