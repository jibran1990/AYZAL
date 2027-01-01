package com.ayzal.core.mapping

import com.ayzal.core.model.UnifiedEpisode
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.core.model.UnifiedMedia.MediaType
import com.ayzal.core.model.UnifiedStream
import com.ayzal.core.model.UnifiedSubtitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class MappingResultTest {

    @Test
    fun mappingResult_createsWithMappedAndErrors() {
        val result = MappingResult(
            mapped = listOf("a", "b"),
            errors = listOf(MappingError("x", "failed")),
            providerId = "test-provider",
            ecosystem = "TEST"
        )

        assertEquals(2, result.mapped.size)
        assertEquals(1, result.errors.size)
        assertEquals("test-provider", result.providerId)
        assertEquals("TEST", result.ecosystem)
    }

    @Test
    fun mappingError_hasSourceAndMessage() {
        val error = MappingError("item-1", "parse failed")
        assertEquals("item-1", error.sourceId)
        assertEquals("parse failed", error.error)
        assertTrue(error.exception == null)
    }

    @Test
    fun dedupResult_tracksDuplicatesAndMergeSources() {
        val result = DedupResult(
            items = listOf(UnifiedMedia(
                id = "1",
                title = "Movie",
                poster = null,
                background = null,
                description = null,
                releaseYear = 2024,
                genres = emptyList(),
                rating = null,
                mediaType = MediaType.MOVIE,
                providerId = "nuvio",
                externalIds = ExternalIds()
            )),
            duplicatesRemoved = 3,
            mergedFrom = mapOf("1" to listOf("nuvio", "stremio"))
        )

        assertEquals(1, result.items.size)
        assertEquals(3, result.duplicatesRemoved)
        assertTrue(result.mergedFrom["1"]?.contains("nuvio") == true)
        assertTrue(result.mergedFrom["1"]?.contains("stremio") == true)
    }

    @Test
    fun duplicateDetector_emptyListReturnsEmpty() {
        val detector = DuplicateDetector()
        val result = detector.deduplicate(emptyList())

        assertEquals(0, result.items.size)
        assertEquals(0, result.duplicatesRemoved)
    }

    @Test
    fun duplicateDetector_singleItemNoDuplicates() {
        val detector = DuplicateDetector()
        val item = UnifiedMedia(
            id = "1",
            title = "Solo",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "test",
            externalIds = ExternalIds()
        )

        val result = detector.deduplicate(listOf(item))

        assertEquals(1, result.items.size)
        assertEquals(0, result.duplicatesRemoved)
        assertTrue(result.mergedFrom["1"]?.contains("test") == true)
    }

    @Test
    fun duplicateDetector_differentTypesNotDuplicates() {
        val detector = DuplicateDetector()

        val movie = UnifiedMedia(
            id = "1",
            title = "Same Name",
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

        val show = UnifiedMedia(
            id = "2",
            title = "Same Name",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2024,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.TV_SHOW,
            providerId = "b",
            externalIds = ExternalIds()
        )

        val result = detector.deduplicate(listOf(movie, show))

        // Different media types should not be deduplicated
        assertEquals(2, result.items.size)
        assertEquals(0, result.duplicatesRemoved)
    }

    @Test
    fun duplicateDetector_differentYearsNotDuplicates() {
        val detector = DuplicateDetector()

        val item2024 = UnifiedMedia(
            id = "1",
            title = "Movie",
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

        val item2023 = UnifiedMedia(
            id = "2",
            title = "Movie",
            poster = null,
            background = null,
            description = null,
            releaseYear = 2023,
            genres = emptyList(),
            rating = null,
            mediaType = MediaType.MOVIE,
            providerId = "b",
            externalIds = ExternalIds()
        )

        val result = detector.deduplicate(listOf(item2024, item2023))

        assertEquals(2, result.items.size)
        assertEquals(0, result.duplicatesRemoved)
    }

    @Test
    fun providerResultMapper_interfaceHasRequiredMethods() {
        // Verify the interface contract by checking all methods exist
        val mapper: ProviderResultMapper = object : ProviderResultMapper {
            override val ecosystem: String = "TEST"
            override fun mapCatalogue(raw: Any, providerId: String): MappingResult<UnifiedMedia> =
                MappingResult(mapped = emptyList(), providerId = providerId, ecosystem = ecosystem)
            override fun mapMetadata(raw: Any, providerId: String): MappingResult<UnifiedMedia> =
                MappingResult(mapped = emptyList(), providerId = providerId, ecosystem = ecosystem)
            override fun mapStreams(raw: Any, providerId: String): MappingResult<UnifiedStream> =
                MappingResult(mapped = emptyList(), providerId = providerId, ecosystem = ecosystem)
            override fun mapSubtitles(raw: Any, providerId: String): MappingResult<UnifiedSubtitle> =
                MappingResult(mapped = emptyList(), providerId = providerId, ecosystem = ecosystem)
            override fun mapEpisodes(raw: Any, providerId: String): MappingResult<UnifiedEpisode> =
                MappingResult(mapped = emptyList(), providerId = providerId, ecosystem = ecosystem)
        }

        assertEquals("TEST", mapper.ecosystem)
        assertTrue(mapper.mapCatalogue("", "p").mapped.isEmpty())
        assertTrue(mapper.mapMetadata("", "p").mapped.isEmpty())
        assertTrue(mapper.mapStreams("", "p").mapped.isEmpty())
        assertTrue(mapper.mapSubtitles("", "p").mapped.isEmpty())
        assertTrue(mapper.mapEpisodes("", "p").mapped.isEmpty())
    }
}
