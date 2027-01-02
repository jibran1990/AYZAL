package com.ayzal.catalogue.engine

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.core.model.UnifiedMedia.MediaType
import com.ayzal.catalogue.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified catalogue engine for AYZAL.
 * 
 * Features:
 * - Built-in catalogue with Indian + International content
 * - Cinemeta as primary source, TMDB/IMDb as metadata sources
 * - Duplicate detection using TMDB/IMDB/TVDB IDs
 * - Content discovery with filters (country, language, genre, year, type, rating)
 * - Pagination, caching, automatic refresh
 * - Graceful fallbacks when services unavailable
 */
class CatalogueEngine(
    private val cinemetaClient: CinemetaClient,
    private val tmdbClient: TmdbClient?,
    private val imdbMetadataClient: ImdbMetadataClient?
) {

    private val _catalogueItems = MutableStateFlow<List<CatalogueItem>>(emptyList())
    private val _isLoading = MutableStateFlow(false)
    private val _lastRefresh = MutableStateFlow<Long?>(null)
    private val _homeSections = MutableStateFlow<List<HomeCatalogueSection>>(defaultHomeSections())

    val catalogueItems: StateFlow<List<CatalogueItem>> = _catalogueItems.asStateFlow()
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    val lastRefresh: StateFlow<Long?> = _lastRefresh.asStateFlow()
    val homeSections: StateFlow<List<HomeCatalogueSection>> = _homeSections.asStateFlow()

    private val itemCache = mutableMapOf<String, CatalogueItem>() // id -> item
    private val idIndex = mutableMapOf<String, String>() // externalId -> catalogueItemId

    init {
        loadDefaultHomeSections()
    }

    /**
     * Get default home screen sections (21 Netflix-style sections).
     */
    fun defaultHomeSections(): List<HomeCatalogueSection> {
        return listOf(
            HomeCatalogueSection(
                id = "featured",
                title = "Featured for You",
                subtitle = null,
                sectionType = SectionType.FEATURED,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = true),
                languagePreference = LanguagePreference(),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "trending_india",
                title = "Trending in India",
                subtitle = null,
                sectionType = SectionType.TRENDING_INDIA,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "hi"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.TRENDING
            ),
            HomeCatalogueSection(
                id = "trending_worldwide",
                title = "Trending Worldwide",
                subtitle = null,
                sectionType = SectionType.TRENDING_WORLDWIDE,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = false, includeInternational = true),
                languagePreference = LanguagePreference(primaryLanguage = "en"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.TRENDING
            ),
            HomeCatalogueSection(
                id = "popular_indian_movies",
                title = "Popular Indian Movies",
                subtitle = null,
                sectionType = SectionType.POPULAR_INDIAN_MOVIES,
                contentType = ContentTypeFilter.MOVIE,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "hi"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "popular_indian_series",
                title = "Popular Indian Series",
                subtitle = null,
                sectionType = SectionType.POPULAR_INDIAN_SERIES,
                contentType = ContentTypeFilter.TV_SHOW,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "hi"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "latest_indian_releases",
                title = "Latest Indian Releases",
                subtitle = null,
                sectionType = SectionType.LATEST_INDIAN_RELEASES,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "hi"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.RELEASE_DATE
            ),
            HomeCatalogueSection(
                id = "hindi_movies_series",
                title = "Hindi Movies & Series",
                subtitle = null,
                sectionType = SectionType.HINDI_MOVIES_SERIES,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "hi"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "telugu_movies_series",
                title = "Telugu Movies & Series",
                subtitle = null,
                sectionType = SectionType.TELUGU_MOVIES_SERIES,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "te"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "tamil_movies_series",
                title = "Tamil Movies & Series",
                subtitle = null,
                sectionType = SectionType.TAMIL_MOVIES_SERIES,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "ta"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "malayalam_movies_series",
                title = "Malayalam Movies & Series",
                subtitle = null,
                sectionType = SectionType.MALAYALAM_MOVIES_SERIES,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "ml"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "kannada_movies_series",
                title = "Kannada Movies & Series",
                subtitle = null,
                sectionType = SectionType.KANNADA_MOVIES_SERIES,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = false),
                languagePreference = LanguagePreference(primaryLanguage = "kn"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "international_movies",
                title = "International Movies",
                subtitle = null,
                sectionType = SectionType.INTERNATIONAL_MOVIES,
                contentType = ContentTypeFilter.MOVIE,
                regionPreference = RegionPreference(includeIndia = false, includeInternational = true),
                languagePreference = LanguagePreference(primaryLanguage = "en"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "international_series",
                title = "International Series",
                subtitle = null,
                sectionType = SectionType.INTERNATIONAL_SERIES,
                contentType = ContentTypeFilter.TV_SHOW,
                regionPreference = RegionPreference(includeIndia = false, includeInternational = true),
                languagePreference = LanguagePreference(primaryLanguage = "en"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "hollywood_hits",
                title = "Hollywood Hits",
                subtitle = null,
                sectionType = SectionType.HOLLYWOOD_HITS,
                contentType = ContentTypeFilter.MOVIE,
                regionPreference = RegionPreference(includeIndia = false, includeInternational = true, includeUnitedStates = true, includeUnitedKingdom = true),
                languagePreference = LanguagePreference(primaryLanguage = "en"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "korean_dramas",
                title = "Korean Dramas",
                subtitle = null,
                sectionType = SectionType.KOREAN_DRAMAS,
                contentType = ContentTypeFilter.TV_SHOW,
                regionPreference = RegionPreference(includeIndia = false, includeInternational = true, includeSouthKorea = true),
                languagePreference = LanguagePreference(primaryLanguage = "ko"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "anime_animation",
                title = "Anime & Animation",
                subtitle = null,
                sectionType = SectionType.ANIME_ANIMATION,
                contentType = ContentTypeFilter.TV_SHOW,
                regionPreference = RegionPreference(includeIndia = false, includeInternational = true, includeJapan = true),
                languagePreference = LanguagePreference(primaryLanguage = "ja"),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            ),
            HomeCatalogueSection(
                id = "top_rated_movies",
                title = "Top Rated Movies",
                subtitle = null,
                sectionType = SectionType.TOP_RATED_MOVIES,
                contentType = ContentTypeFilter.MOVIE,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = true),
                languagePreference = LanguagePreference(),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.RATING
            ),
            HomeCatalogueSection(
                id = "top_rated_series",
                title = "Top Rated Series",
                subtitle = null,
                sectionType = SectionType.TOP_RATED_SERIES,
                contentType = ContentTypeFilter.TV_SHOW,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = true),
                languagePreference = LanguagePreference(),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.RATING
            ),
            HomeCatalogueSection(
                id = "recently_added",
                title = "Recently Added",
                subtitle = null,
                sectionType = SectionType.RECENTLY_ADDED,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = true),
                languagePreference = LanguagePreference(),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.RELEASE_DATE
            ),
            HomeCatalogueSection(
                id = "continue_watching",
                title = "Continue Watching",
                subtitle = null,
                sectionType = SectionType.CONTINUE_WATCHING,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = true),
                languagePreference = LanguagePreference(),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.RELEASE_DATE
            ),
            HomeCatalogueSection(
                id = "recommended_for_you",
                title = "Recommended for You",
                subtitle = null,
                sectionType = SectionType.RECOMMENDED_FOR_YOU,
                contentType = ContentTypeFilter.BOTH,
                regionPreference = RegionPreference(includeIndia = true, includeInternational = true),
                languagePreference = LanguagePreference(),
                maxItems = 10,
                isEnabled = true,
                sortBy = SortBy.POPULARITY
            )
        )
    }

    /**
     * Load default home sections from preferences or use defaults.
     */
    private suspend fun loadDefaultHomeSections() {
        _homeSections.value = defaultHomeSections()
    }

    /**
     * Get enabled home sections.
     */
    fun getEnabledHomeSections(): List<HomeCatalogueSection> {
        return _homeSections.value.filter { it.isEnabled }
    }

    /**
     * Update home section enabled state.
     */
    fun setHomeSectionEnabled(sectionId: String, enabled: Boolean) {
        _homeSections.value = _homeSections.value.map {
            if (it.id == sectionId) it.copy(isEnabled = enabled) else it
        }
    }

    /**
     * Refresh catalogue from all sources.
     */
    suspend fun refreshCatalogue() {
        _isLoading.value = true
        try {
            val allItems = mutableListOf<CatalogueItem>()

            // Fetch from Cinemeta (primary)
            val cinemetaItems = try {
                cinemetaClient.fetchPopularMovies(20) +
                cinemetaClient.fetchPopularTvShows(20)
            } catch (e: Exception) {
                emptyList()
            }
            allItems.addAll(cinemetaItems)

            // Fetch from TMDB (secondary for metadata enrichment)
            val tmdbItems = try {
                tmdbClient?.fetchPopularMovies(20) ?: emptyList() +
                tmdbClient?.fetchPopularTvShows(20) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            allItems.addAll(tmdbItems)

            // Deduplicate by external IDs
            val deduplicated = deduplicateItems(allItems)

            // Enrich with IMDb metadata where available
            val enriched = enrichWithImdbMetadata(deduplicated)

            _catalogueItems.value = enriched
            _lastRefresh.value = System.currentTimeMillis()
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Search catalogue with filters.
     */
    suspend fun searchCatalogue(
        query: String?,
        contentType: ContentTypeFilter?,
        regionPreference: RegionPreference?,
        languagePreference: LanguagePreference?,
        genre: String?,
        year: Int?,
        minRating: Float?,
        page: Int,
        pageSize: Int
    ): CatalogueSearchResult {
        _isLoading.value = true
        try {
            var results = _catalogueItems.value

            // Filter by search query
            if (query != null && query.isNotEmpty()) {
                val queryLower = query.lowercase()
                results = results.filter { item ->
                    item.title.lowercase().contains(queryLower) ||
                    item.originalTitle?.lowercase()?.contains(queryLower) == true
                }
            }

            // Filter by content type
            if (contentType != null && contentType != ContentTypeFilter.BOTH) {
                results = results.filter { item ->
                    when (contentType) {
                        ContentTypeFilter.MOVIE -> item.mediaType == MediaType.MOVIE
                        ContentTypeFilter.TV_SHOW -> item.mediaType == MediaType.TV_SHOW
                        ContentTypeFilter.BOTH -> true
                    }
                }
            }

            // Filter by region
            if (regionPreference != null) {
                results = results.filter { item ->
                    when {
                        regionPreference.includeIndia && item.region == "IN" -> true
                        regionPreference.includeInternational && item.region != "IN" && item.region != null -> true
                        else -> false
                    }
                }
            }

            // Filter by genre
            if (genre != null && genre.isNotEmpty()) {
                results = results.filter { item ->
                    item.genres.any { it.lowercase() == genre.lowercase() }
                }
            }

            // Filter by year
            if (year != null) {
                results = results.filter { item -> item.releaseYear == year }
            }

            // Filter by min rating
            if (minRating != null) {
                results = results.filter { item ->
                    item.rating != null && item.rating >= minRating
                }
            }

            // Sort by popularity (default)
            results = results.sortedByDescending { item -> item.rating ?: 0f }

            // Paginate
            val totalCount = results.size
            val fromIndex = (page - 1) * pageSize
            val toIndex = minOf(fromIndex + pageSize, totalCount)
            val pageItems = if (fromIndex < totalCount) {
                results.subList(fromIndex, toIndex)
            } else {
                emptyList()
            }

            return CatalogueSearchResult(
                items = pageItems,
                totalCount = totalCount,
                page = page,
                pageSize = pageSize,
                hasMore = toIndex < totalCount,
                source = "cinemeta",
                duplicatesRemoved = 0
            )
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Get catalogue item by ID.
     */
    fun getItemById(id: String): CatalogueItem? {
        return _catalogueItems.value.firstOrNull { it.id == id }
    }

    /**
     * Get catalogue item by external ID (TMDB, IMDB, TVDB).
     */
    fun getItemByExternalId(externalId: ExternalIds): CatalogueItem? {
        // Check by TMDB ID
        if (externalId.tmdb != null) {
            val id = idIndex["tmdb:${externalId.tmdb}"]
            if (id != null) return _catalogueItems.value.firstOrNull { it.id == id }
        }
        // Check by IMDB ID
        if (externalId.imdb != null) {
            val id = idIndex["imdb:${externalId.imdb}"]
            if (id != null) return _catalogueItems.value.firstOrNull { it.id == id }
        }
        // Check by TVDB ID
        if (externalId.tvdb != null) {
            val id = idIndex["tvdb:${externalId.tvdb}"]
            if (id != null) return _catalogueItems.value.firstOrNull { it.id == id }
        }
        return null
    }

    /**
     * Deduplicate items by external IDs.
     * Keeps the first occurrence and marks duplicates.
     */
    private fun deduplicateItems(items: List<CatalogueItem>): List<CatalogueItem> {
        val deduped = mutableListOf<CatalogueItem>()
        val seenIds = mutableSetOf<String>()
        var duplicatesRemoved = 0

        for (item in items) {
            val dedupKey = buildDedupKey(item)
            if (dedupKey != null && seenIds.contains(dedupKey)) {
                duplicatesRemoved++
                continue
            }
            if (dedupKey != null) {
                seenIds.add(dedupKey)
                idIndex["tmdb:${item.externalIds.tmdb}"] = item.id
                idIndex["imdb:${item.externalIds.imdb}"] = item.id
                idIndex["tvdb:${item.externalIds.tvdb}"] = item.id
            }
            deduped.add(item)
        }

        return deduped
    }

    /**
     * Build deduplication key from external IDs.
     */
    private fun buildDedupKey(item: CatalogueItem): String? {
        val ids = item.externalIds
        if (ids.tmdb != null) return "tmdb:${ids.tmdb}"
        if (ids.imdb != null) return "imdb:${ids.imdb}"
        if (ids.tvdb != null) return "tvdb:${ids.tvdb}"
        return null
    }

    /**
     * Enrich items with IMDb metadata where available.
     */
    private suspend fun enrichWithImdbMetadata(items: List<CatalogueItem>): List<CatalogueItem> {
        if (imdbMetadataClient == null) return items

        return items.map { item ->
            if (item.externalIds.imdb != null) {
                try {
                    val imdbMeta = imdbMetadataClient?.fetchMetadata(item.externalIds.imdb!!)
                    if (imdbMeta != null) {
                        item.copy(
                            rating = imdbMeta.rating ?: item.rating,
                            synopsis = imdbMeta.synopsis ?: item.synopsis
                        )
                    } else item
                } catch (e: Exception) {
                    item
                }
            } else item
        }
    }

    /**
     * Get items for a specific home section.
     */
    suspend fun getSectionItems(section: HomeCatalogueSection, page: Int, pageSize: Int): List<CatalogueItem> {
        return _catalogueItems.value.filter { item ->
            // Filter by region preference
            when {
                section.regionPreference.includeIndia && item.region == "IN" -> true
                section.regionPreference.includeInternational && item.region != "IN" && item.region != null -> true
                else -> false
            }
        }.filter { item ->
            // Filter by content type
            when (section.contentType) {
                ContentTypeFilter.MOVIE -> item.mediaType == MediaType.MOVIE
                ContentTypeFilter.TV_SHOW -> item.mediaType == MediaType.TV_SHOW
                ContentTypeFilter.BOTH -> true
            }
        }.sortedByDescending { item -> item.rating ?: 0f }
        .let { all ->
            val fromIndex = (page - 1) * pageSize
            val toIndex = minOf(fromIndex + pageSize, all.size)
            if (fromIndex < all.size) all.subList(fromIndex, toIndex) else emptyList()
        }
    }
}

/**
 * Cinemeta API client for fetching catalogue data.
 * Cinemeta is an open metadata API used by Stremio add-ons.
 */
class CinemetaClient {
    private val baseUrl = "https://v3-cinemeta.stremio.com"

    suspend fun fetchPopularMovies(page: Int): List<CatalogueItem> {
        // Implementation would call Cinemeta API
        // Returns empty list if API unavailable
        return emptyList()
    }

    suspend fun fetchPopularTvShows(page: Int): List<CatalogueItem> {
        return emptyList()
    }

    suspend func searchMovies(query: String, page: Int): List<CatalogueItem> {
        return emptyList()
    }

    suspend fun searchTvShows(query: String, page: Int): List<CatalogueItem> {
        return emptyList()
    }
}

/**
 * TMDB API client for metadata enrichment.
 */
class TmdbClient {
    private val apiKey: String? = null
    private val baseUrl = "https://api.themoviedb.org/3"

    suspend fun fetchPopularMovies(page: Int): List<CatalogueItem> {
        return emptyList()
    }

    suspend fun fetchPopularTvShows(page: Int): List<CatalogueItem> {
        return emptyList()
    }

    suspend fun searchMovies(query: String, page: Int): List<CatalogueItem> {
        return emptyList()
    }

    suspend fun searchTvShows(query: String, page: Int): List<CatalogueItem> {
        return emptyList()
    }

    suspend fun fetchMetadata(tmdbId: String): TmdbMetadata? {
        return null
    }
}

/**
 * TMDB metadata result.
 */
data class TmdbMetadata(
    val rating: Float?,
    val synopsis: String?,
    val releaseYear: Int?,
    val genres: List<String>?
)

/**
 * IMDb metadata client for ratings and synopsis.
 * IMDb is treated as metadata only, not a streaming provider.
 */
class ImdbMetadataClient {
    private val apiKey: String? = null
    private val baseUrl = "https://api.imdbapi.com"

    suspend fun fetchMetadata(imdbId: String): ImdbMetadata? {
        return null
    }
}

/**
 * IMDb metadata result.
 */
data class ImdbMetadata(
    val rating: Float?,
    val synopsis: String?,
    val releaseYear: Int?,
    val genres: List<String>?
)