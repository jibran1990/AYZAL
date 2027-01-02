package com.ayzal.catalogue.model

import com.ayzal.core.model.UnifiedMedia
import kotlinx.serialization.Serializable

/**
 * Indian language/region preferences for catalogue discovery.
 * Supports Hindi, Telugu, Tamil, Malayalam, Kannada, Bengali, Marathi, Punjabi and more.
 */
@Serializable
data class IndianContentPreference(
    val includeHindi: Boolean = true,
    val includeTelugu: Boolean = true,
    val includeTamil: Boolean = true,
    val includeMalayalam: Boolean = true,
    val includeKannada: Boolean = true,
    val includeBengali: Boolean = true,
    val includeMarathi: Boolean = true,
    val includePunjabi: Boolean = true,
    val includeIndianWebSeries: Boolean = true,
    val includeIndianClassics: Boolean = true,
    val includeIndianTheatrical: Boolean = true,
    val customIndianLanguages: List<String> = emptyList()
)

/**
 * International content preferences.
 */
@Serializable
data class InternationalContentPreference(
    val includeHollywood: Boolean = true,
    val includeKorean: Boolean = true,
    val includeJapanese: Boolean = true,
    val includeChinese: Boolean = true,
    val includeBritish: Boolean = true,
    val includeEuropean: Boolean = true,
    val includeOtherInternational: Boolean = true,
    val customInternationalRegions: List<String> = emptyList()
)

/**
 * Combined content preference for catalogue discovery.
 * Default: India prioritised alongside international content.
 */
@Serializable
data class ContentDiscoveryPreference(
    val indianContent: IndianContentPreference = IndianContentPreference(),
    val internationalContent: InternationalContentPreference = InternationalContentPreference(),
    val prioritiseIndianContent: Boolean = true,
    val indianContentWeight: Int = 60, // 60% Indian, 40% international by default
    val internationalContentWeight: Int = 40,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Home catalogue section definition.
 */
@Serializable
data class HomeCatalogueSection(
    val id: String,
    val title: String,
    val subtitle: String?,
    val sectionType: SectionType,
    val contentType: ContentTypeFilter,
    val regionPreference: RegionPreference,
    val languagePreference: LanguagePreference?,
    val maxItems: Int = 10,
    val isEnabled: Boolean = true,
    val sortBy: SortBy = SortBy.POPULARITY
)

/**
 * Section type for home catalogue.
 */
enum class SectionType {
    FEATURED,
    TRENDING_INDIA,
    TRENDING_WORLDWIDE,
    POPULAR_INDIAN_MOVIES,
    POPULAR_INDIAN_SERIES,
    LATEST_INDIAN_RELEASES,
    HINDI_MOVIES_SERIES,
    TELUGU_MOVIES_SERIES,
    TAMIL_MOVIES_SERIES,
    MALAYALAM_MOVIES_SERIES,
    KANNADA_MOVIES_SERIES,
    INTERNATIONAL_MOVIES,
    INTERNATIONAL_SERIES,
    HOLLYWOOD_HITS,
    KOREAN_DRAMAS,
    ANIME_ANIMATION,
    TOP_RATED_MOVIES,
    TOP_RATED_SERIES,
    RECENTLY_ADDED,
    CONTINUE_WATCHING,
    RECOMMENDED_FOR_YOU
}

/**
 * Content type filter.
 */
enum class ContentTypeFilter {
    MOVIE,
    TV_SHOW,
    BOTH
}

/**
 * Region preference for catalogue filtering.
 */
@Serializable
data class RegionPreference(
    val includeIndia: Boolean = true,
    val includeInternational: Boolean = true,
    val includeUnitedStates: Boolean = false,
    val includeUnitedKingdom: Boolean = false,
    val includeCanada: Boolean = false,
    val includeAustralia: Boolean = false,
    val includeSouthKorea: Boolean = false,
    val includeJapan: Boolean = false,
    val includeChina: Boolean = false,
    val customRegions: List<String> = emptyList()
)

/**
 * Language preference for catalogue content.
 */
@Serializable
data class LanguagePreference(
    val primaryLanguage: String = "en",
    val secondaryLanguage: String = "hi",
    val preferredLanguages: List<String> = listOf("en", "hi", "ta", "te", "ml", "kn", "bn", "mr", "pa", "ko", "ja", "zh")
)

/**
 * Sort options for catalogue.
 */
enum class SortBy {
    POPULARITY,
    RATING,
    RELEASE_DATE,
    ALPHABETICAL,
    TRENDING
}

/**
 * Unified catalogue item with comprehensive metadata.
 */
@Serializable
data class CatalogueItem(
    val id: String,
    val title: String,
    val originalTitle: String?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val synopsis: String?,
    val releaseYear: Int?,
    val genres: List<String>,
    val rating: Float?,
    val mediaType: UnifiedMedia.MediaType,
    val providerId: String,
    val externalIds: ExternalIds,
    val language: String?,
    val region: String?,
    val seasons: Int?,
    val totalEpisodes: Int?,
    val isAdult: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * External IDs for matching and deduplication.
 */
@Serializable
data class ExternalIds(
    val tmdb: String? = null,
    val imdb: String? = null,
    val tvdb: String? = null,
    val trakt: String? = null
)

/**
 * Catalogue search result with deduplication.
 */
@Serializable
data class CatalogueSearchResult(
    val items: List<CatalogueItem>,
    val totalCount: Int,
    val page: Int,
    val pageSize: Int,
    val hasMore: Boolean,
    val source: String,
    val duplicatesRemoved: Int = 0
)

/**
 * Catalogue source type.
 */
enum class CatalogueSource {
    CINEMETA,
    TMDB,
    IMDB_METADATA_ONLY,
    CUSTOM
}

/**
 * Catalogue configuration.
 */
@Serializable
data class CatalogueConfig(
    val primarySource: CatalogueSource = CatalogueSource.CINEMETA,
    val secondarySource: CatalogueSource? = CatalogueSource.TMDB,
    val imdbMetadataEnabled: Boolean = true,
    val tmdbMetadataEnabled: Boolean = true,
    val autoRefreshEnabled: Boolean = true,
    val refreshIntervalHours: Int = 24,
    val contentDiscoveryPreference: ContentDiscoveryPreference = ContentDiscoveryPreference(),
    val lastRefreshed: Long? = null
)