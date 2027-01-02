package com.ayzal.display

import android.content.Context
import android.util.DisplayMetrics
import android.view.WindowManager
import com.ayzal.core.model.UnifiedMedia

/**
 * Screen stretch/display manager for fitting content on TV and mobile screens.
 * 
 * Features:
 * - Automatic screen stretch mode selection
 * - Fit to screen (letterbox/pillarbox)
 * - Fill screen (crop/zoom)
 * - Stretch (distort to fill)
 * - Original aspect ratio
 * - TV/mobile detection
 * - Safe area handling for TV remotes
 */
class DisplayManager(
    private val context: Context
) {

    private val _screenStretchMode = MutableStateFlow(ScreenStretchMode.FIT_TO_SCREEN)
    private val _screenAspectRatio = MutableStateFlow(16f / 9f)
    private val _isTvMode = MutableStateFlow(false)
    private val _screenWidth = MutableStateFlow(0)
    private val _screenHeight = MutableStateFlow(0)
    private val _safeAreaInsets = MutableStateFlow(SafeAreaInsets(0, 0, 0, 0))
    private val _videoScalingMode = MutableStateFlow(VideoScalingMode.ZOOM_TO_FILL)

    val screenStretchMode: StateFlow<ScreenStretchMode> = _screenStretchMode.asStateFlow()
    val screenAspectRatio: StateFlow<Float> = _screenAspectRatio.asStateFlow()
    val isTvMode: StateFlow<Boolean> = _isTvMode.asStateFlow()
    val screenWidth: StateFlow<Int> = _screenWidth.asStateFlow()
    val screenHeight: StateFlow<Int> = _screenHeight.asStateFlow()
    val safeAreaInsets: StateFlow<SafeAreaInsets> = _safeAreaInsets.asStateFlow()
    val videoScalingMode: StateFlow<VideoScalingMode> = _videoScalingMode.asStateFlow()

    init {
        initScreenMetrics()
        detectTvMode()
        setDefaultStretchMode()
    }

    /**
     * Initialize screen metrics.
     */
    private fun initScreenMetrics() {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(metrics)

        _screenWidth.value = metrics.widthPixels
        _screenHeight.value = metrics.heightPixels
        _screenAspectRatio.value = metrics.widthPixels.toFloat() / metrics.heightPixels.toFloat()
    }

    /**
     * Detect if running on TV mode (Android TV/Google TV).
     */
    private fun detectTvMode() {
        val pm = context.packageManager
        val isTv = pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
        _isTvMode.value = isTv
    }

    /**
     * Set default stretch mode based on device type.
     * TV uses ZOOM_TO_FILL, mobile uses FIT_TO_SCREEN.
     */
    private fun setDefaultStretchMode() {
        if (_isTvMode.value) {
            _screenStretchMode.value = ScreenStretchMode.FILL_SCREEN
            _videoScalingMode.value = VideoScalingMode.ZOOM_TO_FILL
        } else {
            _screenStretchMode.value = ScreenStretchMode.FIT_TO_SCREEN
            _videoScalingMode.value = VideoScalingMode.ZOOM_TO_FILL
        }
    }

    /**
     * Set screen stretch mode.
     */
    fun setScreenStretchMode(mode: ScreenStretchMode) {
        _screenStretchMode.value = mode
        _videoScalingMode.value = mode.toVideoScalingMode()
        saveStretchMode(mode)
    }

    /**
     * Get the recommended stretch mode for current device.
     */
    fun getRecommendedStretchMode(): ScreenStretchMode {
        return if (_isTvMode.value) {
            ScreenStretchMode.FILL_SCREEN
        } else {
            ScreenStretchMode.FIT_TO_SCREEN
        }
    }

    /**
     * Calculate video display rectangle based on stretch mode.
     */
    fun calculateVideoRect(
        videoWidth: Int,
        videoHeight: Int,
        containerWidth: Int,
        containerHeight: Int
    ): VideoRect {
        val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
        val containerAspect = containerWidth.toFloat() / containerHeight.toFloat()

        return when (_screenStretchMode.value) {
            ScreenStretchMode.FIT_TO_SCREEN -> {
                // Letterbox/pillarbox - maintain aspect ratio, fit within container
                val scale = minOf(containerWidth.toFloat() / videoWidth, containerHeight.toFloat() / videoHeight)
                val scaledWidth = (videoWidth * scale).toInt()
                val scaledHeight = (videoHeight * scale).toInt()
                val left = (containerWidth - scaledWidth) / 2
                val top = (containerHeight - scaledHeight) / 2
                VideoRect(left, top, scaledWidth, scaledHeight, videoAspect)
            }
            ScreenStretchMode.FILL_SCREEN -> {
                // Zoom/crop - maintain aspect ratio, fill container (may crop)
                val scale = maxOf(containerWidth.toFloat() / videoWidth, containerHeight.toFloat() / videoHeight)
                val scaledWidth = (videoWidth * scale).toInt()
                val scaledHeight = (videoHeight * scale).toInt()
                val left = (containerWidth - scaledWidth) / 2
                val top = (containerHeight - scaledHeight) / 2
                VideoRect(left, top, scaledWidth, scaledHeight, videoAspect)
            }
            ScreenStretchMode.STRETCH -> {
                // Stretch to fill container (may distort)
                VideoRect(0, 0, containerWidth, containerHeight, containerAspect)
            }
            ScreenStretchMode.ORIGINAL -> {
                // Original size, no scaling
                VideoRect(0, 0, videoWidth, videoHeight, videoAspect)
            }
        }
    }

    /**
     * Get safe area insets for TV remote navigation.
     * Ensures UI elements are not hidden behind TV bezels or system UI.
     */
    fun getSafeAreaInsets(): SafeAreaInsets {
        return _safeAreaInsets.value
    }

    /**
     * Set safe area insets.
     */
    fun setSafeAreaInsets(insets: SafeAreaInsets) {
        _safeAreaInsets.value = insets
    }

    /**
     * Check if TV mode is active.
     */
    fun isTvMode(): Boolean {
        return _isTvMode.value
    }

    /**
     * Get screen dimensions.
     */
    fun getScreenSize(): DisplaySize {
        return DisplaySize(_screenWidth.value, _screenHeight.value)
    }

    /**
     * Get optimal video size for current screen.
     */
    fun getOptimalVideoSize(videoWidth: Int, videoHeight: Int): DisplaySize {
        val rect = calculateVideoRect(videoWidth, videoHeight, _screenWidth.value, _screenHeight.value)
        return DisplaySize(rect.width, rect.height)
    }

    /**
     * Save stretch mode preference.
     */
    private suspend fun saveStretchMode(mode: ScreenStretchMode) {
        // Save to DataStore/SharedPreferences
    }

    companion object {
        /**
         * Create DisplayManager instance.
         */
        fun create(context: Context): DisplayManager {
            return DisplayManager(context)
        }
    }
}

