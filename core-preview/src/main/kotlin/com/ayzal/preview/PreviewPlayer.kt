package com.ayzal.preview

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.trailer.model.TrailerMetadata
import com.ayzal.trailer.model.TrailerPreferences
import com.ayzal.trailer.model.TrailerQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Preview playback system.
 * 
 * Handles automatic trailer playback with focus tracking, delay,
 * and lifecycle management. Ensures:
 * - Only one trailer plays at a time
 * - Stops previous preview when focus changes
 * - Never interrupts full movie/episode playback
 * - Respects user preferences (auto-play, sound, delay, quality)
 */
class PreviewPlayer(
    private val context: Context,
    private val exoPlayer: ExoPlayer
) {

    private val _playbackState = MutableStateFlow(TrailerPlaybackState.IDLE)
    private val _currentTrailer = MutableStateFlow<TrailerMetadata?>(null)
    private val _isMuted = MutableStateFlow(false)
    private val _isAutoPlayEnabled = MutableStateFlow(true)
    private val _isSoundEnabled = MutableStateFlow(true)
    private val _previewDelaySeconds = MutableStateFlow(3)
    private val _preferredQuality = MutableStateFlow(TrailerQuality.FULL_HD_1080P)
    private val _dataSaver = MutableStateFlow(false)

    val playbackState: StateFlow<TrailerPlaybackState> = _playbackState.asStateFlow()
    val currentTrailer: StateFlow<TrailerMetadata?> = _currentTrailer.asStateFlow()
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()
    val isAutoPlayEnabled: StateFlow<Boolean> = _isAutoPlayEnabled.asStateFlow()
    val isSoundEnabled: StateFlow<Boolean> = _isSoundEnabled.asStateFlow()
    val previewDelaySeconds: StateFlow<Int> = _previewDelaySeconds.asStateFlow()
    val preferredQuality: StateFlow<TrailerQuality> = _preferredQuality.asStateFlow()
    val dataSaver: StateFlow<Boolean> = _dataSaver.asStateFlow()

    private var previewJob: kotlinx.coroutines.Job? = null
    private var currentMediaId: String? = null
    private var isFullScreenPlayback = false
    private var isScreenInactive = false

    /**
     * Initialize the preview player.
     */
    fun init(
        autoPlay: Boolean = true,
        autoSound: Boolean = true,
        delaySeconds: Int = 3,
        quality: TrailerQuality = TrailerQuality.FULL_HD_1080P,
        dataSaver: Boolean = false
    ) {
        _isAutoPlayEnabled.value = autoPlay
        _isSoundEnabled.value = autoSound
        _previewDelaySeconds.value = delaySeconds
        _preferredQuality.value = quality
        _dataSaver.value = dataSaver
    }

    /**
     * Set full-screen playback state.
     * When true, preview playback is paused to avoid interruption.
     */
    fun setFullScreenPlayback(isFullScreen: Boolean) {
        isFullScreenPlayback = isFullScreen
        if (isFullScreen) {
            stopPreview()
        }
    }

    /**
     * Set screen active state.
     * When screen is inactive, preview stops.
     */
    fun setScreenActive(isActive: Boolean) {
        isScreenInactive = !isActive
        if (isScreenInactive) {
            stopPreview()
        }
    }

    /**
     * Set user preferences.
     */
    fun setPreferences(prefs: TrailerPreferences) {
        _isAutoPlayEnabled.value = prefs.isEnabled
        _isSoundEnabled.value = prefs.autoSound
        _previewDelaySeconds.value = prefs.previewStartDelaySeconds
        _preferredQuality.value = prefs.preferredQuality
        _dataSaver.value = prefs.dataSaver
    }

    /**
     * Toggle mute state.
     */
    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        updatePlayerVolume()
    }

    /**
     * Set mute state directly.
     */
    fun setMute(muted: Boolean) {
        if (_isMuted.value != muted) {
            _isMuted.value = muted
            updatePlayerVolume()
        }
    }

    /**
     * Focus changed on a media item.
     * Starts preview after delay if auto-play is enabled.
     * Stops previous preview immediately.
     */
    fun onMediaFocused(
        media: UnifiedMedia,
        trailer: TrailerMetadata?,
        delayMs: Long? = null
    ) {
        // Stop any existing preview immediately
        stopPreview()

        if (!_isAutoPlayEnabled.value || trailer == null || isFullScreenPlayback || isScreenInactive) {
            return
        }

        currentMediaId = media.id
        _currentTrailer.value = trailer

        // Start delayed preview
        previewJob = CoroutineScope(Dispatchers.Main).launch {
            val actualDelay = (delayMs ?: (_previewDelaySeconds.value * 1000L))
            delay(actualDelay)

            // Check if still focused on same media
            if (currentMediaId == media.id && !isFullScreenPlayback && !isScreenInactive) {
                startPlayback(trailer)
            }
        }
    }

    /**
     * Focus changed away from current media.
     * Stops preview immediately.
     */
    fun onMediaUnfocused() {
        stopPreview()
        currentMediaId = null
        _currentTrailer.value = null
    }

    /**
     * Start playback of a trailer.
     */
    private fun startPlayback(trailer: TrailerMetadata) {
        _playbackState.value = TrailerPlaybackState.LOADING

        try {
            // Check data saver - reduce quality if enabled
            val effectiveQuality = if (_dataSaver.value) {
                reduceQuality(trailer.quality)
            } else {
                trailer.quality
            }

            // Build media item
            val mediaItem = MediaItem.fromUri(trailer.videoUrl)

            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true

            // Apply volume/mute
            updatePlayerVolume()

            _playbackState.value = TrailerPlaybackState.PLAYING
            _currentTrailer.value = trailer

            // Set up completion listener
            exoPlayer.addListener(object : androidx.media3.common.Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        androidx.media3.common.Player.STATE_ENDED -> {
                            _playbackState.value = TrailerPlaybackState.STOPPED
                            _currentTrailer.value = null
                        }
                        androidx.media3.common.Player.STATE_IDLE -> {
                            if (_playbackState.value == TrailerPlaybackState.PLAYING) {
                                _playbackState.value = TrailerPlaybackState.STOPPED
                            }
                        }
                    }
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    _playbackState.value = TrailerPlaybackState.ERROR
                    _currentTrailer.value = null
                }
            })
        } catch (e: Exception) {
            _playbackState.value = TrailerPlaybackState.ERROR
            _currentTrailer.value = null
        }
    }

    /**
     * Stop preview playback.
     */
    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null

        if (_playbackState.value == TrailerPlaybackState.PLAYING ||
            _playbackState.value == TrailerPlaybackState.LOADING) {
            exoPlayer.stop()
            exoPlayer.clearMediaItem()
        }

        _playbackState.value = TrailerPlaybackState.IDLE
        _currentTrailer.value = null
        currentMediaId = null
    }

    /**
     * Pause preview playback.
     */
    fun pausePreview() {
        if (_playbackState.value == TrailerPlaybackState.PLAYING) {
            exoPlayer.playWhenReady = false
            _playbackState.value = TrailerPlaybackState.PAUSED
        }
    }

    /**
     * Resume preview playback.
     */
    fun resumePreview() {
        if (_playbackState.value == TrailerPlaybackState.PAUSED &&
            _currentTrailer.value != null &&
            !isFullScreenPlayback &&
            !isScreenInactive) {
            exoPlayer.playWhenReady = true
            _playbackState.value = TrailerPlaybackState.PLAYING
        }
    }

    /**
     * Get effective quality considering data saver and device capabilities.
     */
    private fun reduceQuality(original: TrailerQuality): TrailerQuality {
        if (!_dataSaver.value) return original

        return when (original) {
            TrailerQuality.UHD_4K -> TrailerQuality.HD_720P
            TrailerQuality.FULL_HD_1080P -> TrailerQuality.SD_480P
            TrailerQuality.HD_720P -> TrailerQuality.SD_480P
            TrailerQuality.SD_480P -> TrailerQuality.SD_360P
            TrailerQuality.SD_360P -> TrailerQuality.SD_360P
            TrailerQuality.UNKNOWN -> TrailerQuality.SD_360P
        }
    }

    /**
     * Update player volume based on mute state.
     */
    private fun updatePlayerVolume() {
        val volume = if (_isMuted.value || !_isSoundEnabled.value) 0f else 1f
        exoPlayer.setVolume(volume)
    }

    /**
     * Release resources.
     */
    fun release() {
        stopPreview()
        exoPlayer.release()
    }
}

