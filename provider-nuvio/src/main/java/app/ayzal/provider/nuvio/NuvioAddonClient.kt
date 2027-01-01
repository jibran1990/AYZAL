package app.ayzal.provider.nuvio

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedCredit
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.provider.stremio.AddonCatalogItem
import app.ayzal.provider.stremio.AddonMeta
import app.ayzal.provider.stremio.AddonProtocolClient
import app.ayzal.provider.stremio.AddonResultMapper
import app.ayzal.provider.stremio.AddonStream
import app.ayzal.provider.stremio.AddonUrls
import app.ayzal.provider.stremio.AddonVideo
import app.ayzal.provider.stremio.AddonManifest
import app.ayzal.provider.stremio.StremioAddonClient
import app.ayzal.provider.stremio.StremioResultMapper
import java.util.concurrent.ConcurrentHashMap

/**
 * NuvioResultMapper keeps every standard Stremio mapping and adds the documented Nuvio
 * extensions: landscapePoster, app_extras (certification, credits, seasonPosters),
 * videos[].seasonPoster and subtitle headers.
 */
class NuvioResultMapper : StremioResultMapper(Ecosystem.NUVIO) {

    override fun mediaFromCatalog(item: AddonCatalogItem, providerId: String, providerName: String): UnifiedMedia =
        super.mediaFromCatalog(item, providerId, providerName).copy(
            poster = item.poster ?: item.landscapePoster,
            landscapePoster = item.landscapePoster,
        )

    override fun mediaFromMeta(
        meta: AddonMeta,
        providerId: String,
        providerName: String,
        requestedType: MediaType,
        requestedId: String,
    ): UnifiedMedia {
        val base = super.mediaFromMeta(meta, providerId, providerName, requestedType, requestedId)
        val credits = if (meta.appCast.isNotEmpty()) {
            meta.appCast.map { UnifiedCredit(it.name, it.character, it.photo) }
        } else {
            base.cast
        }
        val directors = if (meta.appDirectors.isNotEmpty()) meta.appDirectors.map { it.name } else base.director
        val writers = if (meta.appWriters.isNotEmpty()) meta.appWriters.map { it.name } else base.writer
        return base.copy(
            landscapePoster = meta.landscapePoster ?: base.landscapePoster,
            certification = meta.certification,
            cast = credits,
            director = directors,
            writer = writers,
            background = base.background ?: meta.landscapePoster ?: meta.poster,
        )
    }

    override fun videoToEpisode(v: AddonVideo, seasonPosters: Map<String, String> = emptyMap()): UnifiedEpisode {
        val base = super.videoToEpisode(v, seasonPosters)
        return base.copy(thumbnail = v.thumbnail ?: v.seasonPoster ?: seasonPosters[v.season.toString()])
    }
}

/**
 * Nuvio adapter. Uses the shared add-on protocol engine, then applies Nuvio semantics:
 *  - meta responses may carry per-episode `videos[].streams`, which are preferred for that episode;
 *  - Nuvio extension fields are parsed by NuvioResultMapper;
 *  - manifest query strings are forwarded to every request (handled by AddonUrls for both).
 */
class NuvioAddonClient(
    manifestUrl: String,
    manifest: AddonManifest,
    protocol: AddonProtocolClient,
) : StremioAddonClient(
    manifestUrl = manifestUrl,
    manifest = manifest,
    protocol = protocol,
    mapper = NuvioResultMapper(),
    ecosystem = Ecosystem.NUVIO,
) {
    private val rawMetaCache = ConcurrentHashMap<String, AddonMeta>()

    override suspend fun meta(type: String, id: String): UnifiedMedia? {
        val raw = protocol.meta(manifest, type, id) ?: return null
        rawMetaCache["$type:$id"] = raw
        return mapper.mediaFromMeta(raw, providerId, providerName, MediaType.fromKey(type), id)
    }

    override suspend fun streams(type: String, id: String): List<UnifiedStream> {
        val embedded = embeddedEpisodeStreams(id)
        if (embedded.isNotEmpty()) {
            return embedded.mapIndexedNotNull { index, s -> mapper.streamFromAddon(s, index, providerId, providerName) }
        }
        return super.streams(type, id)
    }

    /** Finds `videos[].streams` for an episode id such as `tt0000002:1:3`. */
    private suspend fun embeddedEpisodeStreams(episodeId: String): List<AddonStream> {
        val parts = episodeId.split(":")
        if (parts.size < 3) return emptyList()
        val baseId = parts.dropLast(2).joinToString(":")
        val season = parts[parts.size - 2].toIntOrNull() ?: return emptyList()
        val episode = parts.last().toIntOrNull() ?: return emptyList()
        val meta = rawMetaCache["series:$baseId"] ?: rawMetaCache["movie:$baseId"] ?: try {
            protocol.meta(manifest, "series", baseId)?.also { rawMetaCache["series:$baseId"] = it }
        } catch (_: Throwable) {
            null
        } ?: return emptyList()
        val video = meta.videos.firstOrNull { it.id == episodeId }
            ?: meta.videos.firstOrNull { it.season == season && it.episode == episode }
        return video?.streams.orEmpty()
    }

    /** Nuvio page size declared on the catalog (falls back to 20). */
    fun pageSizeOf(catalogId: String, type: String): Int =
        manifest.catalogs.firstOrNull { it.id == catalogId && it.type == type }?.pageSize?.coerceIn(1, 100) ?: 20
}

/** Installs/creates Nuvio add-on clients. */
class NuvioAddonFactory(private val protocol: AddonProtocolClient) {
    suspend fun install(manifestUrl: String): NuvioAddonClient {
        val normalized = AddonUrls.normalizeManifestUrl(manifestUrl)
        val manifest = protocol.fetchManifest(normalized)
        return NuvioAddonClient(normalized, manifest, protocol)
    }

    fun create(manifestUrl: String, manifest: AddonManifest): NuvioAddonClient =
        NuvioAddonClient(manifestUrl, manifest, protocol)
}
