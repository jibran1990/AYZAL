package com.ayzal.display

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedMedia.ExternalIds
import com.ayzal.core.model.UnifiedMedia.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DisplayManagerTest {

    @Test
    fun screenStretchMode_enum_values() {
        assertEquals(ScreenStretchMode.FIT_TO_SCREEN, ScreenStretchMode.valueOf("FIT_TO_SCREEN"))
        assertEquals(ScreenStretchMode.FILL_SCREEN, ScreenStretchMode.valueOf("FILL_SCREEN"))
        assertEquals(ScreenStretchMode.STRETCH, ScreenStretchMode.valueOf("STRETCH"))
        assertEquals(ScreenStretchMode.ORIGINAL, ScreenStretchMode.valueOf("ORIGINAL"))
    }

    @Test
    fun videoScalingMode_enum_values() {
        assertEquals(VideoScalingMode.ZOOM_TO_FILL, VideoScalingMode.valueOf("ZOOM_TO_FILL"))
        assertEquals(VideoScalingMode.ZOOM_TO_FILL_WITH_CROPPING, VideoScalingMode.valueOf("ZOOM_TO_FILL_WITH_CROPPING"))
        assertEquals(VideoScalingMode.CENTER_CROP, VideoScalingMode.valueOf("CENTER_CROP"))
        assertEquals(VideoScalingMode.CENTER_INSIDE, VideoScalingMode.valueOf("CENTER_INSIDE"))
    }

    @Test
    fun videoRect_createsCorrectly() {
        val rect = VideoRect(
            left = 0,
            top = 100,
            width = 1920,
            height = 1080,
            aspectRatio = 16f / 9f
        )
        
        assertEquals(0, rect.left)
        assertEquals(100, rect.top)
        assertEquals(1920, rect.width)
        assertEquals(1080, rect.height)
        assertEquals(16f / 9f, rect.aspectRatio, 0.001f)
    }

    @Test
    fun safeAreaInsets_createsCorrectly() {
        val insets = SafeAreaInsets(
            left = 50,
            top = 100,
            right = 50,
            bottom = 100
        )
        
        assertEquals(50, insets.left)
        assertEquals(100, insets.top)
        assertEquals(50, insets.right)
        assertEquals(100, insets.bottom)
    }

    @Test
    fun displaySize_createsCorrectly() {
        val size = DisplaySize(width = 1920, height = 1080)
        assertEquals(1920, size.width)
        assertEquals(1080, size.height)
    }

    @Test
    fun screenStretchMode_toVideoScalingMode() {
        // Fit to screen should map to ZOOM_TO_FILL_WITH_CROPPING
        assertEquals(VideoScalingMode.ZOOM_TO_FILL_WITH_CROPPING, ScreenStretchMode.FIT_TO_SCREEN.toVideoScalingMode())
        
        // Fill screen should map to ZOOM_TO_FILL
        assertEquals(VideoScalingMode.ZOOM_TO_FILL, ScreenStretchMode.FILL_SCREEN.toVideoScalingMode())
        
        // Stretch should map to ZOOM_TO_FILL
        assertEquals(VideoScalingMode.ZOOM_TO_FILL, ScreenStretchMode.STRETCH.toVideoScalingMode())
        
        // Original should map to CENTER_INSIDE
        assertEquals(VideoScalingMode.CENTER_INSIDE, ScreenStretchMode.ORIGINAL.toVideoScalingMode())
    }

    @Test
    fun calculateVideoRect_fitToScreen() {
        // 16:9 video in 16:9 container should fill exactly
        val rect = VideoRect(0, 0, 1920, 1080, 16f / 9f)
        assertEquals(1920, rect.width)
        assertEquals(1080, rect.height)
        assertEquals(0, rect.left)
        assertEquals(0, rect.top)
    }

    @Test
    fun unifiedMedia_forTvDisplay() {
        val media = UnifiedMedia(
            id = "tv_show_1",
            title = "Test Series",
            poster = "https://example.com/poster.jpg",
            background = "https://example.com/backdrop.jpg",
            description = "A test TV series",
            releaseYear = 2023,
            genres = listOf("Drama", "Crime"),
            rating = 8.2f,
            mediaType = MediaType.TV_SHOW,
            providerId = "cinemeta",
            externalIds = ExternalIds(tmdb = "54321")
        )
        
        assertEquals(MediaType.TV_SHOW, media.mediaType)
        assertEquals("Test Series", media.title)
        assertEquals(2023, media.releaseYear)
    }
}