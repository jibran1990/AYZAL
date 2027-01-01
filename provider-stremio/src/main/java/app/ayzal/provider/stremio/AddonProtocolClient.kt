package app.ayzal.provider.stremio

import app.ayzal.network.AyzalHttp
import app.ayzal.network.AyzalJson
import app.ayzal.provider.api.ProviderException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

data class ProtocolTimeouts(
    val manifestMs: Long = 15_000,
    val catalogMs: Long = 20_000,
    val searchMs: Long = 8_000,
    val metaMs: Long = 20_000,
    val streamMs: Long = 20_000,
    val subtitlesMs: Long = 12_000,
)

/**
 * The shared add-on protocol engine used by both provider-stremio and provider-nuvio.
 * It performs HTTP requests and parses responses; it contains no ecosystem-specific policy.
 */
class AddonProtocolClient(
    private val http: AyzalHttp,
    private val timeouts: ProtocolTimeouts = ProtocolTimeouts(),
) {
    suspend fun fetchManifest(manifestUrl: String): AddonManifest {
        val providerId = "addon:$manifestUrl"
        val res = try {
            http.get(manifestUrl, timeoutMs = timeouts.manifestMs)
        } catch (t: Throwable) {
            throw ProviderException(providerId, "Manifest request failed: ${t.message ?: t.javaClass.simpleName}", t)
        }
        if (!res.isSuccessful) throw ProviderException(providerId, "Manifest request failed: HTTP ${res.code}")
        return try {
            AddonManifestParser.parse(manifestUrl, res.body)
        } catch (t: AddonManifestException) {
            throw ProviderException(providerId, t.message ?: "Invalid manifest", t)
        }
    }

    suspend fun catalog(
        manifest: AddonManifest,
        type: String,
        catalogId: String,
        extras: Map<String, String> = emptyMap(),
    ): List<AddonCatalogItem> {
        val url = AddonUrls.catalogUrl(manifest.manifestUrl, type, catalogId, extras)
        val timeout = if ("search" in extras) timeouts.searchMs else timeouts.catalogMs
        val body = getJson(manifest, url, timeout)
        return parseCatalogItems(body, manifest)
    }

    suspend fun meta(manifest: AddonManifest, type: String, id: String): AddonMeta? {
        val url = AddonUrls.metaUrl(manifest.manifestUrl, type, id)
        val body = getJson(manifest, url, timeouts.metaMs)
        return parseMeta(body, manifest)
    }

    suspend fun streams(manifest: AddonManifest, type: String, id: String): List<AddonStream> {
        val url = AddonUrls.streamUrl(manifest.manifestUrl, type, id)
        val body = getJson(manifest, url, timeouts.streamMs)
        return parseStreams(body, manifest)
    }

    suspend fun subtitles(
        manifest: AddonManifest,
        type: String,
        id: String,
        videoHash: String? = null,
        videoSize: Long? = null,
        filename: String? = null,
    ): List<AddonSubtitle> {
        val url = AddonUrls.subtitlesUrl(manifest.manifestUrl, type, id, videoHash, videoSize, filename)
        val body = getJson(manifest, url, timeouts.subtitlesMs)
        return parseSubtitles(body, manifest)
    }

    private suspend fun getJson(manifest: AddonManifest, url: String, timeoutMs: Long): JsonObject {
        val providerId = "addon:${manifest.manifestUrl}"
        val res = try {
            http.get(url, timeoutMs = timeoutMs)
        } catch (t: Throwable) {
            throw ProviderException(providerId, "Request failed: ${t.message ?: t.javaClass.simpleName}", t)
        }
        if (!res.isSuccessful) throw ProviderException(providerId, "HTTP ${res.code} from ${manifest.name}")
        if (res.body.isBlank()) throw ProviderException(providerId, "Empty response from ${manifest.name}")
        return try {
            AyzalJson.parseToJsonElement(res.body) as? JsonObject
                ?: throw ProviderException(providerId, "Response from ${manifest.name} is not a JSON object")
        } catch (t: ProviderException) {
            throw t
        } catch (t: Throwable) {
            throw ProviderException(providerId, "Invalid JSON from ${manifest.name}", t)
        }
    }

    companion object {
        /* ------------------------------- response parsing ------------------------------- */

        fun parseCatalogItems(root: JsonObject, manifest: AddonManifest? = null): List<AddonCatalogItem> {
            val metas = root["metas"] as? JsonArray ?: return emptyList()
            return metas.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val id = o.str("id") ?: return@mapNotNull null
                val type = o.str("type") ?: return@mapNotNull null
                val name = o.str("name") ?: return@mapNotNull null
                AddonCatalogItem(
                    id = id,
                    type = type,
                    name = name,
                    poster = resolveUrl(o.str("poster"), manifest),
                    posterShape = o.str("posterShape"),
                    background = resolveUrl(o.str("background"), manifest),
                    logo = resolveUrl(o.str("logo"), manifest),
                    description = o.str("description"),
                    releaseInfo = o.str("releaseInfo"),
                    genres = o.stringList("genres"),
                    runtime = o.str("runtime"),
                    imdbRating = o.rawStr("imdbRating"),
                    landscapePoster = resolveUrl(o.str("landscapePoster"), manifest),
                    raw = o,
                )
            }
        }

        fun parseMeta(root: JsonObject, manifest: AddonManifest? = null): AddonMeta? {
            val m = root["meta"] as? JsonObject ?: return null
            return parseMetaObject(m, manifest)
        }

        fun parseMetaObject(m: JsonObject, manifest: AddonManifest? = null): AddonMeta? {
            val id = m.str("id") ?: return null
            val type = m.str("type") ?: return null
            val name = m.str("name") ?: return null

            val videos = m.objList("videos").mapNotNull { v ->
                val vid = v.str("id") ?: return@mapNotNull null
                val vtitle = v.str("title") ?: vid
                val season = v.int("season") ?: 0
                val episode = v.int("episode") ?: 0
                AddonVideo(
                    id = vid,
                    title = vtitle,
                    season = season,
                    episode = episode,
                    released = v.str("released"),
                    thumbnail = resolveUrl(v.str("thumbnail"), manifest),
                    overview = v.str("overview"),
                    runtime = v.str("runtime"),
                    available = v.bool("available") != false,
                    rating = v.dbl("rating"),
                    seasonPoster = resolveUrl(v.str("seasonPoster"), manifest),
                    streams = parseStreamArray(v["streams"] as? JsonArray, manifest),
                )
            }

            val hints = m.obj("behaviorHints")
            val appExtras = m.obj("app_extras")
            val links = m.objList("links").mapNotNull { l ->
                val n = l.str("name") ?: return@mapNotNull null
                val c = l.str("category") ?: return@mapNotNull null
                val u = l.str("url") ?: return@mapNotNull null
                AddonLink(n, c, u)
            }
            val trailers = m.objList("trailers").mapNotNull { t ->
                val s = t.str("source") ?: return@mapNotNull null
                AddonTrailer(s, t.str("type"))
            }

            return AddonMeta(
                id = id,
                type = type,
                name = name,
                poster = resolveUrl(m.str("poster"), manifest),
                background = resolveUrl(m.str("background"), manifest),
                logo = resolveUrl(m.str("logo"), manifest),
                description = m.str("description"),
                releaseInfo = m.str("releaseInfo"),
                released = m.str("released"),
                runtime = m.str("runtime"),
                genres = m.stringList("genres"),
                imdbRating = m.rawStr("imdbRating"),
                cast = m.stringList("cast"),
                director = m.stringList("director"),
                writer = m.stringList("writer"),
                country = m.str("country"),
                language = m.str("language"),
                status = m.str("status"),
                links = links,
                trailers = trailers,
                defaultVideoId = hints?.str("defaultVideoId"),
                videos = videos,
                landscapePoster = resolveUrl(m.str("landscapePoster") ?: appExtras?.str("landscapePoster"), manifest),
                certification = appExtras?.str("certification") ?: appExtras?.obj("certification")?.str("rating"),
                appCast = parseCredits(appExtras?.get("cast"), manifest),
                appDirectors = parseCredits(appExtras?.get("directors"), manifest),
                appWriters = parseCredits(appExtras?.get("writers"), manifest),
                seasonPosters = parseSeasonPosters(appExtras?.get("seasonPosters"), manifest),
            )
        }

        private fun parseCredits(el: kotlinx.serialization.json.JsonElement?, manifest: AddonManifest?): List<AddonCredit> {
            val arr = el as? JsonArray ?: return emptyList()
            return arr.mapNotNull { e ->
                val o = e as? JsonObject ?: return@mapNotNull null
                val n = o.str("name") ?: return@mapNotNull null
                AddonCredit(n, o.str("character"), resolveUrl(o.str("photo"), manifest))
            }
        }

        private fun parseSeasonPosters(el: kotlinx.serialization.json.JsonElement?, manifest: AddonManifest?): Map<String, String> {
            val out = linkedMapOf<String, String>()
            when (el) {
                is JsonObject -> {
                    for ((k, v) in el) {
                        val s = (v as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content
                        if (!s.isNullOrBlank()) out[k] = resolveUrl(s, manifest) ?: s
                    }
                }
                is JsonArray -> {
                    for (e in el) {
                        val o = e as? JsonObject ?: continue
                        val season = o.rawStr("season") ?: continue
                        val url = resolveUrl(o.str("poster") ?: o.str("url"), manifest) ?: continue
                        out[season] = url
                    }
                }
                else -> {}
            }
            return out
        }

        fun parseStreams(root: JsonObject, manifest: AddonManifest? = null): List<AddonStream> =
            parseStreamArray(root["streams"] as? JsonArray, manifest)

        fun parseStreamArray(arr: JsonArray?, manifest: AddonManifest? = null): List<AddonStream> {
            if (arr == null) return emptyList()
            return arr.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                parseStreamObject(o, manifest)
            }
        }

        fun parseStreamObject(o: JsonObject, manifest: AddonManifest? = null): AddonStream? {
            val url = o.str("url")
            val externalUrl = o.str("externalUrl")
            val ytId = o.str("ytId")
            val infoHash = o.str("infoHash")
            if (url == null && externalUrl == null && ytId == null && infoHash == null) return null
            val hints = o.obj("behaviorHints")
            val proxy = hints?.obj("proxyHeaders")
            val subs = parseSubtitleArray(o["subtitles"] as? JsonArray, manifest)
            return AddonStream(
                url = resolveUrl(url, manifest),
                externalUrl = externalUrl,
                ytId = ytId,
                infoHash = infoHash,
                fileIdx = o.int("fileIdx"),
                sources = o.stringList("sources"),
                name = o.str("name"),
                title = o.str("title"),
                description = o.str("description"),
                subtitles = subs,
                bingeGroup = hints?.str("bingeGroup"),
                requestHeaders = proxy?.stringMap("request").orEmpty(),
                responseHeaders = proxy?.stringMap("response").orEmpty(),
                filename = hints?.str("filename"),
                videoSize = hints?.long("videoSize"),
                videoHash = hints?.str("videoHash"),
                notWebReady = hints?.bool("notWebReady") == true,
            )
        }

        fun parseSubtitles(root: JsonObject, manifest: AddonManifest? = null): List<AddonSubtitle> =
            parseSubtitleArray(root["subtitles"] as? JsonArray, manifest)

        fun parseSubtitleArray(arr: JsonArray?, manifest: AddonManifest? = null): List<AddonSubtitle> {
            if (arr == null) return emptyList()
            return arr.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val url = resolveUrl(o.str("url"), manifest) ?: return@mapNotNull null
                AddonSubtitle(
                    url = url,
                    lang = o.str("lang") ?: o.str("language") ?: "und",
                    id = o.str("id"),
                    label = o.str("label") ?: o.str("name"),
                    headers = o.stringMap("headers"),
                )
            }
        }

        private fun resolveUrl(value: String?, manifest: AddonManifest?): String? {
            if (value.isNullOrBlank()) return null
            if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("data:")) return value
            if (value.startsWith("//")) return "https:$value"
            val base = manifest?.manifestUrl ?: return value
            return try {
                // Relative paths resolve against the add-on base path (treated as a directory).
                val root = java.net.URL(AddonUrls.baseUrl(base).trimEnd('/') + "/")
                java.net.URL(root, value).toString()
            } catch (_: Throwable) {
                value
            }
        }
    }
}
