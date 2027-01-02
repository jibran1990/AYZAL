package com.ayzal.catalog

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.catalog.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Catalog manager for default content sources.
 * 
 * Supports Cinemeta (open, no API key required) and IMDb (requires API key)
 * as default catalog sources for content discovery.
 */
class CatalogManager(
    private val context: Context
) {

    private val cinemetaApi = CinemetaApi()
    private val imdbApi = ImdbApi()

    private val _currentCatalog = MutableStateFlow<CatalogConfig>(DefaultCatalogs.CINEMETA)
    private val _availableGenres = MutableStateFlow<List<GenreFilter>>(emptyList())
    private val _isLoading = MutableStateFlow(false)

    val currentCatalog: StateFlow<CatalogConfig> = _currentCatalog.asStateFlow()
    val availableGenres: StateFlow<List<GenreFilter>> = _availableGenres.asStateFlow()
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        // Load saved catalog config
        loadSavedCatalogConfig()
    }

    /**
     * Set the default catalog source.
     * 
     * Users can switch between Cinemeta and IMDb as their default
     * content discovery source.
     */
    suspend fun setCatalogSource(source: CatalogSource) {
        val config = DefaultCatalogs.getDefault(source)
        _currentCatalog.value = config
        saveCatalogConfig(config)
    }

    /**
     * Get the current catalog source.
     */
    suspend fun getCatalogSource(): CatalogSource {
        return _currentCatalog.value.source
    }

    /**
     * Set IMDb API key (required for IMDb source).
     */
    suspend fun setImdbApiKey(apiKey: String) {
        imdbApi.setApiKey(apiKey)
    }

    /**
     * Get trending content from the current catalog.
     */
    suspend fun getTrending(type: String, page: Int = 1): List<UnifiedMedia> {
        _isLoading.value = true
        try {
            return when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.getTrending(type, page)
                CatalogSource.IMDB -> imdbApi.getTrending(type, page)
                CatalogSource.CUSTOM -> emptyList()
            }
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Get popular content from the current catalog.
     */
    suspend fun getPopular(type: String, page: Int = 1): List<UnifiedMedia> {
        _isLoading.value = true
        try {
            return when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.getPopular(type, page)
                CatalogSource.IMDB -> imdbApi.getPopular(type, page)
                CatalogSource.CUSTOM -> emptyList()
            }
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Get latest content from the current catalog.
     */
    suspend fun getLatest(type: String, page: Int = 1): List<UnifiedMedia> {
        _isLoading.value = true
        try {
            return when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.getLatest(type, page)
                CatalogSource.IMDB -> imdbApi.getLatest(type, page)
                CatalogSource.CUSTOM -> emptyList()
            }
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Search content in the current catalog.
     */
    suspend fun search(query: String, type: String?, page: Int = 1): List<UnifiedMedia> {
        _isLoading.value = true
        try {
            return when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.search(query, type, page)
                CatalogSource.IMDB -> imdbApi.search(query, type, page)
                CatalogSource.CUSTOM -> emptyList()
            }
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Get available genres for content filtering.
     */
    suspend fun getGenres(type: String): List<GenreFilter> {
        val genres = when (_currentCatalog.value.source) {
            CatalogSource.CINEMETA -> cinemetaApi.getGenres(type)
            CatalogSource.IMDB -> imdbApi.getGenres(type)
            CatalogSource.CUSTOM -> emptyList()
        }
        _availableGenres.value = genres
        return genres
    }

    /**
     * Get content filtered by type, genre, year, and rating.
     * 
     * This is the main discover function that combines filtering
     * with the current catalog source.
     */
    suspend fun discover(
        filter: DiscoverFilter
    ): DiscoverResult {
        _isLoading.value = true
        try {
            val allItems = mutableListOf<UnifiedMedia>()

            // Fetch from current catalog
            val catalogItems = when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.getTrending(
                    type = when (filter.contentType) {
                        ContentTypeFilter.MOVIE -> "movie"
                        ContentTypeFilter.TV_SHOW -> "series"
                        ContentTypeFilter.BOTH -> "movie"
                    },
                    page = filter.page
                )
                CatalogSource.IMDB -> imdbApi.getTrending(
                    type = when (filter.contentType) {
                        ContentTypeFilter.MOVIE -> "movie"
                        ContentTypeFilter.TV_SHOW -> "series"
                        ContentTypeFilter.BOTH -> "movie"
                    },
                    page = filter.page
                )
                CatalogSource.CUSTOM -> emptyList()
            }

            allItems.addAll(catalogItems)

            // Apply genre filter
            val selectedGenres = filter.genres.filter { it.isSelected }.map { it.id }
            val filteredItems = if (selectedGenres.isNotEmpty()) {
                allItems.filter { media ->
                    media.genres.any { genre ->
                        selectedGenres.contains(genre.lowercase())
                    }
                }
            } else {
                allItems
            }

            // Apply year filter
            val yearFiltered = if (filter.year != null) {
                filteredItems.filter { media ->
                    media.releaseYear == filter.year
                }
            } else {
                filteredItems
            }

            // Apply rating filter
            val ratingFiltered = if (filter.minRating != null) {
                yearFiltered.filter { media ->
                    media.rating != null && media.rating >= filter.minRating!!
                }
            } else {
                yearFiltered
            }

            // Apply sort
            val sortedItems = when (filter.sortBy) {
                SortBy.RATING -> ratingFiltered.sortedByDescending { it.rating ?: 0f }
                SortBy.RELEASE_DATE -> ratingFiltered.sortedByDescending { it.releaseYear ?: 0 }
                SortBy.ALPHABETICAL -> ratingFiltered.sortedBy { it.title }
                SortBy.TRENDING -> ratingFiltered // Already sorted by trending from API
                SortBy.POPULARITY -> ratingFiltered
            }

            // Apply pagination
            val startIndex = (filter.page - 1) * filter.pageSize
            val endIndex = minOf(startIndex + filter.pageSize, sortedItems.size)
            val pageItems = if (startIndex < sortedItems.size) {
                sortedItems.subList(startIndex, endIndex)
            } else {
                emptyList()
            }

            return DiscoverResult(
                items = pageItems,
                totalCount = sortedItems.size,
                page = filter.page,
                pageSize = filter.pageSize,
                hasMore = endIndex < sortedItems.size,
                source = _currentCatalog.value.source
            )
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Check if IMDb is available (requires API key).
     */
    fun isImdbAvailable(): Boolean {
        return true // Always available, but requires API key
    }

    /**
     * Check if Cinemeta is available (no API key required).
     */
    fun isCinemetaAvailable(): Boolean {
        return true // Always available
    }

    // --- Private Helpers ---

    private suspend fun loadSavedCatalogConfig() {
        // Load from DataStore/SharedPreferences
        // Default to Cinemeta
        _currentCatalog.value = DefaultCatalogs.CINEMETA
    }

    private suspend fun saveCatalogConfig(config: CatalogConfig) {
        // Save to DataStore/SharedPreferences
    }
}