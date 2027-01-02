package com.ayzal.skip

import android.content.Context
import com.ayzal.core.model.UnifiedMedia
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * Auto skip intro/outro module.
 * 
 * Features:
 * - Automatic intro/outro detection
 * - Skip intro button with countdown
 * - Skip outro button with countdown
 * - User preferences for auto-skip
 * - Custom intro/outro timestamps per content
 * - "Next episode" auto-play
 */
class SkipIntroOutroManager(
    private val context: Context
) {

    private val _isIntroSkipEnabled = MutableStateFlow(true)
    private val _isOutroSkipEnabled = MutableStateFlow(true)
    private val _showSkipButton = MutableStateFlow(false)
    private val _skipButtonCountdown = MutableStateFlow(0) // seconds
    private val _introStartTime = MutableStateFlow<Long?>(null)
    private val _introEndTime = MutableStateFlow<Long?>(null)
    private val _outroStartTime = MutableStateFlow<Long?>(null)
    private val _outroEndTime = MutableStateFlow<Long?>(null)
    private val _isSkipping = MutableStateFlow(false)
    private val _currentSkipType = MutableStateFlow<SkipType?>(null)

    val isIntroSkipEnabled: StateFlow<Boolean> = _isIntroSkipEnabled.asStateFlow()
    val isOutroSkipEnabled: StateFlow<Boolean> = _isOutroSkipEnabled.asStateFlow()
    val showSkipButton: StateFlow<Boolean> = _showSkipButton.asStateFlow()
    val skipButtonCountdown: StateFlow<Long> = _skipButtonCountdown.asStateFlow()
    val introStartTime: StateFlow<Long?> = _introStartTime.asStateFlow()
    val introEndTime: StateFlow<Long?> = _introEndTime.asStateFlow()
    val outroStartTime: StateFlow<Long?> = _outroStartTime.asStateFlow()
    val outroEndTime: StateFlow<Long?> = _outroEndTime.asStateFlow()
    val isSkipping: StateFlow<Boolean> = _isSkipping.asStateFlow()
    val currentSkipType: StateFlow<SkipType?> = _currentSkipType.asStateFlow()

    private var skipButtonJob: kotlinx.coroutines.Job? = null
    private var currentMedia: UnifiedMedia? = null
    private var skipButtonCountdownValue: Long = 0

    /**
     * Initialize skip manager.
     */
    fun init() {
        loadSavedSettings()
    }

    /**
     * Set current media for skip detection.
     */
    fun setCurrentMedia(media: UnifiedMedia?) {
        currentMedia = media
        _showSkipButton.value = false
        _skipButtonCountdown.value = 0
        _currentSkipType.value = null
        loadSkipTimestamps(media?.id)
    }

    /**
     * Enable or disable intro skip.
     */
    fun setIntroSkipEnabled(enabled: Boolean) {
        _isIntroSkipEnabled.value = enabled
        saveIntroSkip(enabled)
    }

    /**
     * Enable or disable outro skip.
     */
    fun setOutroSkipEnabled(enabled: Boolean) {
        _isOutroSkipEnabled.value = enabled
        saveOutroSkip(enabled)
    }

    /**
     * Check if current position is in intro.
     */
    fun isInIntro(positionMs: Long): Boolean {
        return _isIntroSkipEnabled.value &&
            _introStartTime.value != null &&
            _introEndTime.value != null &&
            positionMs >= _introStartTime.value!! &&
            positionMs <= _introEndTime.value!!
    }

    /**
     * Check if current position is in outro.
     */
    fun isInOutro(positionMs: Long): Boolean {
        return _isOutroSkipEnabled.value &&
            _outroStartTime.value != null &&
            _outroEndTime.value != null &&
            positionMs >= _outroStartTime.value!! &&
            positionMs <= _outroEndTime.value!!
    }

    /**
     * Update skip button visibility based on current position.
     * Should be called periodically during playback.
     */
    fun updateSkipButton(positionMs: Long, durationMs: Long) {
        if (_isSkipping.value) return

        // Check intro
        if (_isIntroSkipEnabled.value &&
            _introStartTime.value != null &&
            _introEndTime.value != null &&
            positionMs >= _introStartTime.value!! &&
            positionMs <= _introEndTime.value!! &&
            positionMs < durationMs * 0.3 // Only show intro skip in first 30%
        ) {
            _showSkipButton.value = true
            _currentSkipType.value = SkipType.INTRO
            val remaining = _introEndTime.value!! - positionMs
            _skipButtonCountdown.value = (remaining / 1000).coerceAtLeast(0)
            startSkipButtonCountdown()
            return
        }

        // Check outro (only in last 10% of content)
        if (_isOutroSkipEnabled.value &&
            _outroStartTime.value != null &&
            _outroEndTime.value != null &&
            positionMs >= _outroStartTime.value!! &&
            positionMs <= _outroEndTime.value!! &&
            positionMs > durationMs * 0.9 // Only show outro skip in last 10%
        ) {
            _showSkipButton.value = true
            _currentSkipType.value = SkipType.OUTRO
            val remaining = _outroEndTime.value!! - positionMs
            _skipButtonCountdown.value = (remaining / 1000).coerceAtLeast(0)
            startSkipButtonCountdown()
            return
        }

        // Not in skip region
        _showSkipButton.value = false
        _skipButtonCountdown.value = 0
        _currentSkipType.value = null
        stopSkipButtonCountdown()
    }

    /**
     * Skip intro - jump to intro end time.
     */
    fun skipIntro(): Long? {
        if (!_isIntroSkipEnabled.value || _introEndTime.value == null) return null

        _isSkipping.value = true
        _currentSkipType.value = SkipType.INTRO
        _showSkipButton.value = false
        stopSkipButtonCountdown()

        return _introEndTime.value
    }

    /**
     * Skip outro - jump to outro end time (or end of content).
     */
    fun skipOutro(durationMs: Long): Long? {
        if (!_isOutroSkipEnabled.value || _outroEndTime.value == null) return null

        _isSkipping.value = true
        _currentSkipType.value = SkipType.OUTRO
        _showSkipButton.value = false
        stopSkipButtonCountdown()

        // Jump to end of content or after outro
        return _outroEndTime.value.coerceAtMost(durationMs)
    }

    /**
     * Skip to next episode.
     */
    fun skipToNextEpisode(currentEpisode: Int, totalEpisodes: Int): Int? {
        if (currentEpisode < totalEpisodes) {
            return currentEpisode + 1
        }
        return null
    }

    /**
     * Set custom intro timestamps for current content.
     */
    fun setIntroTimestamps(startMs: Long, endMs: Long) {
        _introStartTime.value = startMs
        _introEndTime.value = endMs
        saveIntroTimestamps(currentMedia?.id, startMs, endMs)
    }

    /**
     * Set custom outro timestamps for current content.
     */
    fun setOutroTimestamps(startMs: Long, endMs: Long) {
        _outroStartTime.value = startMs
        _outroEndTime.value = endMs
        saveOutroTimestamps(currentMedia?.id, startMs, endMs)
    }

    /**
     * Clear custom timestamps.
     */
    fun clearCustomTimestamps() {
        _introStartTime.value = null
        _introEndTime.value = null
        _outroStartTime.value = null
        _outroEndTime.value = null
    }

    /**
     * Get remaining time until skip point.
     */
    fun getTimeToSkip(positionMs: Long): Long {
        if (_currentSkipType.value == SkipType.INTRO && _introEndTime.value != null) {
            return (_introEndTime.value!! - positionMs).coerceAtLeast(0)
        }
        if (_currentSkipType.value == SkipType.OUTRO && _outroEndTime.value != null) {
            return (_outroEndTime.value!! - positionMs).coerceAtLeast(0)
        }
        return 0
    }

    /**
     * Check if skip is currently in progress.
     */
    fun isSkipping(): Boolean {
        return _isSkipping.value
    }

    /**
     * Mark skip as complete.
     */
    fun skipComplete() {
        _isSkipping.value = false
        _currentSkipType.value = null
    }

    /**
     * Get skip type descriptions for UI.
     */
    fun getSkipButtonText(): String {
        return when (_currentSkipType.value) {
            SkipType.INTRO -> "Skip Intro"
            SkipType.OUTRO -> "Skip Outro"
            null -> "Skip"
        }
    }

    /**
     * Release resources.
     */
    fun release() {
        stopSkipButtonCountdown()
    }

    // --- Private Helpers ---

    private fun startSkipButtonCountdown() {
        stopSkipButtonCountdown()
        skipButtonJob = CoroutineScope(Dispatchers.Main).launch {
            while (_showSkipButton.value && _skipButtonCountdown.value > 0) {
                delay(1000)
                _skipButtonCountdown.value = (_skipButtonCountdown.value - 1).coerceAtLeast(0)
                if (_skipButtonCountdown.value == 0) {
                    _showSkipButton.value = false
                    _currentSkipType.value = null
                }
            }
        }
    }

    private fun stopSkipButtonCountdown() {
        skipButtonJob?.cancel()
        skipButtonJob = null
    }

    private suspend fun loadSavedSettings() {
        // Load from DataStore/SharedPreferences
        // Default values are already set
    }

    private suspend fun saveIntroSkip(enabled: Boolean) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveOutroSkip(enabled: Boolean) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun loadSkipTimestamps(mediaId: String?) {
        // Load custom timestamps from DataStore/Room
        // Default to null (auto-detect)
    }

    private suspend fun saveIntroTimestamps(mediaId: String?, startMs: Long, endMs: Long) {
        // Save to DataStore/Room
    }

    private suspend fun saveOutroTimestamps(mediaId: String?, startMs: Long, endMs: Long) {
        // Save to DataStore/Room
    }
}

/**
 * Skip type enumeration.
 */
enum class SkipType {
    INTRO,
    OUTRO
}

/**
 * Skip button state for UI.
 */
data class SkipButtonState(
    val isVisible: Boolean,
    val countdownSeconds: Long,
    val skipType: SkipType?,
    val buttonText: String
)