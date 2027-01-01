package app.ayzal.provider.stremio

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedCredit
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import app.ayzal.core.util.StreamUtils
import app.ayzal.core.util.TextNormalizer

/** Maps add-on protocol DTOs to AYZAL's unified models. NuvioResultMapper extends this mapping. */
interface AddonResultMapper {
    val ecosystem: Ecosystem
    fun mediaFromCatalog(item: AddonCatalogItem, providerId: String, providerName: String): UnifiedMedia
    fun mediaFromMeta(meta: AddonMeta, providerId: String, providerName: String, requestedType: MediaType, requestedId: String): UnifiedMedia
    fun streamFromAddon(stream: AddonStream, index: Int, providerId: String, providerName: String): UnifiedStream?
    fun subtitleFromAddon(sub: AddonSubtitle, providerId: String): UnifiedSubtitle
}

open class StremioResultMapper(
    override val ecosystem: Ecosystem = Ecosystem.STREMIO,
) : AddonResultMapper {

    override fun mediaFromCatalog(item: AddonCatalogItem, providerId: String, providerName: String): UnifiedMedia =
        UnifiedMedia(
            id = item.id,
            title = item.name,
            poster = item.poster,
            background = item.background,
            logo = item.logo,
            description = item.description,
            releaseYear = TextNormalizer.yearOf(item.releaseInfo),
            releaseInfo = item.releaseInfo,
            genres = item.genres,
            rating = item.imdbRating?.toDoubleOrNull(),
            runtime = item.runtime,
            mediaType = MediaType.fromKey(item.type),
            providerId = providerId,
            providerName = providerName,
            ecosystem = ecosystem,
            externalIds = externalIdsOf(item.id),
        )

    override fun mediaFromMeta(
        meta: AddonMeta,
        providerId: String,
        providerName: String,
        requestedType: MediaType,
        requestedId: String,
    ): UnifiedMedia =
        UnifiedMedia(
            id = meta.id.ifBlank { requestedId },
            title = meta.name,
            poster = meta.poster,
            background = meta.background ?: meta.poster,
            logo = meta.logo,
            description = meta.description,
            releaseYear = TextNormalizer.yearOf(meta.releaseInfo) ?: TextNormalizer.yearOf(meta.released),
            releaseInfo = meta.releaseInfo ?: meta.released?.take(4),
            genres = meta.genres,
            rating = meta.imdbRating?.toDoubleOrNull(),
            runtime = meta.runtime,
            mediaType = MediaType.fromKey(meta.type).takeIf { it != MediaType.OTHER } ?: requestedType,
            providerId = providerId,
            providerName = providerName,
            ecosystem = ecosystem,
            externalIds = externalIdsOf(meta.id.ifBlank { requestedId }),
            cast = meta.cast.map { UnifiedCredit(name = it) },
            director = meta.director,
            writer = meta.writer,
            country = meta.country,
            language = meta.language,
            status = meta.status,
            episodes = meta.videos.map { videoToEpisode(it, meta.seasonPosters) },
            trailerYtId = meta.trailers.firstOrNull()?.source,
            defaultVideoId = meta.defaultVideoId,
        )

    protected open fun videoToEpisode(v: AddonVideo, seasonPosters: Map<String, String> = emptyMap()): UnifiedEpisode = UnifiedEpisode(
        id = v.id,
        title = v.title,
        season = v.season,
        episode = v.episode,
        overview = v.overview,
        thumbnail = v.thumbnail ?: seasonPosters[v.season.toString()] ?: v.seasonPoster,
        released = v.released,
        runtime = v.runtime,
        available = v.available,
        rating = v.rating,
    )

    override fun streamFromAddon(
        stream: AddonStream,
        index: Int,
        providerId: String,
        providerName: String,
    ): UnifiedStream? {
        val url: String
        val type: StreamType
        when {
            !stream.url.isNullOrBlank() -> {
                url = stream.url
                type = StreamUtils.detectStreamType(url)
            }
            !stream.infoHash.isNullOrBlank() -> {
                url = magnetOf(stream)
                type = StreamType.MAGNET
            }
            !stream.ytId.isNullOrBlank() -> {
                url = "https://www.youtube.com/watch?v=${stream.ytId}"
                type = StreamType.YOUTUBE
            }
            !stream.externalUrl.isNullOrBlank() -> {
                url = stream.externalUrl
                type = StreamType.OTHER
            }
            else -> return null
        }

        val quality = StreamUtils.detectQuality(stream.name, stream.title, stream.description, stream.filename)
        val sourceName = stream.name?.takeIf { it.isNotBlank() } ?: providerName
        return UnifiedStream(
            id = "$providerId#s$index",
            providerId = providerId,
            providerName = providerName,
            ecosystem = ecosystem,
            sourceName = sourceName,
            url = url,
            requestHeaders = stream.requestHeaders,
            responseHeaders = stream.responseHeaders,
            mimeType = StreamUtils.guessMimeType(type),
            quality = quality,
            streamType = type,
            subtitles = stream.subtitles.map { subtitleFromAddon(it, providerId) },
            description = listOfNotNull(stream.title, stream.description).distinct().joinToString(" · ").takeIf { it.isNotBlank() },
            filename = stream.filename,
            videoSize = stream.videoSize,
            videoHash = stream.videoHash,
            bingeGroup = stream.bingeGroup,
            notWebReady = stream.notWebReady,
            externalUrl = stream.externalUrl,
        )
    }

    override fun subtitleFromAddon(sub: AddonSubtitle, providerId: String): UnifiedSubtitle =
        UnifiedSubtitle(
            language = sub.lang,
            displayName = sub.label,
            url = sub.url,
            mimeType = mimeTypeOfSubtitle(sub.url),
            format = formatOfSubtitle(sub.url),
            id = sub.id,
            headers = sub.headers,
        )

    protected fun magnetOf(stream: AddonStream): String = buildString {
        append("magnet:?xt=urn:btih:").append(stream.infoHash)
        val dn = stream.filename ?: stream.title ?: stream.name
        if (!dn.isNullOrBlank()) append("&dn=").append(AddonUrls.encodeExtraValue(dn))
        for (src in stream.sources) {
            val tracker = when {
                src.startsWith("tracker:") -> src.removePrefix("tracker:")
                src.startsWith("udp://") || src.startsWith("http://") || src.startsWith("https://") || src.startsWith("wss://") -> src
                else -> null
            }
            if (tracker != null) append("&tr=").append(AddonUrls.encodeExtraValue(tracker))
        }
    }

    companion object {
        fun externalIdsOf(id: String): Map<String, String> {
            val out = linkedMapOf<String, String>()
            val head = id.substringBefore(":")
            if (head.startsWith("tt") && head.length > 2 && head.drop(2).all { it.isDigit() }) out["imdb"] = head
            if (id.startsWith("tmdb:")) id.removePrefix("tmdb:").substringBefore(":").takeIf { it.isNotBlank() }?.let { out["tmdb"] = it }
            return out
        }

        fun mimeTypeOfSubtitle(url: String): String? = when (formatOfSubtitle(url)) {
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            "ass", "ssa" -> "text/x-ssa"
            "sub" -> "text/plain"
            else -> null
        }

        fun formatOfSubtitle(url: String): String? {
            val path = url.substringBefore("?").substringBefore("#").lowercase()
            return when {
                path.endsWith(".srt") -> "srt"
                path.endsWith(".vtt") -> "vtt"
                path.endsWith(".ass") -> "ass"
                path.endsWith(".ssa") -> "ssa"
                path.endsWith(".sub") -> "sub"
                path.endsWith(".ttml") || path.endsWith(".xml") -> "ttml"
                else -> null
            }
        }
    }
}
