package app.ayzal.provider.manager

import app.ayzal.core.model.MediaType
import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import app.ayzal.core.util.StreamRanker
import app.ayzal.database.SettingsStore
import app.ayzal.provider.cloudstream.CloudstreamEngine
import app.ayzal.provider.stremio.AddonResourceName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class StreamBundle(
    val streams: List<UnifiedStream> = emptyList(),
    val subtitles: List<UnifiedSubtitle> = emptyList(),
    val errors: List<String> = emptyList(),
    val tookMs: Long = 0,
) {
    val playable: List<UnifiedStream> get() = streams.filter { it.isDirectlyPlayable }
    val best: UnifiedStream? get() = playable.firstOrNull()
}

/**
 * Aggregates streams and subtitles for one movie or episode from every enabled provider:
 *  - add-on stream resources (Stremio + Nuvio, respecting id prefix rules);
 *  - add-on subtitle resources (add-on subtitles are merged with stream-embedded subtitles);
 *  - CloudStream extensions (directly for `cs:` items, or by title matching for IMDb-addressed ones).
 *
 * Results are de-duplicated and ranked by [StreamRanker]; P2P/YouTube/external entries remain
 * visible at the bottom but are never auto-selected for playback.
 */
class StreamEngine(
    private val providerManager: UnifiedProviderManager,
    private val cloudstreamEngine: CloudstreamEngine,
    private val settingsStore: SettingsStore,
) {
    private data class AddonHit(
        val streams: List<UnifiedStream> = emptyList(),
        val subtitles: List<UnifiedSubtitle> = emptyList(),
        val errors: List<String> = emptyList(),
    )

    suspend fun gather(
        media: UnifiedMedia,
        episode: UnifiedEpisode? = null,
        includeAddons: Boolean = true,
        includeCloudstream: Boolean = true,
    ): StreamBundle = withContext(Dispatchers.Default) {
        val started = System.currentTimeMillis()
        val errors = java.util.concurrent.CopyOnWriteArrayList<String>()
        val type: String = if (media.mediaType == MediaType.SERIES || episode != null) "series" else "movie"
        val isSeries = type == "series"
        val addonId = resolveAddonId(media, episode, isSeries)
        val canQueryAddons = includeAddons && addonId != null
        val canQueryCloudstream = includeCloudstream && (!isSeries || episode != null) &&
            cloudstreamEngine.providers().isNotEmpty()

        val addonHits: List<AddonHit> = if (canQueryAddons) gatherAddons(type, addonId!!, errors) else emptyList()
        val csErrors = java.util.concurrent.CopyOnWriteArrayList<String>()
        val csResult = if (canQueryCloudstream) gatherCloudstream(media, episode, isSeries, csErrors) else null
        errors.addAll(csErrors)

        val allStreams = ArrayList<UnifiedStream>()
        addonHits.forEach { allStreams.addAll(it.streams) }
        csResult?.streams?.let { allStreams.addAll(it) }

        val subtitles = ArrayList<UnifiedSubtitle>()
        addonHits.forEach { subtitles.addAll(it.subtitles) }
        csResult?.subtitles?.let { subtitles.addAll(it) }
        allStreams.forEach { subtitles.addAll(it.subtitles) }

        val settings = runCatching { settingsStore.current() }.getOrNull()
        val deduped = dedupeStreams(allStreams)
        val ranked = StreamRanker.rank(deduped, settings?.preferredQualityRank())

        val distinctSubs = subtitles
            .filter { it.url.startsWith("http") }
            .distinctBy { it.url }
            .sortedBy { sub ->
                val lang = sub.language.lowercase()
                val pref = settings?.defaultSubtitleLang?.lowercase().orEmpty()
                when {
                    pref.isNotEmpty() && (lang == pref || lang.startsWith(pref.take(2))) -> 0
                    lang.startsWith("en") -> 1
                    else -> 2
                }
            }

        StreamBundle(
            streams = ranked,
            subtitles = distinctSubs,
            errors = errors.toList(),
            tookMs = System.currentTimeMillis() - started,
        )
    }

    /** The id sent to add-on stream/subtitle resources. */
    private fun resolveAddonId(media: UnifiedMedia, episode: UnifiedEpisode?, isSeries: Boolean): String? {
        if (episode != null) return episode.id
        if (media.id.startsWith("cs:")) return null
        if (media.id.startsWith("tmdb:")) {
            if (!isSeries) return media.imdbId
            return null
        }
        return media.id
    }

    private suspend fun gatherAddons(
        type: String,
        id: String,
        errors: MutableList<String>,
    ): List<AddonHit> {
        val clients = providerManager.enabledAddonClients()
        if (clients.isEmpty()) return emptyList()
        val gate = Semaphore(8)
        return coroutineScope {
            clients.map { client ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val supportsStream = client.supports(AddonResourceName.STREAM, type, id)
                        val supportsSubs = client.supports(AddonResourceName.SUBTITLES, type, id)
                        if (!supportsStream && !supportsSubs) return@withPermit null
                        var streams: List<UnifiedStream> = emptyList()
                        var subtitles: List<UnifiedSubtitle> = emptyList()
                        val hitErrors = ArrayList<String>()

                        if (supportsStream) {
                            val started = System.currentTimeMillis()
                            try {
                                streams = client.streams(type, id)
                                providerManager.recordSuccess(client.providerId, "streams $id", System.currentTimeMillis() - started)
                            } catch (t: Throwable) {
                                val msg = t.message ?: "Stream request failed"
                                hitErrors.add("${client.providerName}: $msg")
                                providerManager.recordFailure(client.providerId, client.providerName, "streams $id", System.currentTimeMillis() - started, msg)
                            }
                        }
                        if (supportsSubs) {
                            try {
                                subtitles = client.subtitles(type, id)
                            } catch (t: Throwable) {
                                hitErrors.add("${client.providerName} subtitles: ${t.message ?: "failed"}")
                            }
                        }
                        errors.addAll(hitErrors)
                        AddonHit(streams = streams, subtitles = subtitles, errors = hitErrors)
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun gatherCloudstream(
        media: UnifiedMedia,
        episode: UnifiedEpisode?,
        isSeries: Boolean,
        errors: MutableList<String>,
    ): app.ayzal.provider.api.StreamResult {
        val started = System.currentTimeMillis()
        val result = try {
            if (media.id.startsWith("cs:")) {
                val csId = episode?.id ?: media.id
                cloudstreamEngine.streamsForCsId(csId)
            } else {
                val imdb = media.imdbId
                cloudstreamEngine.streamsForImdb(
                    imdbId = imdb ?: media.id,
                    title = media.title,
                    year = media.releaseYear,
                    mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                    season = if (isSeries) episode?.season else null,
                    episode = if (isSeries) episode?.episode else null,
                )
            }
        } catch (t: Throwable) {
            errors.add("CloudStream: ${t.message ?: "stream extraction failed"}")
            app.ayzal.provider.api.StreamResult()
        }
        errors.addAll(result.errors.map { "CloudStream: ${it.message ?: "provider failed"}" }.distinct().take(6))
        if (result.streams.isNotEmpty()) {
            providerManager.recordSuccess("cloudstream", "streams ${media.title}", System.currentTimeMillis() - started)
        } else if (result.errors.isNotEmpty()) {
            providerManager.recordFailure("cloudstream", "CloudStream", "streams ${media.title}", System.currentTimeMillis() - started, result.errors.first().message ?: "failed")
        }
        return result
    }

    private fun dedupeStreams(streams: List<UnifiedStream>): List<UnifiedStream> {
        val seen = HashSet<String>()
        val out = ArrayList<UnifiedStream>()
        for (s in streams) {
            val key = when (s.streamType) {
                StreamType.MAGNET -> "magnet:" + s.url.substringAfter("btih:", s.url).substringBefore("&").lowercase()
                else -> s.url.trim().substringBefore("#")
            }
            if (seen.add(key)) out.add(s)
        }
        return out
    }

    companion object {
        /** Human-readable summary shown on the source picker header. */
        fun summary(bundle: StreamBundle): String {
            val playable = bundle.playable.size
            val total = bundle.streams.size
            val parts = ArrayList<String>()
            parts += if (total == playable) "$playable source(s)" else "$playable playable · ${total - playable} unavailable"
            if (bundle.subtitles.isNotEmpty()) parts += "${bundle.subtitles.size} subtitle(s)"
            return parts.joinToString(" · ")
        }
    }
}
