package app.ayzal.provider.manager

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.metadata.CinemetaClient
import app.ayzal.metadata.TmdbClient
import app.ayzal.provider.cloudstream.CloudstreamEngine
import app.ayzal.provider.stremio.AddonResourceName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class DetailsResult(
    val media: UnifiedMedia? = null,
    val recommendations: List<UnifiedMedia> = emptyList(),
    val sources: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val enrichment: List<String> = emptyList(),
)

/**
 * Loads full details for a title selected from any ecosystem:
 *  - add-on metadata resources (origin provider first, then every other enabled add-on);
 *  - Cinemeta fallback (artwork, description, episode list);
 *  - optional TMDB enrichment (credits, certification, recommendations, season episodes);
 *  - CloudStream extension `load()` for `cs:` items.
 */
class DetailsEngine(
    private val providerManager: UnifiedProviderManager,
    private val cloudstreamEngine: CloudstreamEngine,
    private val cinemeta: CinemetaClient,
    private val tmdb: TmdbClient,
) {
    suspend fun load(input: UnifiedMedia): DetailsResult = withContext(Dispatchers.Default) {
        val errors = java.util.concurrent.CopyOnWriteArrayList<String>()
        val sources = java.util.concurrent.CopyOnWriteArrayList<String>()
        when {
            input.id.startsWith("cs:") -> loadCloudstream(input, errors, sources)
            input.id.startsWith("tmdb:") -> loadTmdb(input, errors, sources)
            else -> loadAddon(input, errors, sources)
        }
    }

    private suspend fun loadCloudstream(
        input: UnifiedMedia,
        errors: MutableList<String>,
        sources: MutableList<String>,
    ): DetailsResult {
        val started = System.currentTimeMillis()
        val loaded = try {
            cloudstreamEngine.meta(input.id)
        } catch (t: Throwable) {
            errors.add("CloudStream: ${t.message ?: "failed to load details"}")
            null
        }
        if (loaded == null) {
            errors.add("${input.providerName.ifBlank { "Extension" }} could not load details for this title")
            return DetailsResult(media = input, sources = sources, errors = errors)
        }
        providerManager.recordSuccess(input.providerId, "details", System.currentTimeMillis() - started)
        sources.add("CloudStream: ${loaded.providerName}")
        var merged = mergeInto(input, loaded, keepIdentity = true)
        merged = enrichWithCinemeta(merged, errors, sources)
        val (enriched, recs) = enrichWithTmdb(merged, errors, sources)
        return DetailsResult(media = enriched, recommendations = recs, sources = sources, errors = errors)
    }

    private suspend fun loadTmdb(
        input: UnifiedMedia,
        errors: MutableList<String>,
        sources: MutableList<String>,
    ): DetailsResult {
        val tmdbId = input.tmdbId
        if (tmdbId == null || !tmdb.enabled) {
            errors.add("TMDB enrichment is not configured, so this recommendation has no details")
            return DetailsResult(media = input, sources = sources, errors = errors)
        }
        val isSeries = input.mediaType == MediaType.SERIES
        val details = runCatching {
            tmdb.enricher().lookup(input.copy(providerId = "tmdb", id = input.id), input.mediaType)
        }.getOrNull()
        if (details == null) {
            errors.add("TMDB could not load details")
            return DetailsResult(media = input, sources = sources, errors = errors)
        }
        sources.add("TMDB")
        var media = mergeTmdb(input, details)
        if (isSeries) media = loadTmdbFirstSeason(media, errors)
        return DetailsResult(media = media, recommendations = details.recommendations, sources = sources, errors = errors)
    }

    private suspend fun loadAddon(
        input: UnifiedMedia,
        errors: MutableList<String>,
        sources: MutableList<String>,
    ): DetailsResult {
        val typeKey = input.mediaType.key
        val clients = providerManager.enabledAddonClients()
            .filter { it.supports(AddonResourceName.META, typeKey, input.id) }
            .sortedBy { if (it.providerId == input.providerId) 0 else 1 }

        data class Hit(val providerName: String, val providerId: String, val media: UnifiedMedia, val tookMs: Long, val error: String?)

        val hits: List<Hit> = coroutineScope {
            clients.map { client ->
                async(Dispatchers.IO) {
                    val started = System.currentTimeMillis()
                    try {
                        val m = client.meta(typeKey, input.id)
                        val took = System.currentTimeMillis() - started
                        if (m == null) Hit(client.providerName, client.providerId, input, took, "No metadata returned")
                        else {
                            providerManager.recordSuccess(client.providerId, "meta", took)
                            Hit(client.providerName, client.providerId, m, took, null)
                        }
                    } catch (t: Throwable) {
                        val took = System.currentTimeMillis() - started
                        val msg = t.message ?: "Meta request failed"
                        providerManager.recordFailure(client.providerId, client.providerName, "meta", took, msg)
                        Hit(client.providerName, client.providerId, input, took, msg)
                    }
                }
            }.awaitAll()
        }

        val good = hits.filter { it.error == null && it.media !== input }
        var merged = input
        if (good.isNotEmpty()) {
            merged = mergeInto(input, good.first().media, keepIdentity = true)
            for (hit in good.drop(1)) merged = mergeInto(merged, hit.media, keepIdentity = true)
            good.forEach { sources.add("${it.providerName} (meta)") }
        } else {
            errors.addAll(hits.mapNotNull { h -> h.error?.let { "${h.providerName}: $it" } }.take(3))
        }

        merged = enrichWithCinemeta(merged, errors, sources)
        val (withTmdb, recs) = enrichWithTmdb(merged, errors, sources)
        merged = withTmdb

        // Episode fallback through TMDB when the title is a series with no episode list yet.
        if (merged.mediaType == MediaType.SERIES && merged.episodes.isEmpty() && tmdb.enabled) {
            merged = loadTmdbFirstSeason(merged, errors)
        }
        if (merged.episodes.isNotEmpty()) merged = merged.copy(episodes = merged.episodes.sortedWith(compareBy({ it.season }, { it.episode })))

        return DetailsResult(
            media = merged,
            recommendations = recs,
            sources = sources.toList(),
            errors = errors.toList(),
            enrichment = if (tmdb.enabled) listOf("TMDB") else emptyList(),
        )
    }

    private suspend fun enrichWithCinemeta(
        media: UnifiedMedia,
        errors: MutableList<String>,
        sources: MutableList<String>,
    ): UnifiedMedia {
        val imdb = media.imdbId ?: return media
        if (media.episodes.isNotEmpty() && media.poster != null && media.background != null && !media.description.isNullOrBlank()) return media
        val type = if (media.mediaType == MediaType.SERIES) "series" else "movie"
        val info = cinemeta.lookup(type, imdb) ?: return media
        sources.add("Cinemeta")
        return media.copy(
            title = media.title.ifBlank { info.title },
            poster = media.poster ?: info.poster,
            background = media.background ?: info.background,
            description = media.description ?: info.description,
            releaseYear = media.releaseYear ?: info.year,
            releaseInfo = media.releaseInfo ?: info.year?.toString(),
            genres = media.genres.ifEmpty { info.genres },
            episodes = media.episodes.ifEmpty { info.episodes },
        )
    }

    private suspend fun enrichWithTmdb(
        media: UnifiedMedia,
        errors: MutableList<String>,
        sources: MutableList<String>,
    ): Pair<UnifiedMedia, List<UnifiedMedia>> {
        if (!tmdb.enabled) return media to emptyList()
        val details = runCatching { tmdb.enricher().lookup(media, media.mediaType) }.getOrNull() ?: return media to emptyList()
        val enriched = mergeTmdb(media, details)
        if (!sources.contains("TMDB")) sources.add("TMDB (enrichment)")
        return enriched to details.recommendations
    }

    private fun mergeTmdb(media: UnifiedMedia, d: app.ayzal.metadata.TmdbDetails): UnifiedMedia {
        val extraIds = media.externalIds + mapOf("tmdb" to d.tmdbId)
        return media.copy(
            poster = media.poster ?: d.posterUrl(),
            background = media.background ?: d.backdropUrl(),
            landscapePoster = media.landscapePoster ?: d.backdropUrl(),
            description = media.description?.takeIf { it.isNotBlank() } ?: d.overview,
            releaseYear = media.releaseYear ?: d.releaseYear,
            releaseInfo = media.releaseInfo ?: d.releaseYear?.toString(),
            genres = media.genres.ifEmpty { d.genres },
            rating = media.rating ?: d.rating,
            runtime = media.runtime ?: d.runtimeMinutes?.let { "$it min" },
            certification = media.certification ?: d.certification,
            cast = media.cast.ifEmpty { d.cast },
            director = media.director.ifEmpty { d.directors },
            writer = media.writer.ifEmpty { d.writers },
            externalIds = extraIds,
        )
    }

    private suspend fun loadTmdbFirstSeason(media: UnifiedMedia, errors: MutableList<String>): UnifiedMedia {
        val tvId = media.tmdbId ?: return media
        val eps = runCatching { tmdb.seasonEpisodes(tvId, 1) }.getOrNull().orEmpty()
        if (eps.isEmpty()) return media
        return media.copy(episodes = eps, defaultVideoId = media.defaultVideoId ?: eps.first().id)
    }

    /** Lazily loads episodes of another season for TMDB-backed series (no-op for provider-backed ones). */
    suspend fun ensureSeasonEpisodes(media: UnifiedMedia, season: Int): List<UnifiedEpisode> {
        val existing = media.episodesOf(season)
        if (existing.isNotEmpty()) return existing
        if (media.episodes.isNotEmpty() && media.id.startsWith("cs:")) return existing
        val tvId = media.tmdbId ?: return emptyList()
        if (!tmdb.enabled) return emptyList()
        val eps = runCatching { tmdb.seasonEpisodes(tvId, season) }.getOrNull().orEmpty()
        return eps
    }

    companion object {
        /** Overlays [incoming] onto [base]; identity (id, provider, ecosystem) is preserved from [base]. */
        fun mergeInto(base: UnifiedMedia, incoming: UnifiedMedia, keepIdentity: Boolean = true): UnifiedMedia {
            val mergedEpisodes = base.episodes.ifEmpty { incoming.episodes }
            return base.copy(
                id = if (keepIdentity) base.id else incoming.id,
                title = incoming.title.ifBlank { base.title },
                poster = incoming.poster ?: base.poster,
                background = incoming.background ?: base.background,
                logo = base.logo ?: incoming.logo,
                landscapePoster = incoming.landscapePoster ?: base.landscapePoster,
                description = base.description?.takeIf { it.isNotBlank() } ?: incoming.description,
                releaseYear = base.releaseYear ?: incoming.releaseYear,
                releaseInfo = base.releaseInfo ?: incoming.releaseInfo,
                genres = base.genres.ifEmpty { incoming.genres },
                rating = base.rating ?: incoming.rating,
                runtime = base.runtime ?: incoming.runtime,
                mediaType = if (base.mediaType == MediaType.OTHER) incoming.mediaType else base.mediaType,
                providerId = if (keepIdentity) base.providerId else incoming.providerId,
                providerName = if (keepIdentity) base.providerName else incoming.providerName,
                ecosystem = if (keepIdentity) base.ecosystem else incoming.ecosystem,
                externalIds = incoming.externalIds + base.externalIds,
                certification = base.certification ?: incoming.certification,
                cast = base.cast.ifEmpty { incoming.cast },
                director = base.director.ifEmpty { incoming.director },
                writer = base.writer.ifEmpty { incoming.writer },
                country = base.country ?: incoming.country,
                language = base.language ?: incoming.language,
                status = base.status ?: incoming.status,
                episodes = mergedEpisodes,
                trailerYtId = base.trailerYtId ?: incoming.trailerYtId,
                defaultVideoId = base.defaultVideoId ?: incoming.defaultVideoId,
            )
        }
    }
}
