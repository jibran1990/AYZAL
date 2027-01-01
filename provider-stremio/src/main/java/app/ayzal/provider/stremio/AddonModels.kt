package app.ayzal.provider.stremio

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/* ---------------------------------------------------------------------------------------------
 * Add-on protocol models (shared by Stremio and Nuvio).
 * ------------------------------------------------------------------------------------------- */

enum class AddonResourceName(val key: String) {
    CATALOG("catalog"), META("meta"), STREAM("stream"), SUBTITLES("subtitles"),
    PLAYER("player"), LIBRARY("library"), OTHER("other");

    companion object {
        fun from(raw: String): AddonResourceName = entries.firstOrNull { it.key == raw.lowercase() } ?: OTHER
    }
}

data class AddonExtra(
    val name: String,
    val isRequired: Boolean = false,
    val options: List<String> = emptyList(),
    val optionsLimit: Int? = null,
    val defaultValue: String? = null,
)

data class AddonCatalogDef(
    val type: String,
    val id: String,
    val name: String,
    val extra: List<AddonExtra> = emptyList(),
    /** Nuvio extension. */
    val pageSize: Int? = null,
    /** Nuvio extension. */
    val showInHome: Boolean? = null,
    val extraRequired: List<String> = emptyList(),
    val extraSupported: List<String> = emptyList(),
) {
    val allExtraNames: Set<String>
        get() = (extra.map { it.name } + extraRequired + extraSupported).toSet()

    val requiredExtraNames: Set<String>
        get() = (extra.filter { it.isRequired }.map { it.name } + extraRequired).toSet()

    val supportsSearch: Boolean get() = "search" in allExtraNames
    val supportsSkip: Boolean get() = "skip" in allExtraNames

    /** Catalogs that can show on Home: no required extras (Nuvio rule). */
    val eligibleForHome: Boolean get() = requiredExtraNames.isEmpty() && showInHome != false

    /** Catalogs Search may query: support `search` and require nothing else (Nuvio rule). */
    val eligibleForSearch: Boolean get() = supportsSearch && requiredExtraNames.all { it == "search" }
}

data class AddonResourceDef(
    val name: String,
    val types: List<String>,
    val idPrefixes: List<String>?,
)

data class AddonBehaviorHints(
    val configurable: Boolean = false,
    val configurationRequired: Boolean = false,
    val adult: Boolean = false,
    val p2p: Boolean = false,
)

data class AddonManifest(
    val id: String,
    val name: String,
    val description: String = "",
    val version: String,
    val logo: String? = null,
    val types: List<String> = emptyList(),
    val idPrefixes: List<String> = emptyList(),
    val resources: List<AddonResourceDef> = emptyList(),
    val catalogs: List<AddonCatalogDef> = emptyList(),
    val behaviorHints: AddonBehaviorHints = AddonBehaviorHints(),
    val manifestUrl: String,
    val raw: JsonObject,
) {
    val baseUrl: String get() = AddonUrls.baseUrl(manifestUrl)
    val manifestQuery: String? get() = AddonUrls.query(manifestUrl)

    fun resource(name: AddonResourceName): AddonResourceDef? =
        resources.firstOrNull { it.name == name.key }

    fun hasResource(name: AddonResourceName): Boolean = resource(name) != null
}

/* --------------------------------- response DTOs ------------------------------------------- */

data class AddonCatalogItem(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val posterShape: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val genres: List<String> = emptyList(),
    val runtime: String? = null,
    val imdbRating: String? = null,
    /* Nuvio extensions */
    val landscapePoster: String? = null,
    val raw: JsonObject = JsonObject(emptyMap()),
)

data class AddonCredit(
    val name: String,
    val character: String? = null,
    val photo: String? = null,
)

data class AddonLink(val name: String, val category: String, val url: String)
data class AddonTrailer(val source: String, val type: String? = null)

data class AddonVideo(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val released: String? = null,
    val thumbnail: String? = null,
    val overview: String? = null,
    val runtime: String? = null,
    val available: Boolean = true,
    val rating: Double? = null,
    val seasonPoster: String? = null,
    val streams: List<AddonStream> = emptyList(),
)

data class AddonMeta(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val released: String? = null,
    val runtime: String? = null,
    val genres: List<String> = emptyList(),
    val imdbRating: String? = null,
    val cast: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val writer: List<String> = emptyList(),
    val country: String? = null,
    val language: String? = null,
    val status: String? = null,
    val links: List<AddonLink> = emptyList(),
    val trailers: List<AddonTrailer> = emptyList(),
    val defaultVideoId: String? = null,
    val videos: List<AddonVideo> = emptyList(),
    /* Nuvio extensions */
    val landscapePoster: String? = null,
    val certification: String? = null,
    val appCast: List<AddonCredit> = emptyList(),
    val appDirectors: List<AddonCredit> = emptyList(),
    val appWriters: List<AddonCredit> = emptyList(),
    val seasonPosters: Map<String, String> = emptyMap(),
)

data class AddonSubtitle(
    val url: String,
    val lang: String,
    val id: String? = null,
    val label: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

data class AddonStream(
    val url: String? = null,
    val externalUrl: String? = null,
    val ytId: String? = null,
    val infoHash: String? = null,
    val fileIdx: Int? = null,
    val sources: List<String> = emptyList(),
    val name: String? = null,
    val title: String? = null,
    val description: String? = null,
    val subtitles: List<AddonSubtitle> = emptyList(),
    val bingeGroup: String? = null,
    val requestHeaders: Map<String, String> = emptyMap(),
    val responseHeaders: Map<String, String> = emptyMap(),
    val filename: String? = null,
    val videoSize: Long? = null,
    val videoHash: String? = null,
    val notWebReady: Boolean = false,
)

/* --------------------------------- JSON helpers -------------------------------------------- */

internal fun JsonElement?.obj(): JsonObject? = this as? JsonObject
internal fun JsonElement?.arr(): JsonArray? = this as? JsonArray

internal fun JsonObject.str(key: String): String? {
    val el = this[key] ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.takeIf { it.isString || it.booleanOrNull == null }?.contentOrNull?.takeIf { it.isNotBlank() }
}

internal fun JsonObject.rawStr(key: String): String? {
    val el = this[key] ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.contentOrNull
}

internal fun JsonObject.int(key: String): Int? = rawStr(key)?.trim()?.toIntOrNull()
internal fun JsonObject.long(key: String): Long? = rawStr(key)?.trim()?.toLongOrNull()
internal fun JsonObject.dbl(key: String): Double? = rawStr(key)?.trim()?.toDoubleOrNull()
internal fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull

internal fun JsonObject.stringList(key: String): List<String> {
    val arr = this[key]?.arr() ?: return emptyList()
    return arr.mapNotNull { el ->
        when (el) {
            is JsonPrimitive -> el.contentOrNull?.takeIf { it.isNotBlank() }
            is JsonObject -> el.str("name")
            else -> null
        }
    }
}

internal fun JsonObject.objList(key: String): List<JsonObject> {
    val arr = this[key]?.arr() ?: return emptyList()
    return arr.mapNotNull { it as? JsonObject }
}

internal fun JsonObject.stringMap(key: String): Map<String, String> {
    val o = this[key]?.obj() ?: return emptyMap()
    return o.mapNotNull { (k, v) ->
        val s = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
        k to s
    }.toMap()
}

internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