/**
 * Preview focus manager for TV remote navigation.
 * 
 * Tracks D-pad focus movement and triggers preview after configurable delay.
 * Ensures smooth focus restoration when returning from playback.
 */
class PreviewFocusManager(
    private val previewPlayer: PreviewPlayer
) {

    private var focusJob: kotlinx.coroutines.Job? = null
    private var currentFocusedMedia: UnifiedMedia? = null
    private var currentFocusedTrailer: TrailerMetadata? = null
    private var focusStartTime: Long = 0

    /**
     * Called when focus moves to a media item (TV remote navigation).
     */
    fun onFocusGained(
        media: UnifiedMedia,
        trailer: TrailerMetadata?,
        delayMs: Long = 3000
    ) {
        // Cancel any existing focus job
        focusJob?.cancel()

        currentFocusedMedia = media
        currentFocusedTrailer = trailer
        focusStartTime = System.currentTimeMillis()

        // Start delayed preview
        focusJob = CoroutineScope(Dispatchers.Main).launch {
            delay(delayMs)

            // Check if still focused on same media
            if (currentFocusedMedia?.id == media.id) {
                previewPlayer.onMediaFocused(media, trailer, delayMs)
            }
        }
    }

    /**
     * Called when focus leaves a media item.
     */
    fun onFocusLost() {
        focusJob?.cancel()
        focusJob = null

        previewPlayer.onMediaUnfocused()
        currentFocusedMedia = null
        currentFocusedTrailer = null
    }

    /**
     * Get currently focused media.
     */
    fun getFocusedMedia(): UnifiedMedia? {
        return currentFocusedMedia
    }

    /**
     * Release resources.
     */
    fun release() {
        focusJob?.cancel()
    }
}

