package com.ayzal.player.ui.longpress

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.View.OnClickListener
import android.view.View.OnLongClickListener
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.ayzal.core.model.UnifiedMedia

/**
 * Result of long-press stream selection.
 */
data class StreamSelectionResult(
    val stream: StreamSource?,
    val action: SelectionAction
)

enum class SelectionAction {
    PLAY_STREAM,
    COPY_LINK,
    CANCEL
}

/**
 * Stream source data model.
 */
data class StreamSource(
    val id: String,
    val title: String,
    val providerName: String,
    val providerType: String,
    val url: String,
    val quality: String?,
    val language: String?,
    val subtitleLanguage: String?,
    val fileSize: Long?,
    val mimeType: String?,
    val isExternal: Boolean = false
)

/**
 * Clean-room Clipboard utility for streaming URLs.
 */
object ClipboardUtils {

    fun copyStreamUrl(
        context: Context,
        streamUrl: String?,
        fallbackUrl: String? = null
    ): Boolean {
        val urlToCopy = determineSafeUrl(streamUrl, fallbackUrl) ?: return false

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("ayzal_stream_url", urlToCopy)
        clipboard.primaryClip = clip
        return true
    }

    private fun determineSafeUrl(streamUrl: String?, fallbackUrl: String?): String? {
        if (streamUrl != null && streamUrl.isNotEmpty() && !isLocalProxy(streamUrl)) {
            return streamUrl
        }
        return fallbackUrl
    }

    private fun isLocalProxy(url: String): Boolean {
        return url.contains("127.0.0.1") ||
            url.contains("localhost") ||
            url.contains("0.0.0.0") ||
            url.contains("::1")
    }

    fun showToast(context: Context, message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}

/**
 * Long-Press Play Button for AYZAL.
 * Short Press: Plays the default stream immediately.
 * Long Press (~500ms): Opens stream selection modal with source picker + copy link.
 */
class LongPressPlayButton @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null,
    defStyleAttr: Int = 0
) : androidx.appcompat.widget.AppCompatButton(context, attrs, defStyleAttr) {

    private var currentMedia: UnifiedMedia? = null
    private var availableStreams: List<StreamSource> = emptyList()
    private var onStreamSelected: ((StreamSelectionResult) -> Unit)? = null
    private var longPressJob: java.util.Timer? = null
    private val LONG_PRESS_DELAY_MS = 500L
    private var isLongPressActive = false

    init {
        setupTouchListener()
    }

    fun setMedia(media: UnifiedMedia, streams: List<StreamSource> = emptyList()) {
        currentMedia = media
        availableStreams = streams
        text = if (streams.isNotEmpty()) "Play (${streams.size})" else "Play"
    }

    fun setOnStreamSelected(callback: (StreamSelectionResult) -> Unit) {
        onStreamSelected = callback
    }

    private fun setupTouchListener() {
        setOnLongClickListener {
            startLongPress()
            true
        }
        setOnTouchListener { _, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    stopLongPress()
                    if (!isLongPressActive) {
                        performClick()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private var isLongPressActive = false

    private fun startLongPress() {
        isLongPressActive = true
        longPressJob = java.util.Timer()
        longPressJob?.schedule(java.util.TimerTask {
            post {
                if (isLongPressActive) {
                    openStreamSelectionMenu()
                }
            }
        }, LONG_PRESS_DELAY_MS)
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }

    private fun stopLongPress() {
        isLongPressActive = false
        longPressJob?.cancel()
        longPressJob = null
    }

    private fun openStreamSelectionMenu() {
        if (availableStreams.isEmpty()) {
            performClick()
            return
        }

        val dialog = StreamSelectionDialog(context, availableStreams, currentMedia) { result ->
            onStreamSelected?.invoke(result)
            if (result.action == SelectionAction.PLAY_STREAM) {
                // Playback triggered by caller
            }
        }
        dialog.show()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopLongPress()
    }

    private fun stopLongPress() {
        isLongPressActive = false
        longPressJob?.cancel()
        longPressJob = null
    }
}