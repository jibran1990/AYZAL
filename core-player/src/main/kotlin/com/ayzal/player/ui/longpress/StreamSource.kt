package com.ayzal.player.ui.longpress

import com.ayzal.core.model.UnifiedMedia

/**
 * Represents an available stream source for a media item.
 */
data class StreamSource(
    val id: String,
    val title: String,
    val providerName: String,
    val providerType: String, // "NUVIO", "STREMIO", "CLOUDSTREAM"
    val url: String,
    val quality: String?, // "1080p", "720p", "480p", etc.
    val language: String?, // Audio language
    val subtitleLanguage: String?,
    val fileSize: Long?, // in bytes
    val mimeType: String?,
    val isExternal: Boolean = false
)

/**
 * Result of long-press stream selection.
 */
data class StreamSelectionResult(
    val selectedStream: StreamSource?,
    val action: SelectionAction
)

enum class SelectionAction {
    PLAY_STREAM,
    COPY_LINK,
    CANCEL
}