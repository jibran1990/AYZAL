package com.ayzal.skip

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.core.model.UnifiedMedia.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SkipIntroOutroManagerTest {

    @Test
    fun skipType_enum_values() {
        assertEquals(SkipType.INTRO, SkipType.valueOf("INTRO"))
        assertEquals(SkipType.OUTRO, SkipType.valueOf("OUTRO"))
    }

    @Test
    fun isInIntro_returnsCorrectly() {
        val manager = SkipIntroOutroManager(context = null)
        
        // Set intro timestamps
        manager.setIntroTimestamps(startMs = 10000, endMs = 60000)
        
        // Position inside intro
        assertTrue(manager.isInIntro(30000))
        
        // Position before intro
        assertFalse(manager.isInIntro(5000))
        
        // Position after intro
        assertFalse(manager.isInIntro(70000))
        
        // Intro disabled
        manager.setIntroSkipEnabled(false)
        assertFalse(manager.isInIntro(30000))
    }

    @Test
    fun isInOutro_returnsCorrectly() {
        val manager = SkipIntroOutroManager(context = null)
        
        // Set outro timestamps (content is 3600 seconds = 1 hour)
        manager.setOutroTimestamps(startMs = 3300000, endMs = 3500000)
        
        // Position inside outro
        assertTrue(manager.isInOutro(3400000))
        
        // Position before outro
        assertFalse(manager.isInOutro(3200000))
        
        // Position after outro
        assertFalse(manager.isInOutro(3600000))
        
        // Outro disabled
        manager.setOutroSkipEnabled(false)
        assertFalse(manager.isInOutro(3400000))
    }

    @Test
    fun skipIntro_returnsEndTime() {
        val manager = SkipIntroOutroManager(context = null)
        manager.setIntroTimestamps(startMs = 10000, endMs = 60000)
        
        val skipTo = manager.skipIntro()
        assertNotNull(skipTo)
        assertEquals(60000L, skipTo)
    }

    @Test
    fun skipOutro_returnsEndTime() {
        val manager = SkipIntroOutroManager(context = null)
        manager.setOutroTimestamps(startMs = 3300000, endMs = 3500000)
        
        val skipTo = manager.skipOutro(durationMs = 3600000)
        assertNotNull(skipTo)
        assertEquals(3500000L, skipTo)
    }

    @Test
    fun skipToNextEpisode() {
        val manager = SkipIntroOutroManager(context = null)
        
        // Has next episode
        val next = manager.skipToNextEpisode(currentEpisode = 1, totalEpisodes = 10)
        assertEquals(2, next)
        
        // No next episode (last one)
        val noNext = manager.skipToNextEpisode(currentEpisode = 10, totalEpisodes = 10)
        assertNull(noNext)
    }

    @Test
    fun getSkipButtonText() {
        val manager = SkipIntroOutroManager(context = null)
        
        // Test via skipIntro which sets currentSkipType
        manager.setIntroTimestamps(startMs = 10000, endMs = 60000)
        manager.skipIntro()
        assertEquals("Skip Intro", manager.getSkipButtonText())
        
        manager.setOutroTimestamps(startMs = 3300000, endMs = 3500000)
        manager.skipOutro(durationMs = 3600000)
        assertEquals("Skip Outro", manager.getSkipButtonText())
    }

    @Test
    fun unifiedMedia_createsCorrectly() {
        val media = UnifiedMedia(
            id = "movie_1",
            title = "Test Movie",
            poster = "https://example.com/poster.jpg",
            background = "https://example.com/backdrop.jpg",
            description = "A test movie",
            releaseYear = 2024,
            genres = listOf("Action", "Drama"),
            rating = 8.5f,
            mediaType = MediaType.MOVIE,
            providerId = "cinemeta",
            externalIds = ExternalIds(tmdb = "12345", imdb = "tt67890")
        )
        
        assertEquals("movie_1", media.id)
        assertEquals("Test Movie", media.title)
        assertEquals(MediaType.MOVIE, media.mediaType)
        assertEquals("12345", media.externalIds.tmdb)
        assertEquals("tt67890", media.externalIds.imdb)
    }
}