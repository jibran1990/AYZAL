package app.ayzal.provider.stremio

import app.ayzal.network.AyzalJson
import app.ayzal.provider.api.ProviderCapability
import kotlinx.serialization.json.JsonObject

class AddonManifestException(message: String) : Exception(message)

/** Parses and validates add-on manifests. Tolerant of unknown fields; strict on required ones. */
object AddonManifestParser {

    fun parse(manifestUrl: String, payload: String): AddonManifest {
        val root = try {
            AyzalJson.parseToJsonElement(payload) as? JsonObject
        } catch (t: Throwable) {
            throw AddonManifestException("Manifest is not valid JSON")
        } ?: throw AddonManifestException("Manifest is not a JSON object")
        return parse(manifestUrl, root)
    }

    fun parse(manifestUrl: String, root: JsonObject): AddonManifest {
        val id = root.str("id") ?: throw AddonManifestException("Manifest is missing 'id'")
        val name = root.str("name") ?: throw AddonManifestException("Manifest is missing 'name'")
        val version = root.str("version") ?: throw AddonManifestException("Manifest is missing 'version'")

        val defaultTypes = root.stringList("types")
        val defaultPrefixes = root.stringList("idPrefixes")

        val resources = (root["resources"]?.arr() ?: kotlinx.serialization.json.JsonArray(emptyList()))
            .mapNotNull { el ->
                when (el) {
                    is kotlinx.serialization.json.JsonPrimitive -> {
                        val n = el.contentOrNullString() ?: return@mapNotNull null
                        AddonResourceDef(n, defaultTypes, null)
                    }
                    is JsonObject -> {
                        val n = el.str("name") ?: return@mapNotNull null
                        AddonResourceDef(
                            name = n,
                            types = el.stringList("types").ifEmpty { defaultTypes },
                            idPrefixes = if (el.containsKey("idPrefixes")) el.stringList("idPrefixes") else null,
                        )
                    }
                    else -> null
                }
            }

        val catalogs = root.objList("catalogs").mapNotNull { c ->
            val type = c.str("type") ?: return@mapNotNull null
            val cid = c.str("id") ?: return@mapNotNull null
            val cname = c.str("name") ?: cid
            val extra = (c["extra"]?.arr() ?: kotlinx.serialization.json.JsonArray(emptyList())).mapNotNull { e ->
                when (e) {
                    is JsonObject -> {
                        val en = e.str("name") ?: return@mapNotNull null
                        AddonExtra(
                            name = en,
                            isRequired = e.bool("isRequired") == true,
                            options = e.stringList("options"),
                            optionsLimit = e.int("optionsLimit"),
                            defaultValue = e.rawStr("default"),
                        )
                    }
                    is kotlinx.serialization.json.JsonPrimitive -> {
                        val en = e.contentOrNullString() ?: return@mapNotNull null
                        AddonExtra(name = en)
                    }
                    else -> null
                }
            }
            AddonCatalogDef(
                type = type,
                id = cid,
                name = cname,
                extra = extra,
                pageSize = c.int("pageSize"),
                showInHome = c.bool("showInHome"),
                extraRequired = c.stringList("extraRequired"),
                extraSupported = c.stringList("extraSupported"),
            )
        }

        val hintsObj = root.obj("behaviorHints")
        val hints = AddonBehaviorHints(
            configurable = hintsObj?.bool("configurable") == true,
            configurationRequired = hintsObj?.bool("configurationRequired") == true,
            adult = hintsObj?.bool("adult") == true,
            p2p = hintsObj?.bool("p2p") == true,
        )

        val logo = root.str("logo")?.let { resolveRelative(it, manifestUrl) }

        return AddonManifest(
            id = id,
            name = name,
            description = root.str("description").orEmpty(),
            version = version,
            logo = logo,
            types = defaultTypes,
            idPrefixes = defaultPrefixes,
            resources = resources,
            catalogs = catalogs,
            behaviorHints = hints,
            manifestUrl = manifestUrl,
            raw = root,
        )
    }

