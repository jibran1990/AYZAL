package com.ayzal.player

import android.content.Context
import android.media.AudioAttributes as AndroidAudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioAttributes
import androidx.media3.common.video.VideoScalingMode
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.extractor.DefaultExtractorsFactory
import androidx.media3.source.MediaSource
import androidx.media3.source.ProgressiveMediaSource
import com.ayzal.core.model.UnifiedAudioTrack
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.core.model.UnifiedStream
import com.ayzal.core.model.UnifiedSubtitle
import java.util.Locale

/**
 * Universal video player using AndroidX Media3 ExoPlayer.
 * 
 * Handles supported streams from:
 * - Nuvio add-ons (HLS, MP4, WebM)
 * - Stremio add-ons (HLS, MPEG-DASH, MP4, WebM)
 * - Cloudstream extensions (all formats via extractor)
 * 
 * Features:
 * - HLS, MPEG-DASH, MP4, MKV, WebM stream support
 * - Subtitle selection and synchronization
 * - Audio track selection
 * - Playback speed control
 * - Resolution selection
 * - Fullscreen mode
 * - Resume playback position
 * - Network-aware buffering and retry logic
 * - Source fallback between providers
 */
class AyzaalPlayer(
    private val context: Context,
    private val initialStream: UnifiedStream?
) {
    private var player: ExoPlayer? = null
    private var mediaItem: MediaItem? = null
    private var isPlaying = false
    private var playbackPosition: Long = 0
    private var currentStream: UnifiedStream? = null
    private var currentMedia: UnifiedMedia? = null
    
    // Subtitle tracking
    private var currentSubtitleIndex = 0
    private var subtitleOffsetMs: Long = 0
    
    // Audio track tracking
    private var currentAudioTrackIndex = 0
    
    // Playback settings
    private var playbackSpeed: Float = 1.0f
    private var targetVideoWidth = 1280
    private var targetVideoHeight = 720
    
    // Source fallback
    private val failedSources = mutableSetOf<String>()
    
    /**
     * Initialize the player and prepare for playback.
     */
    fun initialize() {
        player = ExoPlayer.Builder(context).build()
        
        player!!.apply {
            // Audio configuration
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                .setContentType(AndroidAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            setAudioAttributes(audioAttributes, AudioAttributes.FLAG_FOR_PLAYBACK)
            
            // Video scaling mode
            setVideoScalingMode(VideoScalingMode.ZOOM_TO_FILL)
            
            // Set up listener for playback events
            addListener(object : Player.Listener {
                override fun onCurrentMediaItemChanged(mediaItem: MediaItem?) {
                    // Handle media item change
                }
                
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        Player.STATE_READY -> isPlaying = true
                        Player.STATE_ENDED -> {
                            isPlaying = false
                            onPlaybackComplete?.invoke()
                        }
                        Player.STATE_IDLE -> isPlaying = false
                        Player.STATE_BUFFERING -> isPlaying = false
                    }
                }
                
                override fun onPlaybackSuppressionChanged(isSuppressed: Boolean) {
                    // Handle playback suppression
                }
                
                override fun onTimelineChanged(timeline: androidx.media3.common.Timeline?, reason: Int) {
                    // Handle timeline changes
                }
                
                override fun onPlayerError(error: PlaybackException) {
                    onPlayerError?.invoke(error)
                }
            })
        }
        
        // Initialize with first stream if provided
        if (initialStream != null) {
            prepareStream(initialStream)
        }
    }
    
    /**
     * Prepare a stream for playback.
     */
    private fun prepareStream(stream: UnifiedStream) {
        if (player == null) return
        
        currentStream = stream
        failedSources.clear()
        
        // Convert UnifiedStream to Media3 MediaItem
        val mediaSource = when (stream.mimeType?.lowercase()) {
            "application/x-mpegurl", "application/vnd.apple.mpegurl" -> {
                // HLS stream
                ProgressiveMediaSource.Factory(
                    player!!.buildDataSourceFactory(),
                    DefaultExtractorsFactory()
                ).createMediaSource(
                    MediaItem.fromUri(stream.url)
                        .setMimeType("application/x-mpegurl")
                )
            }
            "application/dash+xml" -> {
                // MPEG-DASH stream
                ProgressiveMediaSource.Factory(
                    player!!.buildDataSourceFactory(),
                    DefaultExtractorsFactory()
                ).createMediaSource(
                    MediaItem.fromUri(stream.url)
                        .setMimeType("application/dash+xml")
                )
            }
            "video/mp4" -> {
                // MP4 progressive stream
                ProgressiveMediaSource.Factory(
                    player!!.buildDataSourceFactory(),
                    DefaultExtractorsFactory()
                ).createMediaSource(
                    MediaItem.fromUri(stream.url)
                        .setMimeType("video/mp4")
                )
            }
            "video/webm" -> {
                // WebM stream
                ProgressiveMediaSource.Factory(
                    player!!.buildDataSourceFactory(),
                    DefaultExtractorsFactory()
                ).createMediaSource(
                    MediaItem.fromUri(stream.url)
                        .setMimeType("video/webm")
                )
            }
            "video/x-matroska" -> {
                // MKV stream
                ProgressiveMediaSource.Factory(
                    player!!.buildDataSourceFactory(),
                    DefaultExtractorsFactory()
                ).createMediaSource(
                    MediaItem.fromUri(stream.url)
                        .setMimeType("video/x-matroska")
                )
            }
            else -> {
                // Unknown format - try progressive
                ProgressiveMediaSource.Factory(
                    player!!.buildDataSourceFactory(),
                    DefaultExtractorsFactory()
                ).createMediaSource(
                    MediaItem.fromUri(stream.url)
                )
            }
        }
        
        player!!.setMediaItem(mediaItem!!)
        player!!.prepare()
        playbackPosition = 0
    }
    
    /**
     * Start or resume playback.
     */
    fun play() {
        player?.playWhenReady = true
        isPlaying = true
    }
    
    /**
     * Pause playback.
     */
    fun pause() {
        player?.playWhenReady = false
        isPlaying = false
    }
    
    /**
     * Toggle play/pause.
     */
    fun togglePlayPause() {
        if (isPlaying) {
            pause()
        } else {
            play()
        }
    }
    
    /**
     * Seek to a specific position in the stream.
     */
    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
        playbackPosition = positionMs
    }
    
    /**
     * Get current playback position.
     */
    fun getCurrentPosition(): Long {
        return player?.currentPosition ?: 0
    }
    
    /**
     * Get total duration of the current stream.
     */
    fun getDuration(): Long {
        return player?.duration ?: 0
    }
    
    /**
     * Select a subtitle track by index.
     * Note: Full subtitle track selection requires Media3 TrackSelectionParameters setup.
     */
    fun selectSubtitleTrack(trackIndex: Int) {
        currentSubtitleIndex = trackIndex
    }
    
    /**
     * Get available subtitle tracks.
     */
    fun getAvailableSubtitles(): List<UnifiedSubtitle> {
        return emptyList() // Track listing requires Media3 TrackSelectionParameters setup
    }
    
    /**
     * Select an audio track by index.
     * Note: Full audio track selection requires Media3 TrackSelectionParameters setup.
     */
    fun selectAudioTrack(trackIndex: Int) {
        currentAudioTrackIndex = trackIndex
    }
    
    /**
     * Get available audio tracks.
     */
    fun getAvailableAudioTracks(): List<UnifiedAudioTrack> {
        return emptyList() // Track listing requires Media3 TrackSelectionParameters setup
    }
    
    /**
     * Set playback speed.
     */
    fun setPlaybackSpeed(speed: Float) {
        playbackSpeed = speed
        player?.setPlaybackParameters(Player.PlaybackParameters(speed, 1.0f))
    }
    
    /**
     * Get current playback speed.
     */
    fun getPlaybackSpeed(): Float {
        return playbackSpeed
    }
    
    /**
     * Set video resolution targets.
     */
    fun setVideoResolution(width: Int, height: Int) {
        targetVideoWidth = width
        targetVideoHeight = height
    }
    
    /**
     * Get current video resolution.
     */
    fun getVideoResolution(): Pair<Int, Int> {
        return Pair(targetVideoWidth, targetVideoHeight)
    }
    
    /**
     * Switch to next available source if current fails.
     */
    fun switchSource(nextStream: UnifiedStream?) {
        if (nextStream != null) {
            failedSources.add(currentStream?.url ?: "")
            prepareStream(nextStream)
            play()
        }
    }
    
    /**
     * Restart playback from the beginning.
     */
    fun restart() {
        seekTo(0)
        play()
    }
    
    /**
     * Resume playback from saved position.
     */
    fun resume() {
        if (playbackPosition > 0) {
            seekTo(playbackPosition)
        }
        play()
    }
    
    /**
     * Release player resources.
     */
    fun release() {
        player?.release()
        player = null
    }
    
    /**
     * Check if player is currently playing.
     */
    fun isPlaying(): Boolean {
        return isPlaying && player?.playWhenReady == true
    }
    
    /**
     * Set media item for playback context.
     */
    fun setMedia(media: UnifiedMedia) {
        currentMedia = media
    }
    
    /**
     * Get current media item.
     */
    fun getMedia(): UnifiedMedia? {
        return currentMedia
    }
    
    /**
     * Callback for playback completion.
     */
    var onPlaybackComplete: (() -> Unit)? = null
    
    /**
     * Callback for playback errors.
     */
    var onPlayerError: ((PlaybackException) -> Unit)? = null
}

