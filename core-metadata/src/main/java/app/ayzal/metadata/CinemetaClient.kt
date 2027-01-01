package app.ayzal.metadata

import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.network.AyzalHttp
import app.ayzal.network.AyzalJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

data class CinemetaInfo(
    val imdbId: String,
    val type: String,
    val title: String,
    val year: Int?,
    val poster: String? = null,
    val background: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val episodes: List<UnifiedEpisode> = emptyList(),
)

/**
 * Public Cinemeta (Stremio's open metadata service) lookup. Used to:
 *  - map IMDb ids to titles/years so CloudStream providers can be searched;
 *  - supply episode lists and artwork when an add-on returns sparse metadata.
 */
class CinemetaClient(private val http: AyzalHttp) {
    private data class Entry(val at: Long, val value: CinemetaInfo?)

    private val cache = java.util.concurrent.ConcurrentHashMap<String, Entry>()

    suspend fun lookup(type: String, imdbId: String): CinemetaInfo? {
        val key = "$type:$imdbId"
        val now = System.currentTimeMillis()
        cache[key]?.let { if (now - it.at < 6 * 3600_000L) return it.value }
        val value = try {
            val res = http.get("https://v3-cinemeta.strem.io/meta/$type/$imdbId.json", timeoutMs = 8_000)
            if (!res.isSuccessful) null else parse(res.body, type, imdbId)
        } catch (_: Throwable) {
            null
        }
        if (cache.size > 200) cache.clear()
        cache[key] = Entry(now, value)
        return value
    }

    fun parse(body: String, type: String, imdbId: String): CinemetaInfo? {
        val root = runCatching { AyzalJson.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val meta = root["meta"] as? JsonObject ?: return null
        return fromMeta(meta, type, imdbId)
    }

    fun fromMeta(meta: JsonObject, type: String, imdbId: String): CinemetaInfo? {
        val title = meta.str("name") ?: return null
        val yearText = meta.str("year") ?: meta.str("releaseInfo")
        val year = Regex("""\b(19|20)\d{2}\b""").find(yearText.orEmpty())?.value?.toIntOrNull()
        val genres = (meta["genres"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
        val videos = (meta["videos"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        val episodes = videos.mapNotNull { v ->
            val id = v.str("id") ?: return@mapNotNull null
            val season = v.str("season")?.toIntOrNull() ?: 0
            val ep = v.str("episode")?.toIntOrNull() ?: 0
            if (season <= 0 && ep <= 0) return@mapNotNull null
            UnifiedEpisode(
                id = id,
                title = v.str("title") ?: v.str("name") ?: "Episode $ep",
                season = season,
                episode = ep,
                overview = v.str("overview") ?: v.str("description"),
                thumbnail = v.str("thumbnail"),
                released = v.str("released")?.take(10),
                rating = v.str("rating")?.toDoubleOrNull(),
            )
        }.sortedWith(compareBy({ it.season }, { it.episode }))
        return CinemetaInfo(
            imdbId = imdbId,
            type = type,
            title = title,
            year = year,
            poster = meta.str("poster"),
            background = meta.str("background") ?: meta.str("poster"),
            description = meta.str("description"),
            genres = genres,
            episodes = episodes,
        )
    }
}

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
