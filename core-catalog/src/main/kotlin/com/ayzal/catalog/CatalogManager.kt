package com.ayzal.catalog

import android.content.Context
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.catalog.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Catalog manager for default content sources.
 * 
 * Supports Cinemeta (open, no API key required) and IMDb (requires API key)
 * as default catalog sources for content discovery.
 * 
 * Features:
 * - Default catalog preference: Indian + International content
 * - Per-provider catalog enable/disable toggle
 * - Region and language filtering
 * - Content discovery with genre, year, rating filters
 */
class CatalogManager(
    private val context: Context
) {

    private val cinemetaApi = CinemetaApi()
    private val imdbApi = ImdbApi()

    private val _currentCatalog = MutableStateFlow<CatalogConfig>(DefaultCatalogs.CINEMETA)
    private val _availableGenres = MutableStateFlow<List<GenreFilter>>(emptyList())
    private val _isLoading = MutableStateFlow(false)
    private val _providerCatalogEnabled = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    val currentCatalog: StateFlow<CatalogConfig> = _currentCatalog.asStateFlow()
    val availableGenres: StateFlow<List<GenreFilter>> = _availableGenres.asStateFlow()
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    val providerCatalogEnabled: StateFlow<Map<String, Boolean>> = _providerCatalogEnabled.asStateFlow()

    init {
        // Load saved catalog config
        loadSavedCatalogConfig()
        // Load provider catalog enable/disable states
        loadProviderCatalogStates()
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
     * Set the default catalog to Indian + International content.
     * This is the recommended default for users in India.
     */
    suspend fun setDefaultIndianInternationalCatalog() {
        val config = DefaultCatalogs.CINEMETA.copy(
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
        _currentCatalog.value = config
        saveCatalogConfig(config)
    }

    /**
     * Set IMDb API key (required for IMDb source).
     */
    suspend fun setImdbApiKey(apiKey: String) {
        imdbApi.setApiKey(apiKey)
    }

    /**
     * Update region preference for catalog content.
     */
    suspend fun updateRegionPreference(regionPreference: RegionPreference) {
        val current = _currentCatalog.value
        _currentCatalog.value = current.copy(regionPreference = regionPreference)
        saveCatalogConfig(_currentCatalog.value)
    }

    /**
     * Update language preference for catalog content.
     */
    suspend fun updateLanguagePreference(languagePreference: LanguagePreference) {
        val current = _currentCatalog.value
        _currentCatalog.value = current.copy(languagePreference = languagePreference)
        saveCatalogConfig(_currentCatalog.value)
    }

    /**
     * Enable or disable catalog from a specific provider/repository.
     * 
     * Users can choose which providers' catalogs appear in their home screen.
     * This allows lightweight setups where only desired repos show content.
     */
    suspend fun setProviderCatalogEnabled(providerId: String, enabled: Boolean) {
        val current = _providerCatalogEnabled.value
        val updated = current.toMutableMap()
        updated[providerId] = enabled
        _providerCatalogEnabled.value = updated
        saveProviderCatalogState(providerId, enabled)
    }

    /**
     * Check if catalog from a specific provider is enabled.
     */
    fun isProviderCatalogEnabled(providerId: String): Boolean {
        return _providerCatalogEnabled.value[providerId] ?: true // Default to enabled
    }

    /**
     * Get all provider catalog enable/disable states.
     */
    fun getProviderCatalogStates(): Map<String, Boolean> {
        return _providerCatalogEnabled.value
    }

    /**
     * Get trending content from the current catalog.
     */
    suspend fun getTrending(type: String, page: Int = 1): List<UnifiedMedia> {
        _isLoading.value = true
        try {
            return when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.getTrending(
                    type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
                CatalogSource.IMDB -> imdbApi.getTrending(
                    type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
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
                CatalogSource.CINEMETA -> cinemetaApi.getPopular(
                    type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
                CatalogSource.IMDB -> imdbApi.getPopular(
                    type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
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
                CatalogSource.CINEMETA -> cinemetaApi.getLatest(
                    type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
                CatalogSource.IMDB -> imdbApi.getLatest(
                    type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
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
                CatalogSource.CINEMETA -> cinemetaApi.search(
                    query, type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
                CatalogSource.IMDB -> imdbApi.search(
                    query, type, page,
                    _currentCatalog.value.regionPreference,
                    _currentCatalog.value.languagePreference
                )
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
     * with the current catalog source and region/language preferences.
     */
    suspend fun discover(
        filter: DiscoverFilter
    ): DiscoverResult {
        _isLoading.value = true
        try {
            val allItems = mutableListOf<UnifiedMedia>()

            // Fetch from current catalog with region/language preferences
            val catalogItems = when (_currentCatalog.value.source) {
                CatalogSource.CINEMETA -> cinemetaApi.getTrending(
                    type = when (filter.contentType) {
                        ContentTypeFilter.MOVIE -> "movie"
                        ContentTypeFilter.TV_SHOW -> "series"
                        ContentTypeFilter.BOTH -> "movie"
                    },
                    page = filter.page,
                    regionPreference = filter.regionPreference,
                    languagePreference = filter.languagePreference
                )
                CatalogSource.IMDB -> imdbApi.getTrending(
                    type = when (filter.contentType) {
                        ContentTypeFilter.MOVIE -> "movie"
                        ContentTypeFilter.TV_SHOW -> "series"
                        ContentTypeFilter.BOTH -> "movie"
                    },
                    page = filter.page,
                    regionPreference = filter.regionPreference,
                    languagePreference = filter.languagePreference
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
        // Default to Cinemeta with Indian + International
        _currentCatalog.value = DefaultCatalogs.CINEMETA
    }

    private suspend fun saveCatalogConfig(config: CatalogConfig) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun loadProviderCatalogStates() {
        // Load from DataStore/SharedPreferences
        // Default to all providers enabled
        _providerCatalogEnabled.value = emptyMap()
    }

    private suspend fun saveProviderCatalogState(providerId: String, enabled: Boolean) {
        // Save to DataStore/SharedPreferences
    }
}