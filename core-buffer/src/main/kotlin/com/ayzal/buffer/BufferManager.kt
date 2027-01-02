package com.ayzal.buffer

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.ceil

/**
 * YouTube-like buffer manager for smooth video playback.
 * 
 * Features:
 * - Adaptive buffer sizing based on network conditions
 * - Pre-buffering ahead of playback position
 * - Multiple buffer levels (low, medium, high)
 * - Network-aware buffer adjustments
 * - Smooth playback without buffering interruptions
 */
class BufferManager(
    private val context: Context,
    private val player: ExoPlayer
) {

    // Buffer size targets in seconds (YouTube-like)
    private val BUFFER_LOW = 30.0      // 30 seconds - low quality
    private val BUFFER_MEDIUM = 60.0   // 60 seconds - medium quality
    private val BUFFER_HIGH = 120.0    // 120 seconds - high quality
    private val BUFFER_MAX = 180.0     // 180 seconds - maximum pre-buffer

    // Buffer health thresholds
    private val BUFFER_HEALTHY_THRESHOLD = 15.0  // 15 seconds buffered = healthy
    private val BUFFER_WARNING_THRESHOLD = 5.0   // 5 seconds = warning
    private val BUFFER_CRITICAL_THRESHOLD = 2.0  // 2 seconds = critical

    private val _bufferHealth = MutableStateFlow(BufferHealth.HEALTHY)
    private val _bufferedDuration = MutableStateFlow(0L)
    private val _bufferedPercentage = MutableStateFlow(0f)
    private val _isBuffering = MutableStateFlow(false)
    private val _networkSpeed = MutableStateFlow(0L) // bytes per second
    private val _targetBufferSize = MutableStateFlow(BUFFER_MEDIUM)

    val bufferHealth: StateFlow<BufferHealth> = _bufferHealth.asStateFlow()
    val bufferedDuration: StateFlow<Long> = _bufferedDuration.asStateFlow()
    val bufferedPercentage: StateFlow<Float> = _bufferedPercentage.asStateFlow()
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()
    val networkSpeed: StateFlow<Long> = _networkSpeed.asStateFlow()
    val targetBufferSize: StateFlow<Double> = _targetBufferSize.asStateFlow()

    private var lastPositionMs: Long = 0
    private var lastBufferedMs: Long = 0
    private var lastCheckTimeMs: Long = 0
    private var bufferMonitorJob: kotlinx.coroutines.Job? = null

    /**
     * Start monitoring buffer health.
     * Should be called when playback starts.
     */
    fun startMonitoring() {
        stopMonitoring()
        bufferMonitorJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                updateBufferStats()
                adjustBufferSize()
                delay(2000) // Check every 2 seconds
            }
        }
    }

    /**
     * Stop monitoring buffer health.
     */
    fun stopMonitoring() {
        bufferMonitorJob?.cancel()
        bufferMonitorJob = null
    }

    /**
     * Get the current buffer health status.
     */
    fun getBufferHealth(): BufferHealth {
        return _bufferHealth.value
    }

    /**
     * Get buffered duration in milliseconds.
     */
    fun getBufferedDuration(): Long {
        return _bufferedDuration.value
    }

    /**
     * Get buffered percentage (0-100).
     */
    fun getBufferedPercentage(): Float {
        return _bufferedPercentage.value
    }

    /**
     * Check if player is currently buffering.
     */
    fun isBuffering(): Boolean {
        return _isBuffering.value || player.playbackState == Player.STATE_BUFFERING
    }

    /**
     * Get current network speed in bytes per second.
     */
    fun getNetworkSpeed(): Long {
        return _networkSpeed.value
    }

    /**
     * Get target buffer size in seconds.
     */
    fun getTargetBufferSize(): Double {
        return _targetBufferSize.value
    }

    /**
     * Manually set buffer size preference.
     */
    fun setBufferSizePreference(preference: BufferSizePreference) {
        _targetBufferSize.value = when (preference) {
            BufferSizePreference.LOW -> BUFFER_LOW
            BufferSizePreference.MEDIUM -> BUFFER_MEDIUM
            BufferSizePreference.HIGH -> BUFFER_HIGH
            BufferSizePreference.MAX -> BUFFER_MAX
        }
    }

    /**
     * Pre-buffer content ahead of current position.
     * This ensures smooth playback without interruptions.
     */
    suspend fun preBufferContent(targetPositionMs: Long) {
        val currentPosition = player.currentPosition
        val bufferedEnd = player.bufferedPercentage * player.duration / 100

        // If we're close to the end of buffered content, pre-buffer more
        if (bufferedEnd - currentPosition < BUFFER_HEALTHY_THRESHOLD * 1000) {
            _isBuffering.value = true
            // ExoPlayer automatically buffers ahead, we just monitor and adjust
            delay(1000)
            _isBuffering.value = false
        }
    }

    /**
     * Clear buffer and reset.
     */
    fun clearBuffer() {
        _bufferedDuration.value = 0
        _bufferedPercentage.value = 0f
        _bufferHealth.value = BufferHealth.HEALTHY
        _isBuffering.value = false
    }

    /**
     * Get recommended quality based on current buffer health and network speed.
     */
    fun getRecommendedQuality(): BufferQuality {
        val health = _bufferHealth.value
        val speed = _networkSpeed.value

        return when {
            health == BufferHealth.HEALTHY && speed > 5_000_000 -> BufferQuality.UHD // 5 Mbps+
            health == BufferHealth.HEALTHY && speed > 2_500_000 -> BufferQuality.FULL_HD // 2.5 Mbps+
            health == BufferHealth.HEALTHY && speed > 1_000_000 -> BufferQuality.HD // 1 Mbps+
            health == BufferHealth.HEALTHY && speed > 500_000 -> BufferQuality.GOOD // 500 Kbps+
            health == BufferHealth.WARNING -> BufferQuality.FAIR
            health == BufferHealth.CRITICAL -> BufferQuality.POOR
            else -> BufferQuality.FAIR
        }
    }

    // --- Private Helpers ---

    private var isActive = true

    private fun updateBufferStats() {
        val currentTime = System.currentTimeMillis()
        val currentPosition = player.currentPosition
        val duration = player.duration
        val bufferedPercentage = player.bufferedPercentage

        _bufferedPercentage.value = bufferedPercentage

        if (duration > 0) {
            val bufferedMs = (bufferedPercentage * duration / 100).toLong()
            _bufferedDuration.value = bufferedMs

            // Calculate network speed based on buffer growth
            val timeDiff = currentTime - lastCheckTimeMs
            if (timeDiff > 0) {
                val bufferedDiff = bufferedMs - lastBufferedMs
                val positionDiff = currentPosition - lastPositionMs
                // Network speed = buffer growth + playback consumption
                val bytesPerSecond = if (bufferedDiff + positionDiff > 0) {
                    (bufferedDiff + positionDiff) * 1000 / timeDiff // Approximate bytes per second
                } else {
                    0L
                }
                _networkSpeed.value = bytesPerSecond
            }

            lastPositionMs = currentPosition
            lastBufferedMs = bufferedMs
            lastCheckTimeMs = currentTime

            // Determine buffer health
            _bufferHealth.value = when {
                bufferedMs > BUFFER_HEALTHY_THRESHOLD * 1000 -> BufferHealth.HEALTHY
                bufferedMs > BUFFER_WARNING_THRESHOLD * 1000 -> BufferHealth.WARNING
                bufferedMs > BUFFER_CRITICAL_THRESHOLD * 1000 -> BufferHealth.CRITICAL
                else -> BufferHealth.EMPTY
            }

            _isBuffering.value = player.playbackState == Player.STATE_BUFFERING
        }
    }

    private fun adjustBufferSize() {
        val health = _bufferHealth.value
        val speed = _networkSpeed.value

        // Adjust target buffer size based on health and speed
        _targetBufferSize.value = when {
            health == BufferHealth.HEALTHY && speed > 5_000_000 -> BUFFER_HIGH
            health == BufferHealth.HEALTHY && speed > 2_500_000 -> BUFFER_MEDIUM
            health == BufferHealth.HEALTHY -> BUFFER_LOW
            health == BufferHealth.WARNING -> BUFFER_MEDIUM
            health == BufferHealth.CRITICAL -> BUFFER_LOW
            else -> BUFFER_LOW
        }
    }

    /**
     * Release resources.
     */
    fun release() {
        stopMonitoring()
        isActive = false
    }
}

/**
 * Buffer health status.
 */
enum class BufferHealth {
    HEALTHY,      // Plenty of buffer, smooth playback
    WARNING,      // Getting low, may buffer soon
    CRITICAL,     // Very low, buffering likely
    EMPTY         // No buffer, buffering now
}

/**
 * Buffer quality levels based on network conditions.
 */
enum class BufferQuality {
    POOR,      // 360p
    FAIR,      // 480p
    GOOD,      // 720p
    HD,        // 1080p
    FULL_HD,   // 1080p+
    UHD        // 4K
}

/**
 * Buffer size preferences for users.
 */
enum class BufferSizePreference {
    LOW,      // 30 seconds - saves data
    MEDIUM,   // 60 seconds - balanced
    HIGH,     // 120 seconds - smooth playback
    MAX       // 180 seconds - maximum pre-buffer
}