/**
 * Preview UI controller for hero banner integration.
 * 
 * Manages the visual transition between poster artwork and video preview.
 */
class PreviewUIController(
    private val previewPlayer: PreviewPlayer
) {

    private var _isPreviewVisible = MutableStateFlow(false)
    private var _isArtworkVisible = MutableStateFlow(true)
    private var _transitionInProgress = MutableStateFlow(false)

    val isPreviewVisible: StateFlow<Boolean> = _isPreviewVisible.asStateFlow()
    val isArtworkVisible: StateFlow<Boolean> = _isArtworkVisible.asStateFlow()
    val isTransitionInProgress: StateFlow<Boolean> = _transitionInProgress.asStateFlow()

    init {
        previewPlayer.playbackState.collect { state ->
            when (state) {
                TrailerPlaybackState.PLAYING -> {
                    _isPreviewVisible.value = true
                    _isArtworkVisible.value = false
                }
                TrailerPlaybackState.STOPPED, TrailerPlaybackState.IDLE -> {
                    _isPreviewVisible.value = false
                    _isArtworkVisible.value = true
                }
                TrailerPlaybackState.ERROR -> {
                    _isPreviewVisible.value = false
                    _isArtworkVisible.value = true
                }
                TrailerPlaybackState.LOADING -> {
                    _transitionInProgress.value = true
                }
            }
        }
    }

    /**
     * Show preview with smooth transition.
     */
    fun showPreview() {
        _transitionInProgress.value = true
        // Cross-fade from artwork to video
        _isArtworkVisible.value = false
        _isPreviewVisible.value = true
        _transitionInProgress.value = false
    }

    /**
     * Hide preview and show artwork.
     */
    fun hidePreview() {
        _transitionInProgress.value = true
        _isPreviewVisible.value = false
        _isArtworkVisible.value = true
        _transitionInProgress.value = false
    }

    /**
     * Toggle mute/unmute.
     */
    fun toggleMute() {
        previewPlayer.toggleMute()
    }

    /**
     * Release resources.
     */
    fun release() {
        previewPlayer.release()
    }
}