/**
 * Screen stretch mode options.
 */
enum class ScreenStretchMode {
    FIT_TO_SCREEN,      // Letterbox/pillarbox - maintain aspect ratio
    FILL_SCREEN,        // Zoom/crop - fill container, may crop
    STRETCH,            // Distort to fill container
    ORIGINAL            // Original size, no scaling
}

/**
 * Video scaling mode for Media3 ExoPlayer.
 */
enum class VideoScalingMode {
    ZOOM_TO_FILL,
    ZOOM_TO_FILL_WITH_CROPPING,
    CENTER_CROP,
    CENTER_INSIDE
}

/**
 * Video display rectangle calculation result.
 */
data class VideoRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
    val aspectRatio: Float
)

/**
 * Safe area insets for TV/mobile.
 */
data class SafeAreaInsets(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

/**
 * Display size.
 */
data class DisplaySize(
    val width: Int,
    val height: Int
)

/**
 * Helper to convert ScreenStretchMode to VideoScalingMode.
 */
private fun ScreenStretchMode.toVideoScalingMode(): VideoScalingMode {
    return when (this) {
        ScreenStretchMode.FIT_TO_SCREEN -> VideoScalingMode.ZOOM_TO_FILL_WITH_CROPPING
        ScreenStretchMode.FILL_SCREEN -> VideoScalingMode.ZOOM_TO_FILL
        ScreenStretchMode.STRETCH -> VideoScalingMode.ZOOM_TO_FILL
        ScreenStretchMode.ORIGINAL -> VideoScalingMode.CENTER_INSIDE
    }
}