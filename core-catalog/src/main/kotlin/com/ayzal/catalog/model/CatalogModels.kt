package com.ayzal.catalog.model

import com.ayzal.core.model.UnifiedMedia
import kotlinx.serialization.Serializable

/**
 * Default catalog source types.
 */
enum class CatalogSource {
    CINEMETA,
    IMDB,
    CUSTOM
}

/**
 * Default catalog configuration.
 * 
 * Users can select which default catalog to use for content discovery.
 */
@Serializable
data class CatalogConfig(
    val source: CatalogSource,
    val apiKey: String?,
    val baseUrl: String?,
    val isEnabled: Boolean = true,
    val preferredLanguage: String = "en",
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
        preferredLanguage = "en"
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
    val isSelected: Boolean = false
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
 * Users can filter content by type (movie/series) and genre.
 */
@Serializable
data class DiscoverFilter(
    val contentType: ContentTypeFilter = ContentTypeFilter.BOTH,
    val genres: List<GenreFilter> = emptyList(),
    val year: Int? = null,
    val minRating: Float? = null,
    val sortBy: SortBy = SortBy.POPULARITY,
    val page: Int = 1,
    val pageSize: Int = 20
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
        page: Int
    ): List<UnifiedMedia>

    /** Get popular content from the default catalog. */
    suspend fun getPopular(
        type: String,
        page: Int
    ): List<UnifiedMedia>

    /** Get latest content from the default catalog. */
    suspend fun getLatest(
        type: String,
        page: Int
    ): List<UnifiedMedia>

    /** Search content in the default catalog. */
    suspend fun search(
        query: String,
        type: String?,
        page: Int
    ): List<UnifiedMedia>

    /** Get available genres from the default catalog. */
    suspend fun getGenres(type: String): List<GenreFilter>
}

/**
 * Cinemeta API implementation.
 * 
 * Cinemeta is an open metadata API used by Stremio add-ons.
 * Provides movie and TV show metadata without requiring an API key.
 */
class CinemetaApi : CatalogApi {

    private val baseUrl = "https://v3-cinemeta.stremio.com"

    override suspend fun getTrending(type: String, page: Int): List<UnifiedMedia> {
        // Implementation would call Cinemeta API
        // https://v3-cinemeta.stremio.com/meta/popular/movie.json
        return emptyList()
    }

    override suspend fun getPopular(type: String, page: Int): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getLatest(type: String, page: Int): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun search(query: String, type: String?, page: Int): List<UnifiedMedia> {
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
            GenreFilter("animation", "Animation")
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

    override suspend fun getTrending(type: String, page: Int): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getPopular(type: String, page: Int): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getLatest(type: String, page: Int): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun search(query: String, type: String?, page: Int): List<UnifiedMedia> {
        return emptyList()
    }

    override suspend fun getGenres(type: String): List<GenreFilter> {
        return emptyList()
    }
}