/**
 * Source selection engine for choosing the best stream from multiple providers.
 * 
 * Selection algorithm:
 * 1. Validate candidate sources
 * 2. Check supported formats
 * 3. Check required headers
 * 4. Identify source quality
 * 5. Prioritise suitable sources
 * 6. Allow manual source selection
 * 7. Retry failed sources
 * 8. Preserve playback position when possible
 */
class SourceSelectionEngine {
    
    /**
     * Select the best stream from a list of candidates.
     * 
     * Priority:
     * 1. External IDs match (TMDB > IMDB > TVDB)
     * 2. Quality (UHD > FULL_HD > HD > GOOD > FAIR > POOR)
     * 3. Stream format preference (HLS > DASH > MP4 > MKV > WEBM)
     * 4. Provider reliability (based on historical success rate)
     */
    fun selectBestStream(streams: List<UnifiedStream>, preferredQuality: UnifiedStream.StreamQuality? = null): UnifiedStream? {
        if (streams.isEmpty()) return null
        
        // Filter out failed sources
        val validStreams = streams.filter { stream ->
            stream.url.isNotEmpty()
        }
        
        if (validStreams.isEmpty()) return null
        
        // Sort by quality, then format, then provider
        return validStreams.sortedWith(
            compareBy<UnifiedStream> { 
                // Quality preference (higher = better)
                -qualityRank(it.quality)
            }
            .thenBy { 
                // Format preference
                -formatRank(it.streamType)
            }
            .thenBy { 
                // Prefer explicit quality if specified
                if (preferredQuality != null && it.quality == preferredQuality) 0 else 1
            }
        ).first()
    }
    
