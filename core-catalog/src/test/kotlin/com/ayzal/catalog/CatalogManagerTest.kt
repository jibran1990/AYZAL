package com.ayzal.catalog

import com.ayzal.catalog.model.*
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.core.model.UnifiedMedia.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CatalogManagerTest {

    @Test
    fun defaultCatalogs_cinemeta_hasIndianInternational() {
        val cinemeta = DefaultCatalogs.CINEMETA
        assertEquals(CatalogSource.CINEMETA, cinemeta.source)
        assertTrue(cinemeta.regionPreference.includeIndia)
        assertTrue(cinemeta.regionPreference.includeInternational)
        assertFalse(cinemeta.regionPreference.includeUnitedStates)
        assertEquals("en", cinemeta.languagePreference.primaryLanguage)
        assertEquals("hi", cinemeta.languagePreference.secondaryLanguage)
        assertTrue(cinemeta.languagePreference.preferredLanguages.contains("ta"))
        assertTrue(cinemeta.languagePreference.preferredLanguages.contains("bn"))
    }

    @Test
    fun defaultCatalogs_imdb_requiresApiKey() {
        val imdb = DefaultCatalogs.IMDB
        assertEquals(CatalogSource.IMDB, imdb.source)
        assertFalse(imdb.isEnabled) // IMDb requires API key, disabled by default
    }

    @Test
    fun catalogConfig_copy_preservesValues() {
        val original = DefaultCatalogs.CINEMETA
        val copied = original.copy(isEnabled = false)
        
        assertEquals(CatalogSource.CINEMETA, copied.source)
        assertFalse(copied.isEnabled)
        assertTrue(copied.regionPreference.includeIndia)
    }

    @Test
    fun genreFilter_createsCorrectly() {
        val genre = GenreFilter(id = "action", name = "Action")
        assertEquals("action", genre.id)
        assertEquals("Action", genre.name)
        assertFalse(genre.isSelected)

        val indiaGenre = GenreFilter(id = "bollywood", name = "Bollywood", region = "INDIA")
        assertEquals("INDIA", indiaGenre.region)
    }

    @Test
    fun discoverFilter_defaults() {
        val filter = DiscoverFilter()
        assertEquals(ContentTypeFilter.BOTH, filter.contentType)
        assertTrue(filter.genres.isEmpty())
        assertNull(filter.year)
        assertNull(filter.minRating)
        assertEquals(SortBy.POPULARITY, filter.sortBy)
        assertEquals(1, filter.page)
        assertEquals(20, filter.pageSize)
    }

    @Test
    fun discoverResult_createsCorrectly() {
        val media = UnifiedMedia(
            id = "1",
            title = "Test Movie",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = emptyList(),
            rating = 8.0f,
            mediaType = MediaType.MOVIE,
            providerId = "cinemeta",
            externalIds = ExternalIds()
        )
        
        val result = DiscoverResult(
            items = listOf(media),
            totalCount = 1,
            page = 1,
            pageSize = 20,
            hasMore = false,
            source = CatalogSource.CINEMETA
        )
        
        assertEquals(1, result.items.size)
        assertEquals(1, result.totalCount)
        assertFalse(result.hasMore)
        assertEquals(CatalogSource.CINEMETA, result.source)
    }

    @Test
    fun sortBy_enum_values() {
        assertEquals(SortBy.POPULARITY, SortBy.valueOf("POPULARITY"))
        assertEquals(SortBy.RATING, SortBy.valueOf("RATING"))
        assertEquals(SortBy.RELEASE_DATE, SortBy.valueOf("RELEASE_DATE"))
        assertEquals(SortBy.ALPHABETICAL, SortBy.valueOf("ALPHABETICAL"))
        assertEquals(SortBy.TRENDING, SortBy.valueOf("TRENDING"))
    }

    @Test
    fun contentTypeFilter_enum_values() {
        assertEquals(ContentTypeFilter.MOVIE, ContentTypeFilter.valueOf("MOVIE"))
        assertEquals(ContentTypeFilter.TV_SHOW, ContentTypeFilter.valueOf("TV_SHOW"))
        assertEquals(ContentTypeFilter.BOTH, ContentTypeFilter.valueOf("BOTH"))
    }
}