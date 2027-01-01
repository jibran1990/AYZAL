package com.ayzal.core.mapping

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.core.model.UnifiedMedia.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DuplicateDetectorTest {

    @Test
    fun deduplicate_byExternalId() {
        val detector = DuplicateDetector()

        val item1 = UnifiedMedia(
            id = "1",
            title = "Movie A",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = listOf("Drama"),
            rating = 8.0f,
            mediaType = MediaType.MOVIE,
            providerId = "nuvio",
            externalIds = ExternalIds(tmdb = "12345")
        )

        val item2 = UnifiedMedia(
            id = "2",
            title = "Movie A",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = listOf("Drama"),
            rating = 8.0f,
            mediaType = MediaType.MOVIE,
            providerId = "stremio",
            externalIds = ExternalIds(tmdb = "12345")
        )

        val result = detector.deduplicate(listOf(item1, item2))

        assertEquals(1, result.items.size)
        assertEquals(1, result.duplicatesRemoved)
        assertTrue(result.mergedFrom["1"]?.contains("nuvio") == true)
        assertTrue(result.mergedFrom["1"]?.contains("stremio") == true)
    }

    @Test
    fun deduplicate_byTitleAndYear() {
        val detector = DuplicateDetector()

        val item1 = UnifiedMedia(
            id = "1",
            title = "Movie B",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2023,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "nuvio",
            externalIds = ExternalIds()
        )

        val item2 = UnifiedMedia(
            id = "2",
            title = "Movie B",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2023,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "cloudstream",
            externalIds = ExternalIds()
        )

        val result = detector.deduplicate(listOf(item1, item2))

        assertEquals(1, result.items.size)
        assertEquals(1, result.duplicatesRemoved)
    }

    @Test
    fun areDuplicates_sameExternalId() {
        val detector = DuplicateDetector()

        val item1 = UnifiedMedia(
            id = "1",
            title = "Test",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "a",
            externalIds = ExternalIds(imdb = "tt123456")
        )

        val item2 = UnifiedMedia(
            id = "2",
            title = "Different Title",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2025,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "b",
            externalIds = ExternalIds(imdb = "tt123456")
        )

        assertTrue(detector.areDuplicates(item1, item2))
    }

    @Test
    fun areDuplicates_different() {
        val detector = DuplicateDetector()

        val item1 = UnifiedMedia(
            id = "1",
            title = "Movie A",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "a",
            externalIds = ExternalIds()
        )

        val item2 = UnifiedMedia(
            id = "2",
            title = "Movie B",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "b",
            externalIds = ExternalIds()
        )

        assertTrue(!detector.areDuplicates(item1, item2))
    }
}