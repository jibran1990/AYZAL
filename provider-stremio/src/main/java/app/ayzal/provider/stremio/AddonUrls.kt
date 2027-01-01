package app.ayzal.provider.stremio

import java.net.URLEncoder

/**
 * URL construction for the add-on protocol. Shared by the Stremio and Nuvio adapters.
 *
 * Rules (from nuvio.tv/docs/addon-protocol and the Stremio SDK):
 *  - base URL = manifest URL without `/manifest.json` and without its query string;
 *  - the manifest URL query string is appended to every resource request;
 *  - path segments are URL-encoded (`:` -> `%3A`);
 *  - extras are joined with `&` as `key=value` in one path segment, values URL-encoded (%20 for spaces).
 */
object AddonUrls {
    const val MANIFEST_SUFFIX = "/manifest.json"

    fun baseUrl(manifestUrl: String): String {
        val noFragment = manifestUrl.trim().substringBefore("#")
        val noQuery = noFragment.substringBefore("?")
        val idx = noQuery.lastIndexOf(MANIFEST_SUFFIX)
        return if (idx >= 0) noQuery.substring(0, idx) else noQuery.trimEnd('/')
    }

    fun query(manifestUrl: String): String? {
        val noFragment = manifestUrl.trim().substringBefore("#")
        val q = noFragment.substringAfter("?", "")
        return q.takeIf { it.isNotEmpty() }
    }

    fun encodeSegment(raw: String): String = URLEncoder.encode(raw, "UTF-8").replace("+", "%20")

    fun encodeExtraValue(raw: String): String = URLEncoder.encode(raw, "UTF-8").replace("+", "%20")

    fun extrasSegment(extras: Map<String, String>): String =
        extras.entries.joinToString("&") { "${it.key}=${encodeExtraValue(it.value)}" }

    private fun appendQuery(url: String, manifestUrl: String): String {
        val q = query(manifestUrl) ?: return url
        return if (url.contains("?")) "$url&$q" else "$url?$q"
    }

    private fun resourceUrl(manifestUrl: String, path: String): String =
        appendQuery(baseUrl(manifestUrl) + path, manifestUrl)

    fun manifestUrlFor(base: String): String {
        val trimmed = base.trim().trimEnd('/')
        return if (trimmed.endsWith(MANIFEST_SUFFIX)) trimmed else "$trimmed$MANIFEST_SUFFIX"
    }

    /** Normalises user input ("example.com/config", "https://x/manifest.json?k=v") into a manifest URL. */
    fun normalizeManifestUrl(input: String): String {
        var t = input.trim()
        if (t.isEmpty()) return t
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "https://$t"
        val qIdx = t.indexOf('?')
        val path = if (qIdx >= 0) t.substring(0, qIdx) else t
        val query = if (qIdx >= 0) t.substring(qIdx) else ""
        val normalizedPath = if (path.endsWith(MANIFEST_SUFFIX)) path else path.trimEnd('/') + MANIFEST_SUFFIX
        return normalizedPath + query
    }

    fun catalogUrl(manifestUrl: String, type: String, id: String, extras: Map<String, String> = emptyMap()): String {
        val base = "/catalog/${encodeSegment(type)}/${encodeSegment(id)}"
        val suffix = if (extras.isEmpty()) "" else "/${extrasSegment(extras)}"
        return resourceUrl(manifestUrl, "$base$suffix.json")
    }

    fun metaUrl(manifestUrl: String, type: String, id: String): String =
        resourceUrl(manifestUrl, "/meta/${encodeSegment(type)}/${encodeSegment(id)}.json")

    fun streamUrl(manifestUrl: String, type: String, id: String): String =
        resourceUrl(manifestUrl, "/stream/${encodeSegment(type)}/${encodeSegment(id)}.json")

    fun subtitlesUrl(
        manifestUrl: String,
        type: String,
        id: String,
        videoHash: String? = null,
        videoSize: Long? = null,
        filename: String? = null,
    ): String {
        val base = "/subtitles/${encodeSegment(type)}/${encodeSegment(id)}"
        val suffix = if (videoHash != null && videoSize != null && !filename.isNullOrBlank()) {
            "/${encodeSegment(videoHash)}/${videoSize}/${encodeSegment(filename)}"
        } else {
            ""
        }
        return resourceUrl(manifestUrl, "$base$suffix.json")
    }

    fun configureUrl(manifestUrl: String): String = baseUrl(manifestUrl) + "/configure"
}
