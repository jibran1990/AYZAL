package app.ayzal.core.util

import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedStream

/** Quality tags and stream-type detection shared by all mappers. */
object StreamUtils {
    private val QUALITY_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("""\b(2160p|4k|uhd)\b""", RegexOption.IGNORE_CASE) to "4K",
        Regex("""\b(1440p|2k)\b""", RegexOption.IGNORE_CASE) to "1440p",
        Regex("""\b(1080p|fhd)\b""", RegexOption.IGNORE_CASE) to "1080p",
        Regex("""\b(720p|hd)\b""", RegexOption.IGNORE_CASE) to "720p",
        Regex("""\b(480p|sd)\b""", RegexOption.IGNORE_CASE) to "480p",
        Regex("""\b(360p|240p)\b""", RegexOption.IGNORE_CASE) to "360p",
    )

    fun qualityLabel(rank: Int): String = when {
        rank >= 2160 -> "4K"
        rank >= 1440 -> "1440p"
        rank >= 1080 -> "1080p"
        rank >= 720 -> "720p"
        rank >= 480 -> "480p"
        rank >= 360 -> "360p"
        else -> ""
    }

    fun rankOf(label: String?): Int = when (label?.uppercase()) {
        "4K", "2160P", "UHD" -> 2160
        "1440P" -> 1440
        "1080P", "FHD" -> 1080
        "720P", "HD" -> 720
        "480P", "SD" -> 480
        "360P" -> 360
        else -> 0
    }

    private val CAM_PATTERN = Regex("""\b(cam|hdcam|hqcam|ts|telesync|telecine)\b""", RegexOption.IGNORE_CASE)

    /**
     * Extracts the best quality label present in free text (name + title + description).
     * CAM/TS releases are flagged as "CAM" first; otherwise the highest resolution wins, so
     * "1080p" beats a stray "HD" in the same string.
     */
    fun detectQuality(vararg texts: String?): String? {
        val joined = texts.filterNot { it.isNullOrBlank() }.joinToString(" ")
        if (joined.isBlank()) return null
        if (CAM_PATTERN.containsMatchIn(joined)) return "CAM"
        for ((regex, label) in QUALITY_PATTERNS) {
            if (regex.containsMatchIn(joined)) return label
        }
        return null
    }

    fun detectStreamType(url: String, hint: StreamType? = null): StreamType {
        if (hint != null && hint != StreamType.OTHER) return hint
        val lower = url.lowercase()
        return when {
            lower.startsWith("magnet:") -> StreamType.MAGNET
            lower.contains(".m3u8") -> StreamType.HLS
            lower.contains(".mpd") -> StreamType.DASH
            lower.startsWith("https://www.youtube.com/") || lower.startsWith("https://youtube.com/") ||
                lower.startsWith("https://m.youtube.com/") || lower.startsWith("https://youtu.be/") -> StreamType.YOUTUBE
            lower.startsWith("http://") || lower.startsWith("https://") -> StreamType.HTTP
            else -> StreamType.OTHER
        }
    }

    fun guessMimeType(streamType: StreamType): String? = when (streamType) {
        StreamType.HLS -> "application/x-mpegURL"
        StreamType.DASH -> "application/dash+xml"
        StreamType.HTTP -> "video/mp4"
        else -> null
    }

    fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> ""
        bytes >= 1L shl 30 -> String.format(java.util.Locale.US, "%.1f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> String.format(java.util.Locale.US, "%.0f KB", bytes / (1L shl 10).toDouble())
        else -> "$bytes B"
    }
}

/** Orders candidate streams for automatic playback and for the manual source picker. */
object StreamRanker {
    fun score(stream: UnifiedStream, preferredQualityRank: Int? = null): Double {
        var score = 0.0
        if (!stream.isDirectlyPlayable) return -1000.0
        val q = StreamUtils.rankOf(stream.quality)
        score += q / 500.0
        if (preferredQualityRank != null && q > 0) {
            // Exact matches get a strong bonus; other resolutions are pushed down by distance.
            score += if (q == preferredQualityRank) 2.5 else -kotlin.math.abs(preferredQualityRank - q) / 400.0
        }
        when (stream.streamType) {
            StreamType.HLS -> score += 1.5
            StreamType.HTTP -> score += 0.8
            StreamType.DASH -> score += 0.7
            else -> {}
        }
        if (stream.requestHeaders.isEmpty()) score += 0.5
        if (stream.url.startsWith("https://")) score += 0.3
        if (stream.quality == "CAM") score -= 4.0
        if (stream.videoSize != null && stream.videoSize > 700L * 1024 * 1024) score += 0.3
        return score
    }

    fun rank(streams: List<UnifiedStream>, preferredQualityRank: Int? = null): List<UnifiedStream> =
        streams.sortedWith(
            compareByDescending<UnifiedStream> { score(it, preferredQualityRank) }
                .thenBy { it.providerName.lowercase() }
                .thenBy { it.sourceName.lowercase() },
        )
}

object TimeUtils {
    fun formatMs(ms: Long): String {
        if (ms <= 0) return "0:00"
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(java.util.Locale.US, "%d:%02d", m, s)
        }
    }

    fun remainingMs(positionMs: Long, durationMs: Long): Long = (durationMs - positionMs).coerceAtLeast(0)
}