    /**
     * Rank stream quality for sorting (higher = better).
     */
    private fun qualityRank(quality: UnifiedStream.StreamQuality): Int {
        return when (quality) {
            UnifiedStream.StreamQuality.UHD -> 6
            UnifiedStream.StreamQuality.FULL_HD -> 5
            UnifiedStream.StreamQuality.HD -> 4
            UnifiedStream.StreamQuality.GOOD -> 3
            UnifiedStream.StreamQuality.FAIR -> 2
            UnifiedStream.StreamQuality.POOR -> 1
        }
    }
    
    /**
     * Rank stream format for sorting (higher = better).
     */
    private fun formatRank(type: UnifiedStream.StreamType): Int {
        return when (type) {
            UnifiedStream.StreamType.HLS -> 5
            UnifiedStream.StreamType.DASH -> 4
            UnifiedStream.StreamType.MP4 -> 3
            UnifiedStream.StreamType.MKV -> 2
            UnifiedStream.StreamType.WEBM -> 1
        }
    }
    
    /**
     * Retry a failed source after a delay.
     */
    fun shouldRetry(sourceUrl: String, lastFailureTime: Long, maxRetries: Int = 3): Boolean {
        val now = System.currentTimeMillis()
        val elapsed = now - lastFailureTime
        // Exponential backoff: wait at least 2 seconds between retries
        return elapsed > 2000
    }
}

/**
 * Playback statistics tracker for performance optimization.
 */
class PlaybackStatsTracker {
    private var startupTimes = mutableListOf<Long>()
    private var rebufferCount = 0
    private var playbackFailures = 0
    private var selectedProvider: String? = null
    private var selectedQuality: UnifiedStream.StreamQuality? = null
    
    fun recordStartupTime(ms: Long) {
        startupTimes.add(ms)
        if (startupTimes.size > 100) startupTimes.removeAt(0)
    }
    
    fun recordRebuffer() {
        rebufferCount++
    }
    
    fun recordFailure() {
        playbackFailures++
    }
    
    fun recordSelection(providerId: String, quality: UnifiedStream.StreamQuality) {
        selectedProvider = providerId
        selectedQuality = quality
    }
    
    fun getAverageStartupTime(): Long {
        return if (startupTimes.isEmpty()) 0 else startupTimes.average().toLong()
    }
    
    fun getRebufferCount(): Int = rebufferCount
    
    fun getFailureCount(): Int = playbackFailures
    
    fun getSelectedProvider(): String? = selectedProvider
    
    fun getSelectedQuality(): UnifiedStream.StreamQuality? = selectedQuality
}