    /** Non-fatal issues worth showing during installation. */
    fun validationWarnings(root: JsonObject): List<String> {
        val warnings = mutableListOf<String>()
        if (root["types"]?.arr() == null) warnings.add("Missing 'types' — resource type matching falls back to empty")
        if (root["resources"]?.arr() == null) warnings.add("Missing 'resources' — add-on will not be queried")
        if (root["catalogs"]?.arr() == null) warnings.add("Missing 'catalogs' — no home rows from this add-on")
        if (root["description"] == null) warnings.add("No description provided")
        if (root["logo"] == null) warnings.add("No logo provided")
        return warnings
    }

    fun capabilities(manifest: AddonManifest): Set<ProviderCapability> {
        val caps = linkedSetOf<ProviderCapability>()
        if (manifest.catalogs.isNotEmpty()) {
            caps += ProviderCapability.CATALOG
            if (manifest.catalogs.any { it.eligibleForHome }) caps += ProviderCapability.HOME
            if (manifest.catalogs.any { it.eligibleForSearch }) caps += ProviderCapability.SEARCH
        }
        if (manifest.hasResource(AddonResourceName.META)) caps += ProviderCapability.META
        if (manifest.hasResource(AddonResourceName.STREAM)) caps += ProviderCapability.STREAM
        if (manifest.hasResource(AddonResourceName.SUBTITLES)) caps += ProviderCapability.SUBTITLES
        if (manifest.hasResource(AddonResourceName.PLAYER)) caps += ProviderCapability.TRACKING
        if (manifest.hasResource(AddonResourceName.LIBRARY)) caps += ProviderCapability.LIBRARY
        if (manifest.behaviorHints.p2p) caps += ProviderCapability.P2P
        if (manifest.behaviorHints.configurable || manifest.behaviorHints.configurationRequired) {
            caps += ProviderCapability.CONFIG
        }
        return caps
    }

    /** Limits AYZAL cannot implement, reported to the user instead of being silently dropped. */
    fun limitations(manifest: AddonManifest): List<String> {
        val out = mutableListOf<String>()
        if (manifest.hasResource(AddonResourceName.PLAYER)) {
            out += "Declares the Nuvio 'player' tracking resource; AYZAL does not send playback tracking events"
        }
        if (manifest.hasResource(AddonResourceName.LIBRARY)) {
            out += "Declares the Nuvio 'library' tracking resource; AYZAL does not send library events"
        }
        if (manifest.behaviorHints.p2p) {
            out += "P2P add-on: magnet/torrent streams are listed but cannot be played yet (no torrent engine in v1)"
        }
        return out
    }

    private fun resolveRelative(value: String, manifestUrl: String): String = when {
        value.startsWith("http://") || value.startsWith("https://") || value.startsWith("data:") -> value
        value.startsWith("//") -> "https:$value"
        else -> try {
            // Relative paths resolve against the add-on base path (treated as a directory).
            val base = java.net.URL(AddonUrls.baseUrl(manifestUrl).trimEnd('/') + "/")
            java.net.URL(base, value).toString()
        } catch (_: Throwable) {
            value
        }
    }
}

private fun kotlinx.serialization.json.JsonPrimitive.contentOrNullString(): String? =
    if (isString) content.takeIf { it.isNotBlank() } else null

/** Resource matching exactly as specified by the add-on protocol. */
object AddonMatcher {
    fun matches(manifest: AddonManifest, resource: AddonResourceName, type: String, id: String): Boolean {
        val def = manifest.resource(resource) ?: return false
        if (def.types.isNotEmpty() && type !in def.types) return false
        val prefixes = def.idPrefixes ?: manifest.idPrefixes
        if (prefixes.isEmpty()) return true
        return prefixes.any { id.startsWith(it) }
    }
}
