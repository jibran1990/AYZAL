package app.ayzal.provider.stremio

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import app.ayzal.provider.api.ProviderCapability

/**
 * High-level Stremio add-on client: manifest + protocol engine + mapper.
 * NuvioAddonClient subclasses this to add Nuvio-specific behaviour.
 */
open class StremioAddonClient(
    val manifestUrl: String,
    val manifest: AddonManifest,
    val protocol: AddonProtocolClient,
    val mapper: AddonResultMapper = StremioResultMapper(Ecosystem.STREMIO),
    val ecosystem: Ecosystem = Ecosystem.STREMIO,
) {
    val providerId: String = providerIdFor(manifestUrl)
    val providerName: String get() = manifest.name
    val capabilities: Set<ProviderCapability> get() = AddonManifestParser.capabilities(manifest)
    val limitations: List<String> get() = AddonManifestParser.limitations(manifest)

    fun supports(resource: AddonResourceName, type: String, id: String): Boolean =
        AddonMatcher.matches(manifest, resource, type, id)

    open suspend fun catalog(type: String, catalogId: String, extras: Map<String, String> = emptyMap()): List<UnifiedMedia> {
        val items = protocol.catalog(manifest, type, catalogId, extras)
        return items.map { mapper.mediaFromCatalog(it, providerId, providerName) }.distinctBy { it.id }
    }

    open suspend fun search(type: String, catalogId: String, query: String, skip: Int = 0): List<UnifiedMedia> {
        val extras = linkedMapOf("search" to query)
        if (skip > 0) extras["skip"] = skip.toString()
        return catalog(type, catalogId, extras)
    }

    open suspend fun meta(type: String, id: String): UnifiedMedia? {
        val meta = protocol.meta(manifest, type, id) ?: return null
        return mapper.mediaFromMeta(meta, providerId, providerName, MediaType.fromKey(type), id)
    }

    open suspend fun streams(type: String, id: String): List<UnifiedStream> {
        val items = protocol.streams(manifest, type, id)
        return items.mapIndexedNotNull { index, s -> mapper.streamFromAddon(s, index, providerId, providerName) }
    }

    open suspend fun subtitles(
        type: String,
        id: String,
        videoHash: String? = null,
        videoSize: Long? = null,
        filename: String? = null,
    ): List<UnifiedSubtitle> {
        val items = protocol.subtitles(manifest, type, id, videoHash, videoSize, filename)
        return items.map { mapper.subtitleFromAddon(it, providerId) }.distinctBy { it.url }
    }

    companion object {
        fun providerIdFor(manifestUrl: String): String = "addon:$manifestUrl"
    }
}
