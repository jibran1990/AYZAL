package com.ayzal.player.ui.longpress

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * Clipboard utility for copying stream URLs to system clipboard.
 * Handles safe copying with fallback handling for local proxy URLs.
 */
object ClipboardUtils {

    /**
     * Copies a stream URL to the system clipboard.
     * If the URL is a local proxy (127.0.0.1 or localhost), attempts to copy the actual upstream URL if available.
     *
     * @param context Android context
     * @param streamUrl The stream URL to copy
     * @param fallbackUrl Optional alternative URL if the primary one is a local proxy
     * @return true if successfully copied
     */
    fun copyStreamUrl(
        context: Context,
        streamUrl: String?,
        fallbackUrl: String? = null
    ): Boolean {
        val urlToCopy = determineSafeUrl(streamUrl, fallbackUrl)

        if (urlToUrl == null || urlToUrl.isEmpty()) {
            return false
        }

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("ayzal_stream_url", urlToUrl)
        clipboard.primaryClip = clip
        return true
    }

    /**
     * Determines the safe URL to copy. If the stream URL is a local proxy (127.0.0.1 or localhost),
     * falls back to the provided alternative URL if available.
     */
    private fun determineSafeUrl(streamUrl: String?, fallbackUrl: String?): String? {
        if (streamUrl != null && streamUrl.isNotEmpty() && !isLocalProxy(streamUrl)) {
            return streamUrl
        }
        return fallbackUrl
    }

    /**
     * Checks if a URL is a local proxy address that shouldn't be copied directly.
     */
    private fun isLocalProxy(url: String): Boolean {
        return url.contains("127.0.0.1") ||
            url.contains("localhost") ||
            url.contains("0.0.0.0") ||
            url.contains("::1")
    }

    /**
     * Shows a toast message to the user.
     */
    fun showToast(context: Context, message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}

/**
 * Result of a stream source selection.
 */
data class StreamSelection(
    val streamUrl: String,
    val quality: String?,
    val language: String?,
    val providerName: String?,
    val fileSize: Long?
)