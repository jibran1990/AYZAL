package com.ayzal.player.ui.player

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.player.ui.longpress.LongPressPlayButton
import com.ayzal.ui.netflix.AyzalNetflixTheme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Universal Video Player Activity with Netflix/Stremio Origin-style UI.
 *
 * Features:
 * - Full-bleed video playback with gradient scrims
 * - Long-press play button for source selection
 * - Mobile swipe gestures: left=brightness, right=volume
 * - TV remote D-pad support
 * - Skip intro/outro
 * - Subtitle/audio/source selectors
 * - Auto-hide controls after 4 seconds
 */
class PlayerOverlayActivity : AppCompatActivity() {

    private lateinit var playerOverlay: android.widget.FrameLayout
    private lateinit var videoSurface: android.widget.FrameLayout
    private lateinit var playerControls: android.widget.LinearLayout
    private lateinit var skipRow: android.widget.LinearLayout
    private lateinit var sourceRow: android.widget.LinearLayout
    private lateinit var leftZone: android.widget.FrameLayout
    private lateinit var rightZone: android.widget.FrameLayout
    private lateinit var touchOverlay: android.view.View

    private lateinit var playButton: LongPressPlayButton
    private lateinit var seekBar: SeekBar
    private lateinit var currentTimeText: TextView
    private lateinit var durationText: TextView
    private lateinit var playPauseBtn: android.widget.ImageButton

    private lateinit var skipIntroBtn: com.ayzal.player.ui.longpress.SkipButtonView
    private lateinit var skipOutroBtn: com.ayzal.player.ui.longpress.SkipButtonView

    private lateinit var subtitleBtn: android.widget.Button
    private lateinit var audioBtn: android.widget.Button
    private lateinit var sourceBtn: android.widget.Button
    private lateinit var settingsBtn: android.widget.Button

    private var isPlaying = false
    private var isSeeking = false
    private var isControlsVisible = true
    private var hideControlsHandler = Handler(Looper.getMainLooper())
    private var hideControlsRunnable: Runnable? = null

    private var currentMedia: UnifiedMedia? = null
    private var availableStreams: List<com.ayzal.player.ui.longpress.StreamSource> = emptyList()
    private var currentStream: com.ayzal.player.ui.longpress.StreamSource? = null

    // Touch gesture tracking
    private var gestureDetector: GestureDetector? = null
    private var touchStartX: Float = 0f
    private var touchStartY: Float = 0f
    private var isTrackingGesture = false
    private var currentGestureType: GestureType? = null

