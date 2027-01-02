package com.ayzal.catalog.model

import com.ayzal.core.model.UnifiedMedia
import kotlinx.serialization.Serializable

/**
 * Content region preferences for catalog filtering.
 * 
 * Users can select which regions' content to show in their catalogs.
 * Default: India + International content.
 */
@Serializable
data class RegionPreference(
    val includeIndia: Boolean = true,
    val includeInternational: Boolean = true,
    val includeUnitedStates: Boolean = false,
    val includeUnitedKingdom: Boolean = false,
    val includeCanada: Boolean = false,
    val includeAustralia: Boolean = false,
    val customRegions: List<String> = emptyList()
)

/**
 * Language preference for catalog content.
 */
@Serializable
data class LanguagePreference(
    val primaryLanguage: String = "en",           // English (International)
    val secondaryLanguage: String = "hi",         // Hindi (Indian)
    val preferredLanguages: List<String> = listOf("en", "hi", "ta", "te", "bn", "mr", "gu", "kn", "ml", "pa")
)

/**
 * Default catalog configuration with region and language preferences.
 */
@Serializable
data class CatalogConfig(
    val source: CatalogSource,
    val apiKey: String?,
    val baseUrl: String?,
    val isEnabled: Boolean = true,
    val regionPreference: RegionPreference = RegionPreference(),
    val languagePreference: LanguagePreference = LanguagePreference(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Default catalog presets.
 */
object DefaultCatalogs {
    /** Cinemeta - open movie/TV metadata API */
    const val CINEMETA = CatalogConfig(
        source = CatalogSource.CINEMETA,
        apiKey = null,
        baseUrl = "https://v3-cinemeta.stremio.com",
        isEnabled = true,
        regionPreference = RegionPreference(
            includeIndia = true,
            includeInternational = true,
            includeUnitedStates = false,
            includeUnitedKingdom = false
        ),
        languagePreference = LanguagePreference(
            primaryLanguage = "en",
            secondaryLanguage = "hi",
            preferredLanguages = listOf("en", "hi", "ta", "te", "bn", "mr", "gu", "kn", "ml", "pa")
        )
    )

    /** IMDb - Internet Movie Database */
    const val IMDB = CatalogConfig(
        source = CatalogSource.IMDB,
        apiKey = null,
        baseUrl = "https://api.imdbapi.com",
        isEnabled = false, // IMDb requires API key
        preferredLanguage = "en"
    )

    /** Get default catalog config by source. */
    fun getDefault(source: CatalogSource): CatalogConfig {
        return when (source) {
            CatalogSource.CINEMETA -> CINEMETA
            CatalogSource.IMDB -> IMDB
            CatalogSource.CUSTOM -> CatalogConfig(
                source = CatalogSource.CUSTOM,
                apiKey = null,
                baseUrl = null,
                isEnabled = false
            )
        }
    }
}

/**
 * Genre filter for discover.
 */
@Serializable
data class GenreFilter(
    val id: String,
    val name: String,
    val isSelected: Boolean = false,
    val region: String = "INTERNATIONAL" // "INDIA", "INTERNATIONAL", or specific country
)

/**
 * Content type filter for discover.
 */
enum class ContentTypeFilter {
    MOVIE,
    TV_SHOW,
    BOTH
}

/**
 * Discover filter configuration.
 * 
 * Users can filter content by type (movie/series), genre, year, rating,
 * and region/language preferences.
 */
@Serializable
data class DiscoverFilter(
    val contentType: ContentTypeFilter = ContentTypeFilter.BOTH,
    val genres: List<GenreFilter> = emptyList(),
    val year: Int? = null,
    val minRating: Float? = null,
    val sortBy: SortBy = SortBy.POPULARITY,
    val page: Int = 1,
    val pageSize: Int = 20,
    val regionPreference: RegionPreference = RegionPreference(),
    val languagePreference: LanguagePreference = LanguagePreference()
)

/**
 * Sort options for discover results.
 */
enum class SortBy {
    POPULARITY,
    RATING,
    RELEASE_DATE,
    ALPHABETICAL,
    TRENDING
}

/**
 * Discover result from a catalog source.
 */
@Serializable
data class DiscoverResult(
    val items: List<UnifiedMedia>,
    val totalCount: Int,
    val page: Int,
    val pageSize: Int,
    val hasMore: Boolean,
    val source: CatalogSource
)

/**
 * Catalog API interface for default catalog sources.
 */
interface CatalogApi {

    /** Get trending content from the default catalog. */
    suspend fun getTrending(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia>

    /** Get popular content from the default catalog. */
    suspend fun getPopular(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia>

    /** Get latest content from the default catalog. */
    suspend fun getLatest(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia>

    /** Search content in the default catalog. */
    suspend fun search(
        query: String,
        type: String?,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia>

    /** Get available genres from the default catalog. */
    suspend fun getGenres(type: String): List<GenreFilter>
}

/**
 * Cinemeta API implementation.
 * 
 * Cinemeta is an open metadata API used by Stremio add-ons.
 * Provides movie and TV show metadata without requiring an API key.
 * Supports filtering by region (India + International) and language.
 */
class CinemetaApi : CatalogApi {

    private val baseUrl = "https://v3-cinemeta.stremio.com"

    override suspend fun getTrending(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        // Implementation would call Cinemeta API with region/language filters
        // https://v3-cinemeta.stremio.com/meta/popular/movie.json
        return emptyList()
    }

    override suspend fun getPopular(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getLatest(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun search(
        query: String,
        type: String?,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getGenres(type: String): List<GenreFilter> {
        return listOf(
            GenreFilter("action", "Action"),
            GenreFilter("adventure", "Adventure"),
            GenreFilter("comedy", "Comedy"),
            GenreFilter("drama", "Drama"),
            GenreFilter("horror", "Horror"),
            GenreFilter("sci-fi", "Science Fiction"),
            GenreFilter("thriller", "Thriller"),
            GenreFilter("romance", "Romance"),
            GenreFilter("documentary", "Documentary"),
            GenreFilter("animation", "Animation"),
            GenreFilter("bollywood", "Bollywood", region = "INDIA"),
            GenreFilter("regional", "Regional Indian", region = "INDIA")
        )
    }
}

/**
 * IMDb API implementation.
 * 
 * Requires an API key from https://imdb-api.com
 */
class ImdbApi : CatalogApi {

    private val baseUrl = "https://api.imdbapi.com"
    private var apiKey: String? = null

    fun setApiKey(apiKey: String) {
        this.apiKey = apiKey
    }

    override suspend fun getTrending(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getPopular(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getLatest(
        type: String,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun search(
        query: String,
        type: String?,
        page: Int,
        regionPreference: RegionPreference,
        languagePreference: LanguagePreference
    ): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getGenres(type: String): List<GenreFilter> {
        return emptyList()
    }
}