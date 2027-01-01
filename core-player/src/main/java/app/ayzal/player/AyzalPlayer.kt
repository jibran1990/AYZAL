package app.ayzal.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import java.util.Locale

/** A selectable audio or subtitle track exposed to the player UI. */
data class TrackChoice(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val selected: Boolean,
    internal val group: Tracks.Group? = null,
)

/**
 * Media3 ExoPlayer wrapper shared by every ecosystem. Builds a per-stream HTTP data source so
 * provider-required request headers (Referer, Cookie, User-Agent, …) are sent for manifests,
 * segments and progressive files.
 */
@UnstableApi
class AyzalPlayer(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    fun play(
        stream: UnifiedStream,
        startPositionMs: Long = 0L,
        subtitles: List<UnifiedSubtitle> = emptyList(),
        playWhenReady: Boolean = true,
    ) {
        val mediaItem = buildMediaItem(stream, subtitles)
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
            .setAllowCrossProtocolRedirects(true)
            .apply {
                if (stream.requestHeaders.isNotEmpty()) {
                    setDefaultRequestProperties(stream.requestHeaders)
                }
            }
        val mediaSource = DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(mediaItem)
        player.setMediaSource(mediaSource, startPositionMs.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = playWhenReady
    }

    fun buildMediaItem(stream: UnifiedStream, subtitles: List<UnifiedSubtitle>): MediaItem {
        val builder = MediaItem.Builder()
            .setUri(Uri.parse(stream.url))
            .setMediaId(stream.id)
        val mime = when (stream.streamType) {
            StreamType.HLS -> MimeTypes.APPLICATION_M3U8
            StreamType.DASH -> MimeTypes.APPLICATION_MPD
            else -> if (stream.url.contains(".m3u8", ignoreCase = true)) MimeTypes.APPLICATION_M3U8
            else if (stream.url.contains(".mpd", ignoreCase = true)) MimeTypes.APPLICATION_MPD
            else null
        }
        if (mime != null) builder.setMimeType(mime)
        if (subtitles.isNotEmpty()) {
            val configs = subtitles.mapIndexedNotNull { idx, sub ->
                val subMime = sub.mimeType ?: mimeTypeForSubtitle(sub.url)
                if (subMime == null) return@mapIndexedNotNull null
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                    .setMimeType(subMime)
                    .setLanguage(sub.language.takeIf { it.length in 2..3 }?.lowercase(Locale.US))
                    .setLabel(sub.displayName ?: sub.language)
                    .setId(sub.id ?: "sub-$idx")
                    .build()
            }
            if (configs.isNotEmpty()) builder.setSubtitleConfigurations(configs)
        }
        return builder.build()
    }

    fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed.coerceIn(0.25f, 4f))
    }

    /** Currently available audio tracks (embedded + external). */
    fun audioTracks(): List<TrackChoice> = collectTracks(C.TRACK_TYPE_AUDIO)

    /** Currently available text tracks. */
    fun textTracks(): List<TrackChoice> = collectTracks(C.TRACK_TYPE_TEXT)

    private fun collectTracks(type: Int): List<TrackChoice> {
        val out = ArrayList<TrackChoice>()
        val groups = player.currentTracks.groups
        groups.forEachIndexed { groupIndex, group ->
            if (group.type != type) return@forEachIndexed
            for (trackIndex in 0 until group.length) {
                val format = group.getTrackFormat(trackIndex)
                val selected = group.isTrackSelected(trackIndex)
                val label = if (type == C.TRACK_TYPE_AUDIO) audioLabel(format) else subtitleLabel(format)
                out.add(
                    TrackChoice(
                        groupIndex = groupIndex,
                        trackIndex = trackIndex,
                        label = label,
                        language = format.language?.takeIf { it.isNotBlank() && it != "und" },
                        selected = selected,
                        group = group,
                    ),
                )
            }
        }
        return out
    }

    fun selectTrack(choice: TrackChoice) {
        val group = choice.group ?: return
        val params = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, choice.trackIndex))
            .build()
        player.trackSelectionParameters = params
    }

    /** Turns subtitles off. */
    fun disableText() {
        val params = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        player.trackSelectionParameters = params
    }

    /** Re-enables text tracks (without forcing a specific track). */
    fun enableText() {
        val params = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        player.trackSelectionParameters = params
    }

    /** Selects the first text track whose language matches (ISO 639-1 or 639-2 prefix). */
    fun preferSubtitleLanguage(language: String?) {
        val lang = language?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() && it != "off" && it != "none" }
        if (lang == null) {
            disableText()
            return
        }
        enableText()
        val match = textTracks().firstOrNull { choice ->
            val l = choice.language?.lowercase(Locale.US) ?: return@firstOrNull false
            l == lang || l.startsWith(lang.take(2)) || lang.startsWith(l.take(2))
        }
        if (match != null) selectTrack(match)
    }

    fun preferAudioLanguage(language: String?) {
        val lang = language?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() && it != "auto" }
        if (lang == null) return
        val match = audioTracks().firstOrNull { choice ->
            val l = choice.language?.lowercase(Locale.US) ?: return@firstOrNull false
            l == lang || l.startsWith(lang.take(2))
        }
        if (match != null) selectTrack(match)
    }

    fun release() {
        try {
            player.release()
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val USER_AGENT = "AYZAL/1.0 (Android)"

        fun mimeTypeForSubtitle(url: String): String? {
            val path = url.substringBefore("?").substringBefore("#").lowercase(Locale.US)
            return when {
                path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
                path.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                path.endsWith(".ass") || path.endsWith(".ssa") -> MimeTypes.TEXT_SSA
                path.endsWith(".ttml") -> MimeTypes.APPLICATION_TTML
                else -> null
            }
        }

        fun audioLabel(format: Format): String {
            val parts = ArrayList<String>()
            val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }?.let { localeName(it) }
            if (lang != null) parts += lang
            format.label?.takeIf { it.isNotBlank() }?.let { parts += it }
            format.channelCount.takeIf { it > 0 }?.let { parts += "$it ch" }
            format.sampleMimeType?.let { m ->
                when {
                    m.contains("ac-3") -> parts += "AC-3"
                    m.contains("eac3") -> parts += "E-AC-3"
                    m.contains("dts") -> parts += "DTS"
                    m.contains("truehd") -> parts += "TrueHD"
                    m.contains("opus") -> parts += "Opus"
                    m.contains("vorbis") -> parts += "Vorbis"
                }
            }
            return parts.distinct().joinToString(" · ").ifBlank { "Audio ${format.id}" }
        }

        fun subtitleLabel(format: Format): String {
            val parts = ArrayList<String>()
            format.label?.takeIf { it.isNotBlank() }?.let { parts += it }
            val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }?.let { localeName(it) }
            if (lang != null && parts.none { it.equals(lang, true) }) parts += lang
            format.sampleMimeType?.let { m ->
                when {
                    m.contains("ssa") || m.contains("ass") -> parts += "ASS"
                    m.contains("subrip") -> parts += "SRT"
                    m.contains("vtt") -> parts += "VTT"
                    m.contains("ttml") -> parts += "TTML"
                    m.contains("pgs") || m.contains("vobsub") -> parts += "Picture"
                }
            }
            return parts.distinct().joinToString(" · ").ifBlank { "Subtitle ${format.id}" }
        }

        fun localeName(code: String): String {
            val locale = Locale.forLanguageTag(code.replace('_', '-'))
            val name = locale.getDisplayLanguage(Locale.ENGLISH)
            return name.takeIf { it.isNotBlank() && !it.equals(code, true) }?.replaceFirstChar { it.uppercase() } ?: code.uppercase()
        }
    }
}
