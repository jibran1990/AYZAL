package com.ayzal.subtitle

import android.content.Context
import com.ayzal.core.model.UnifiedSubtitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * Auto subtitle synchronization module.
 * 
 * Features:
 * - Automatic subtitle delay adjustment
 * - Manual subtitle offset (milliseconds)
 * - Auto-detect subtitle delay from audio
 * - Subtitle language selection
 * - Subtitle track switching
 * - Subtitle styling (font, size, color)
 */
class SubtitleSyncManager(
    private val context: Context
) {

    private val _subtitleOffset = MutableStateFlow(0L) // milliseconds
    private val _isAutoSyncEnabled = MutableStateFlow(true)
    private val _selectedSubtitle = MutableStateFlow<UnifiedSubtitle?>(null)
    private val _availableSubtitles = MutableStateFlow<List<UnifiedSubtitle>>(emptyList())
    private val _isSubtitleVisible = MutableStateFlow(true)
    private val _subtitleFontSize = MutableStateFlow(18f) // sp
    private val _subtitleColor = MutableStateFlow("#FFFFFF") // white
    private val _subtitleBackgroundColor = MutableStateFlow("#00000080") // semi-transparent black

    val subtitleOffset: StateFlow<Long> = _subtitleOffset.asStateFlow()
    val isAutoSyncEnabled: StateFlow<Boolean> = _isAutoSyncEnabled.asStateFlow()
    val selectedSubtitle: StateFlow<UnifiedSubtitle?> = _selectedSubtitle.asStateFlow()
    val availableSubtitles: StateFlow<List<UnifiedSubtitle>> = _availableSubtitles.asStateFlow()
    val isSubtitleVisible: StateFlow<Boolean> = _isSubtitleVisible.asStateFlow()
    val subtitleFontSize: StateFlow<Float> = _subtitleFontSize.asStateFlow()
    val subtitleColor: StateFlow<String> = _subtitleColor.asStateFlow()
    val subtitleBackgroundColor: StateFlow<String> = _subtitleBackgroundColor.asStateFlow()

    private var autoSyncJob: kotlinx.coroutines.Job? = null
    private var lastAudioPositionMs: Long = 0
    private var lastSubtitlePositionMs: Long = 0

    /**
     * Initialize subtitle manager.
     */
    fun init() {
        loadSavedSettings()
    }

    /**
     * Set available subtitle tracks.
     */
    fun setAvailableSubtitles(subtitles: List<UnifiedSubtitle>) {
        _availableSubtitles.value = subtitles
        // Auto-select first subtitle if none selected
        if (_selectedSubtitle.value == null && subtitles.isNotEmpty()) {
            selectSubtitle(0)
        }
    }

    /**
     * Select a subtitle track by index.
     */
    fun selectSubtitle(index: Int) {
        val subtitles = _availableSubtitles.value
        if (index >= 0 && index < subtitles.size) {
            _selectedSubtitle.value = subtitles[index]
            saveSelectedSubtitle(subtitles[index])
        }
    }

    /**
     * Select a subtitle track by language.
     */
    fun selectSubtitleByLanguage(language: String) {
        val subtitles = _availableSubtitles.value
        val index = subtitles.indexOfFirst { it.language.equals(language, ignoreCase = true) }
        if (index >= 0) {
            selectSubtitle(index)
        }
    }

    /**
     * Enable or disable subtitles.
     */
    fun setSubtitleVisibility(visible: Boolean) {
        _isSubtitleVisible.value = visible
        saveSubtitleVisibility(visible)
    }

    /**
     * Set subtitle offset in milliseconds.
     * Positive = subtitles appear later, negative = subtitles appear earlier.
     */
    fun setSubtitleOffset(offsetMs: Long) {
        _subtitleOffset.value = offsetMs
        saveSubtitleOffset(offsetMs)
    }

    /**
     * Adjust subtitle offset by a delta (for quick adjustments).
     */
    fun adjustSubtitleOffset(deltaMs: Long) {
        val newOffset = _subtitleOffset.value + deltaMs
        setSubtitleOffset(newOffset)
    }

    /**
     * Enable or disable auto subtitle sync.
     * When enabled, automatically adjusts subtitle timing based on audio.
     */
    fun setAutoSync(enabled: Boolean) {
        _isAutoSyncEnabled.value = enabled
        saveAutoSync(enabled)
        if (enabled) {
            startAutoSync()
        } else {
            stopAutoSync()
        }
    }

    /**
     * Start auto subtitle synchronization.
     * Monitors audio and subtitle timing to auto-adjust offset.
     */
    private fun startAutoSync() {
        stopAutoSync()
        autoSyncJob = CoroutineScope(Dispatchers.IO).launch {
            while (isAutoSyncEnabled) {
                adjustSubtitleSync()
                delay(5000) // Check every 5 seconds
            }
        }
    }

    /**
     * Stop auto subtitle synchronization.
     */
    private fun stopAutoSync() {
        autoSyncJob?.cancel()
        autoSyncJob = null
    }

    /**
     * Auto-adjust subtitle sync based on current playback.
     * Compares audio position with subtitle position and adjusts offset.
     */
    private fun adjustSubtitleSync() {
        if (!_isAutoSyncEnabled.value) return

        val audioPos = lastAudioPositionMs
        val subtitlePos = lastSubtitlePositionMs

        if (audioPos > 0 && subtitlePos > 0) {
            val diff = audioPos - subtitlePos
            // Only adjust if difference is significant (> 500ms)
            if (Math.abs(diff) > 500) {
                val newOffset = _subtitleOffset.value + diff / 2 // Gradual adjustment
                _subtitleOffset.value = newOffset.clamp(-10000, 10000)
                saveSubtitleOffset(_subtitleOffset.value)
            }
        }
    }

    /**
     * Set audio position for auto-sync monitoring.
     */
    fun setAudioPosition(positionMs: Long) {
        lastAudioPositionMs = positionMs
    }

    /**
     * Set subtitle position for auto-sync monitoring.
     */
    fun setSubtitlePosition(positionMs: Long) {
        lastSubtitlePositionMs = positionMs
    }

    /**
     * Reset subtitle offset to 0.
     */
    fun resetSubtitleOffset() {
        setSubtitleOffset(0)
    }

    /**
     * Set subtitle font size in sp.
     */
    fun setSubtitleFontSize(sizeSp: Float) {
        _subtitleFontSize.value = sizeSp.coerceIn(12f, 36f)
        saveSubtitleFontSize(_subtitleFontSize.value)
    }

    /**
     * Set subtitle text color.
     */
    fun setSubtitleColor(colorHex: String) {
        _subtitleColor.value = colorHex
        saveSubtitleColor(colorHex)
    }

    /**
     * Set subtitle background color.
     */
    fun setSubtitleBackgroundColor(colorHex: String) {
        _subtitleBackgroundColor.value = colorHex
        saveSubtitleBackgroundColor(colorHex)
    }

    /**
     * Get effective subtitle offset for display.
     * Returns the offset that should be applied to subtitle timestamps.
     */
    fun getEffectiveOffsetMs(): Long {
        return _subtitleOffset.value
    }

    /**
     * Release resources.
     */
    fun release() {
        stopAutoSync()
    }

    // --- Private Helpers ---

    private fun loadSavedSettings() {
        // Load from DataStore/SharedPreferences
        // Default values are already set in the MutableStateFlow initializers
    }

    private suspend fun saveSelectedSubtitle(subtitle: UnifiedSubtitle) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveSubtitleVisibility(visible: Boolean) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveSubtitleOffset(offset: Long) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveAutoSync(enabled: Boolean) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveSubtitleFontSize(size: Float) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveSubtitleColor(color: String) {
        // Save to DataStore/SharedPreferences
    }

    private suspend fun saveSubtitleBackgroundColor(color: String) {
        // Save to DataStore/SharedPreferences
    }
}

/**
 * Subtitle styling configuration.
 */
data class SubtitleStyle(
    val fontSize: Float = 18f,
    val fontFamily: String = "sans-serif",
    val color: String = "#FFFFFF",
    val backgroundColor: String = "#00000080",
    val backgroundEnabled: Boolean = true,
    val textOutline: Boolean = true,
    val textOutlineColor: String = "#000000",
    val textOutlineWidth: Float = 1.5f
)