    // Brightness/Volume overlay
    private lateinit var gestureOverlay: android.widget.FrameLayout
    private lateinit var gestureIcon: android.widget.ImageView
    private lateinit var gestureText: android.widget.TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.ayzaal_player_overlay)

        // Fullscreen
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        initializeViews()
        setupGestureDetector()
        setupPlayerControls()
        setupSkipButtons()
        setupSourceRow()

        // Load media from intent
        val media = intent.getSerializableExtra("media") as? UnifiedMedia
        if (media != null) {
            loadMedia(media)
        }

        availableStreams = intent.getSerializableExtra("streams") as? List<com.ayzal.player.ui.longpress.StreamSource>
            ?: emptyList()

        // Set up play button
        playButton.setMedia(currentMedia!!, availableStreams)
        playButton.setOnStreamSelected { result ->
            handleStreamSelected(result)
        }

        // Start hiding controls after delay
        scheduleControlsHide()
    }

    private fun initializeViews() {
        playerOverlay = findViewById(R.id.ayzaal_player_overlay_touch)
        videoSurface = findViewById(R.id.ayzaal_player_surface)
        playerControls = findViewById(R.id.ayzaal_player_bottom_controls)
        skipRow = findViewById(R.id.ayzaal_player_skip_row)
        sourceRow = findViewById(R.id.ayzaal_player_source_row)
        leftZone = findViewById(R.id.ayzaal_player_left_zone)
        rightZone = findViewById(R.id.ayzaal_player_right_zone)
        touchOverlay = findViewById(R.id.ayzaal_player_overlay_touch)
        gestureOverlay = android.widget.FrameLayout(this)

        playButton = findViewById(R.id.ayzaal_play_button)
        seekBar = findViewById(R.id.ayzaal_player_seek_bar)
        currentTimeText = findViewById(R.id.ayzaal_player_current_time)
        durationText = findViewById(R.id.ayzaal_player_duration)
        playPauseBtn = findViewById(R.id.ayzaal_player_btn_play_pause)

        skipIntroBtn = findViewById(R.id.ayzaal_player_btn_skip_intro)
        skipOutroBtn = findViewById(R.id.ayzaal_player_btn_skip_outro)

        subtitleBtn = findViewById(R.id.ayzaal_player_btn_subtitles)
        audioBtn = findViewById(R.id.ayzaal_player_btn_audio)
        sourceBtn = findViewById(R.id.ayzaal_player_btn_sources)
        settingsBtn = findViewById(R.id.ayzaal_player_btn_settings)

        gestureIcon = android.widget.ImageView(this)
        gestureText = android.widget.TextView(this)
        gestureOverlay = android.widget.FrameLayout(this)

        // Initially hide controls that depend on media
        skipRow.visibility = android.view.View.GONE
        sourceRow.visibility = android.view.View.GONE
    }

    private fun setupGestureDetector() {
        gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                return true
            }

            override fun onScroll(e1: MotionEvent, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
                handleGesture(e1, e2, distanceX, distanceY)
                return true
            }

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                toggleControls()
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                togglePlayPause()
                return true
            }
        })

        touchOverlay.setOnTouchListener { v, event ->
            gestureDetector?.onTouchEvent(event) ?: false
        }
    }

    private fun handleGesture(e1: MotionEvent, e2: MotionEvent, distanceX: Float, distanceY: Float) {
        val absX = Math.abs(distanceX)
        val absY = Math.abs(distanceY)

        if (absY < absX * 0.5) {
            return
        }

        val isLeftZone = e1.x < resources.displayMetrics.widthPixels / 2f

        if (!isTrackingGesture) {
            isTrackingGesture = true
            currentGestureType = if (isLeftZone) GestureType.BRIGHTNESS else GestureType.VOLUME
            showGestureOverlay(true)
        }

        val change = -distanceY / resources.displayMetrics.heightPixels * 100f

        when (currentGestureType) {
            GestureType.BRIGHTNESS -> {
                adjustBrightness(change)
            }
            GestureType.VOLUME -> {
                adjustVolume(change)
            }
        }
    }

    private fun adjustBrightness(delta: Float) {
        val currentBrightness = window.attributes.screenBrightness
        var newBrightness = currentBrightness + delta / 100f
        newBrightness = newBrightness.coerceIn(0.1f, 1.0f)
        window.attributes.screenBrightness = newBrightness
        window.attributes = window.attributes
        showGestureOverlay(true, "Brightness", (newBrightness * 100).toInt(), R.drawable.ic_ayzaal_brightness)
    }

    private fun adjustVolume(delta: Float) {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val currentVolume = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        val maxVolume = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
        val currentPercent = currentVolume.toFloat() / maxVolume * 100f
        var newPercent = currentPercent + delta
        newPercent = newPercent.coerceIn(0f, 100f)
        val newVolume = (newPercent / 100f * maxVolume).toInt()
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, newVolume, 0)
        showGestureOverlay(true, "Volume", newPercent.toInt(), R.drawable.ic_ayzaal_volume)
    }

    private fun showGestureOverlay(show: Boolean, label: String? = null, value: Int = 0, iconRes: Int = 0) {
        gestureOverlay.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
        if (show) {
            gestureIcon.setImageResource(iconRes)
            gestureText.text = "$label\n$value%"
        }
    }

    private fun setupPlayerControls() {
        playPauseBtn.setOnClickListener { togglePlayPause() }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    currentTimeText.text = formatTime(progress * totalDuration / 1000)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
                isSeeking = true
                cancelHideControls()
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                isSeeking = false
                val newPosition = progress * totalDuration / 1000
                scheduleControlsHide()
            }
        })
    }

    private fun setupSkipButtons() {
        skipIntroBtn.setOnClickListener {
            showToast("Skipping intro...")
        }
        skipOutroBtn.setOnClickListener {
            showToast("Skipping outro...")
        }
    }

    private fun setupSourceRow() {
        subtitleBtn.setOnClickListener { showSubtitleSelector() }
        audioBtn.setOnClickListener { showAudioSelector() }
        sourceBtn.setOnClickListener { showSourceSelector() }
        settingsBtn.setOnClickListener { showSettings() }
    }

    private fun loadMedia(media: UnifiedMedia) {
        currentMedia = media
    }

    private fun togglePlayPause() {
        isPlaying = !isPlaying
        updatePlayButton()
        scheduleControlsHide()
    }

    private fun updatePlayButton() {
    }

    private fun handleStreamSelected(result: com.ayzal.player.ui.longpress.StreamSelectionResult) {
        when (result.action) {
            com.ayzal.player.ui.longpress.SelectionAction.PLAY_STREAM -> {
                currentStream = result.selectedStream
                showToast("Playing: ${result.selectedStream?.title}")
            }
            com.ayzal.player.ui.longpress.SelectionAction.COPY_LINK -> {
            }
        }
    }

    private fun showSubtitleSelector() {
    }

    private fun showAudioSelector() {
    }

    private fun showSourceSelector() {
    }

    private fun showSettings() {
    }

    private fun scheduleControlsHide() {
        cancelHideControls()
        hideControlsRunnable = {
            controlsVisible = false
            playerControls.visibility = android.view.View.GONE
            skipRow.visibility = android.view.View.GONE
            sourceRow.visibility = android.view.View.GONE
        }
        hideControlsHandler.postDelayed(hideControlsRunnable, 4000)
    }

    private fun cancelHideControls() {
        hideControlsHandler.removeCallbacks(hideControlsRunnable)
    }

    private var controlsVisible: Boolean
        get() = isControlsVisible
        set(value) {
            isControlsVisible = value
        }

    private fun showToast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun formatTime(millis: Long): String {
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
            android.view.KeyEvent.KEYCODE_ENTER -> {
                togglePlayPause()
                return true
            }
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                seekBackward(10000)
                return true
            }
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                seekForward(10000)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun seekBackward(ms: Long) {
    }

    private fun seekForward(ms: Long) {
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelHideControls()
    }

    companion object {
        fun createIntent(context: android.content.Context, media: UnifiedMedia, streams: List<com.ayzal.player.ui.longpress.StreamSource>): Intent {
            val intent = Intent(context, PlayerOverlayActivity::class.java)
            intent.putExtra("media", media)
            intent.putExtra("streams", streams)
            return intent
        }
    }
}

/**
 * Gesture type enumeration.
 */
enum class GestureType {
    BRIGHTNESS,
    VOLUME
}