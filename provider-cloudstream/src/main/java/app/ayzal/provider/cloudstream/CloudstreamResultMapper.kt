package app.ayzal.provider.cloudstream

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import app.ayzal.core.util.StreamUtils
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvType
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Local representation of ExtractorLink.
 * Defined here because the CloudStream library v4.9.1 was compiled with Kotlin 2.4.0
 * metadata, which is incompatible with the project's Kotlin 2.4.21 and prevents
 * direct type references from compiling.
 */
data class CloudLink(
    val url: String,
    val type: String,
    val name: String,
    val quality: Int,
    val referer: String,
    val headers: Map<String, String>,
    val source: String
)

/** Maps CloudStream runtime objects into AYZAL's unified models. */
class CloudstreamResultMapper {

    fun mediaFromSearch(apiName: String, item: SearchResponse): UnifiedMedia {
        val providerId = providerIdOf(apiName)
        return UnifiedMedia(
            id = csId(apiName, item.url),
            title = item.name,
            poster = item.posterUrl,
            mediaType = mediaTypeOf(item.type),
            providerId = providerId,
            providerName = apiName,
            ecosystem = Ecosystem.CLOUDSTREAM,
            fromProviderSearch = true,
        )
    }

    fun mediaFromLoad(apiName: String, id: String, load: LoadResponse): UnifiedMedia {
        val providerId = providerIdOf(apiName)
        val episodes = when (load) {
            is TvSeriesLoadResponse -> load.episodes.mapIndexed { i, ep -> episodeOf(apiName, ep, i, load.posterUrl) }
            is AnimeLoadResponse -> animeEpisodes(load).mapIndexed { i, ep -> episodeOf(apiName, ep, i, load.posterUrl) }
            else -> emptyList()
        }
        return UnifiedMedia(
            id = id,
            title = load.name,
            poster = load.posterUrl,
            background = load.backgroundPosterUrl ?: load.posterUrl,
            description = load.plot,
            releaseYear = load.year,
            releaseInfo = load.year?.toString(),
            genres = load.tags.orEmpty(),
            runtime = load.duration?.let { "$it min" },
            mediaType = if (episodes.isNotEmpty()) MediaType.SERIES else MediaType.MOVIE,
            providerId = providerId,
            providerName = apiName,
            ecosystem = Ecosystem.CLOUDSTREAM,
            episodes = episodes,
            fromProviderSearch = true,
        )
    }

    fun animeEpisodes(load: AnimeLoadResponse): List<Episode> =
        load.episodes[DubStatus.Subbed]
            ?: load.episodes[DubStatus.Dubbed]
            ?: load.episodes.values.flatten()

    private fun episodeOf(apiName: String, ep: Episode, index: Int, fallbackPoster: String?): UnifiedEpisode =
        UnifiedEpisode(
            id = csId(apiName, ep.data),
            title = ep.name ?: "Episode ${ep.episode ?: (index + 1)}",
            season = ep.season ?: 1,
            episode = ep.episode ?: (index + 1),
            overview = ep.description,
            thumbnail = ep.posterUrl ?: fallbackPoster,
        )

    fun streamsFromLinks(
        apiName: String,
        links: List<CloudLink>,
        subtitles: List<SubtitleFile>,
    ): List<UnifiedStream> {
        val providerId = providerIdOf(apiName)
        val subs = subtitles.filter { it.url.startsWith("http") }.mapIndexed { idx, s ->
            UnifiedSubtitle(
                language = s.lang.ifBlank { "und" },
                displayName = s.lang.ifBlank { null },
                url = s.url,
                mimeType = mimeTypeOf(s.url),
                format = s.url.substringBefore("?").substringAfterLast(".", "").lowercase().takeIf { it.length in 2..5 },
                id = "cs-sub-$idx",
            )
        }
        return links.mapNotNull { link ->
            val rawUrl = link.url.trim()
            val fixedUrl = when {
                rawUrl.startsWith("//") -> "https:$rawUrl"
                rawUrl.startsWith("http://") || rawUrl.startsWith("https://") || rawUrl.startsWith("magnet:") -> rawUrl
                else -> return@mapNotNull null
            }
            val type = when {
                fixedUrl.startsWith("magnet:") -> StreamType.MAGNET
                link.type == "m3u8" -> StreamType.HLS
                link.type == "dash" -> StreamType.DASH
                else -> StreamUtils.detectStreamType(fixedUrl)
            }
            val quality = StreamUtils.qualityLabel(link.quality).takeIf { it.isNotBlank() }
                ?: StreamUtils.detectQuality(link.name, link.source, link.url)
            val headers = LinkedHashMap<String, String>()
            if (link.referer.isNotBlank()) headers["Referer"] = link.referer
            for ((k, v) in link.headers) if (k.isNotBlank() && v.isNotBlank()) headers[k] = v
            UnifiedStream(
                id = "$providerId#${fixedUrl.hashCode()}",
                providerId = providerId,
                providerName = apiName,
                ecosystem = Ecosystem.CLOUDSTREAM,
                sourceName = link.name.ifBlank { link.source.ifBlank { apiName } },
                url = fixedUrl,
                requestHeaders = headers,
                mimeType = StreamUtils.guessMimeType(type),
                quality = quality,
                streamType = type,
                subtitles = if (type == StreamType.MAGNET) emptyList() else subs,
                description = listOfNotNull(link.source.takeIf { it.isNotBlank() && it != link.name }, quality).joinToString(" · ").takeIf { it.isNotBlank() },
                notWebReady = true,
            )
        }
    }

    companion object {
        fun providerIdOf(apiName: String): String = "cloudstream:$apiName"

        fun csId(apiName: String, data: String): String = "cs:${enc(apiName)}:${enc(data)}"

        /** Returns (providerName, dataUrl) or null. */
        fun parseCsId(id: String): Pair<String, String>? {
            if (!id.startsWith("cs:")) return null
            val rest = id.removePrefix("cs:")
            val idx = rest.indexOf(':')
            if (idx <= 0) return null
            val provider = dec(rest.substring(0, idx))
            val data = dec(rest.substring(idx + 1))
            if (provider.isBlank() || data.isBlank()) return null
            return provider to data
        }

        fun maybeDecode(raw: String): String = try {
            if (raw.contains('%')) URLDecoder.decode(raw, "UTF-8") else raw
        } catch (_: Throwable) {
            raw
        }

        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        fun dec(s: String): String = try {
            URLDecoder.decode(s, "UTF-8")
        } catch (_: Throwable) {
            s
        }

        fun mediaTypeOf(type: TvType?): MediaType = when (type) {
            TvType.TvSeries, TvType.Anime, TvType.Cartoon, TvType.AsianDrama, TvType.OVA -> MediaType.SERIES
            else -> MediaType.MOVIE
        }

        fun mimeTypeOf(url: String): String? = when (url.substringBefore("?").substringAfterLast(".", "").lowercase()) {
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            "ass", "ssa" -> "text/x-ssa"
            else -> null
        }

        fun qualityRank(quality: Int): Int = when {
            quality >= 2160 -> 2160
            quality >= 1440 -> 1440
            quality >= 1080 -> 1080
            quality >= 720 -> 720
            quality >= 480 -> 480
            quality >= 360 -> 360
            else -> 0
        }
    }
}
