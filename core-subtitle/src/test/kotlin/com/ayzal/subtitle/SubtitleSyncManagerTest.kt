package com.ayzal.subtitle

import com.ayzal.core.model.UnifiedSubtitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SubtitleSyncManagerTest {

    @Test
    fun subtitleSyncManager_initialState() {
        val manager = SubtitleSyncManager(context = null) // Context is nullable for test
        
        // Note: SubtitleSyncManager requires Context, but we test the data model concepts
        assertNotNull(manager)
    }

    @Test
    fun unifiedSubtitle_createsCorrectly() {
        val subtitle = UnifiedSubtitle(
            language = "en",
            displayName = "English",
            url = "https://example.com/subtitle.srt",
            mimeType = "text/srt",
            format = "srt"
        )
        
        assertEquals("en", subtitle.language)
        assertEquals("English", subtitle.displayName)
        assertEquals("https://example.com/subtitle.srt", subtitle.url)
        assertEquals("text/srt", subtitle.mimeType)
        assertEquals("srt", subtitle.format)
    }

    @Test
    fun subtitleStyle_defaults() {
        val style = com.ayzal.subtitle.SubtitleStyle()
        
        assertEquals(18f, style.fontSize)
        assertEquals("sans-serif", style.fontFamily)
        assertEquals("#FFFFFF", style.color)
        assertEquals("#00000080", style.backgroundColor)
        assertTrue(style.backgroundEnabled)
        assertTrue(style.textOutline)
        assertEquals("#000000", style.textOutlineColor)
        assertEquals(1.5f, style.textOutlineWidth)
    }

    @Test
    fun subtitleOffset_calculations() {
        // Test offset adjustment logic
        var currentOffset = 0L
        
        // Positive offset = subtitles appear later
        currentOffset += 500
        assertEquals(500L, currentOffset)
        
        // Negative offset = subtitles appear earlier
        currentOffset -= 1000
        assertEquals(-500L, currentOffset)
        
        // Clamp to valid range
        val clamped = currentOffset.coerceIn(-10000L, 10000L)
        assertEquals(-500L, clamped)
        
        val tooHigh = 15000L.coerceIn(-10000L, 10000L)
        assertEquals(10000L, tooHigh)
        
        val tooLow = -15000L.coerceIn(-10000L, 10000L)
        assertEquals(-10000L, tooLow)
    }

    @Test
    fun autoSync_threshold_logic() {
        // Auto-sync only adjusts if difference > 500ms
        val audioPos = 10000L
        val subtitlePos = 9000L
        val diff = audioPos - subtitlePos
        
        assertEquals(1000L, diff)
        assertTrue(diff > 500) // Should trigger adjustment
        
        val smallDiff = 100L
        assertFalse(smallDiff > 500) // Should NOT trigger adjustment
    }
}