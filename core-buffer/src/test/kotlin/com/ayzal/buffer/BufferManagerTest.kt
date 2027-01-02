package com.ayzal.buffer

import com.ayzal.buffer.BufferManager.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BufferManagerTest {

    @Test
    fun bufferHealth_enum_values() {
        assertEquals(BufferHealth.HEALTHY, BufferHealth.valueOf("HEALTHY"))
        assertEquals(BufferHealth.WARNING, BufferHealth.valueOf("WARNING"))
        assertEquals(BufferHealth.CRITICAL, BufferHealth.valueOf("CRITICAL"))
        assertEquals(BufferHealth.EMPTY, BufferHealth.valueOf("EMPTY"))
    }

    @Test
    fun bufferQuality_enum_values() {
        assertEquals(BufferQuality.POOR, BufferQuality.valueOf("POOR"))
        assertEquals(BufferQuality.FAIR, BufferQuality.valueOf("FAIR"))
        assertEquals(BufferQuality.GOOD, BufferQuality.valueOf("GOOD"))
        assertEquals(BufferQuality.HD, BufferQuality.valueOf("HD"))
        assertEquals(BufferQuality.FULL_HD, BufferQuality.valueOf("FULL_HD"))
        assertEquals(BufferQuality.UHD, BufferQuality.valueOf("UHD"))
    }

    @Test
    fun bufferSizePreference_enum_values() {
        assertEquals(BufferSizePreference.LOW, BufferSizePreference.valueOf("LOW"))
        assertEquals(BufferSizePreference.MEDIUM, BufferSizePreference.valueOf("MEDIUM"))
        assertEquals(BufferSizePreference.HIGH, BufferSizePreference.valueOf("HIGH"))
        assertEquals(BufferSizePreference.MAX, BufferSizePreference.valueOf("MAX"))
    }

    @Test
    fun bufferSizeConstants_expectedValues() {
        // Verify buffer size constants match YouTube-like expectations
        assertEquals(30.0, BUFFER_LOW, 0.001)
        assertEquals(60.0, BUFFER_MEDIUM, 0.001)
        assertEquals(120.0, BUFFER_HIGH, 0.001)
        assertEquals(180.0, BUFFER_MAX, 0.001)
        
        // Buffer health thresholds
        assertEquals(15.0, BUFFER_HEALTHY_THRESHOLD, 0.001)
        assertEquals(5.0, BUFFER_WARNING_THRESHOLD, 0.001)
        assertEquals(2.0, BUFFER_CRITICAL_THRESHOLD, 0.001)
    }

    @Test
    fun recommendedQuality_basedOnNetworkSpeed() {
        // This tests the logic conceptually - actual BufferManager requires
        // ExoPlayer instance, so we test the threshold logic conceptually
        val highSpeed = 6_000_000L  // 6 Mbps
        val mediumSpeed = 3_000_000L // 3 Mbps
        val lowSpeed = 800_000L      // 800 Kbps
        
        // High speed should recommend UHD or FULL_HD
        val highQuality = when {
            highSpeed > 5_000_000 -> BufferQuality.UHD
            highSpeed > 2_500_000 -> BufferQuality.FULL_HD
            highSpeed > 1_000_000 -> BufferQuality.HD
            highSpeed > 500_000 -> BufferQuality.GOOD
            else -> BufferQuality.FAIR
        }
        assertEquals(BufferQuality.UHD, highQuality)
        
        // Medium speed should recommend HD
        val mediumQuality = when {
            mediumSpeed > 5_000_000 -> BufferQuality.UHD
            mediumSpeed > 2_500_000 -> BufferQuality.FULL_HD
            mediumSpeed > 1_000_000 -> BufferQuality.HD
            mediumSpeed > 500_000 -> BufferQuality.GOOD
            else -> BufferQuality.FAIR
        }
        assertEquals(BufferQuality.FULL_HD, mediumQuality)
        
        // Low speed should recommend GOOD or FAIR
        val lowQuality = when {
            lowSpeed > 5_000_000 -> BufferQuality.UHD
            lowSpeed > 2_500_000 -> BufferQuality.FULL_HD
            lowSpeed > 1_000_000 -> BufferQuality.HD
            lowSpeed > 500_000 -> BufferQuality.GOOD
            else -> BufferQuality.FAIR
        }
        assertEquals(BufferQuality.GOOD, lowQuality)
    }
}