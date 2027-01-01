package app.ayzal.metadata

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedCredit
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.network.AyzalHttp
import app.ayzal.network.AyzalJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

data class TmdbDetails(
    val tmdbId: String,
    val title: String,
    val overview: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseYear: Int? = null,
    val runtimeMinutes: Int? = null,
    val genres: List<String> = emptyList(),
    val certification: String? = null,
    val rating: Double? = null,
    val cast: List<UnifiedCredit> = emptyList(),
    val directors: List<String> = emptyList(),
    val writers: List<String> = emptyList(),
    val recommendations: List<UnifiedMedia> = emptyList(),
) {
    fun posterUrl(): String? = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }
    fun backdropUrl(): String? = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" }
}

/**
 * Optional TMDB v3 enrichment. Disabled when no API key is configured. The key is supplied at
 * build time (GitHub secret) and never logged, hard-coded or stored in preferences.
 */
class TmdbClient(
    private val http: AyzalHttp,
    private val apiKey: String?,
    private val baseUrl: String = "https://api.themoviedb.org/3",
) {
    val enabled: Boolean get() = !apiKey.isNullOrBlank()

    private val cache = java.util.concurrent.ConcurrentHashMap<String, TmdbDetails?>()

    suspend fun enricher(): TmdbEnricher = TmdbEnricher()

    inner class TmdbEnricher {
        /** Finds TMDB details via IMDb (preferred), TMDB id or title search. */
        suspend fun lookup(media: UnifiedMedia, mediaType: MediaType): TmdbDetails? {
            if (!enabled) return null
            val cacheKey = "${mediaType.key}:${media.dedupeKey}"
            if (cache.containsKey(cacheKey)) return cache[cacheKey]
            val isSeries = mediaType == MediaType.SERIES
            val result = runCatching {
                val find = when {
                    media.tmdbId != null -> getDetails(media.tmdbId!!, isSeries)
                    media.imdbId != null -> findByExternalId(media.imdbId!!, "imdb_id", isSeries)
                    else -> search(media.title, media.releaseYear, isSeries)
                }
                find
            }.getOrNull()
            if (cache.size > 100) cache.clear()
            cache[cacheKey] = result
            return result
        }
    }

    private suspend fun api(path: String, params: Map<String, String> = emptyMap()): JsonObject? {
        val key = apiKey ?: return null
        val query = (params + ("api_key" to key)).entries.joinToString("&") {
            "${it.key}=${java.net.URLEncoder.encode(it.value, "UTF-8")}"
        }
        val res = http.get("$baseUrl$path?$query", timeoutMs = 10_000)
        if (!res.isSuccessful) return null
        return runCatching { AyzalJson.parseToJsonElement(res.body).jsonObject }.getOrNull()
    }

    private suspend fun findByExternalId(externalId: String, source: String, isSeries: Boolean): TmdbDetails? {
        val found = api("/find/$externalId", mapOf("external_source" to source)) ?: return null
        val listKey = if (isSeries) "tv_results" else "movie_results"
        val first = (found[listKey] as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
        val id = first.str("id") ?: return null
        return getDetails(id, isSeries)
    }

    private suspend fun search(title: String, year: Int?, isSeries: Boolean): TmdbDetails? {
        val params = mutableMapOf("query" to title)
        if (year != null) {
            params[if (isSeries) "first_air_date_year" else "primary_release_year"] = year.toString()
        }
        val res = api(if (isSeries) "/search/tv" else "/search/movie", params) ?: return null
        val first = (res["results"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
        val id = first.str("id") ?: return null
        return getDetails(id, isSeries)
    }

    private suspend fun getDetails(id: String, isSeries: Boolean): TmdbDetails? {
        val details = api(
            "/${if (isSeries) "tv" else "movie"}/$id",
            mapOf("append_to_response" to "credits,recommendations,release_dates,content_ratings"),
        ) ?: return null
        return parseDetails(details, isSeries)
    }

    fun parseDetails(o: JsonObject, isSeries: Boolean): TmdbDetails? {
        val id = o.str("id") ?: return null
        val title = o.str("title") ?: o.str("name") ?: return null
        val date = o.str("release_date") ?: o.str("first_air_date")
        val credits = o["credits"] as? JsonObject
        val cast = (credits?.get("cast") as? JsonArray).orEmptyObjects().take(12).mapNotNull { c ->
            val n = c.str("name") ?: return@mapNotNull null
            UnifiedCredit(n, c.str("character"), c.str("profile_path")?.let { "https://image.tmdb.org/t/p/w185$it" })
        }
        val crew = (credits?.get("crew") as? JsonArray).orEmptyObjects()
        val directors = crew.filter { it.str("job") == "Director" }.mapNotNull { it.str("name") }.distinct()
        val writers = crew.filter {
            val job = it.str("job")
            job == "Writer" || job == "Screenplay" || job == "Teleplay"
        }.mapNotNull { it.str("name") }.distinct()

        val certification = extractCertification(o, isSeries)
        val recommendations = (o["recommendations"] as? JsonObject)?.get("results").let { it as? JsonArray }
            .orEmptyObjects().mapNotNull { r ->
                val rid = r.str("id") ?: return@mapNotNull null
                val rtitle = r.str("title") ?: r.str("name") ?: return@mapNotNull null
                val rdate = r.str("release_date") ?: r.str("first_air_date")
                UnifiedMedia(
                    id = if (isSeries) "tmdb:$rid" else "tmdb:$rid",
                    title = rtitle,
                    poster = r.str("poster_path")?.let { "https://image.tmdb.org/t/p/w500$it" },
                    background = r.str("backdrop_path")?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    description = r.str("overview"),
                    releaseYear = rdate?.take(4)?.toIntOrNull(),
                    rating = (r["vote_average"] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull(),
                    genres = emptyList(),
                    mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                    providerId = "tmdb",
                    providerName = "TMDB",
                    ecosystem = Ecosystem.STREMIO,
                    externalIds = mapOf("tmdb" to rid),
                )
            }

        return TmdbDetails(
            tmdbId = id,
            title = title,
            overview = o.str("overview"),
            posterPath = o.str("poster_path"),
            backdropPath = o.str("backdrop_path"),
            releaseYear = date?.take(4)?.toIntOrNull(),
            runtimeMinutes = (o.long("runtime") ?: o.long("episode_run_time")?.toInt()?.toLong())?.toInt(),
            genres = (o["genres"] as? JsonArray).orEmptyObjects().mapNotNull { it.str("name") },
            certification = certification,
            rating = (o["vote_average"] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull(),
            cast = cast,
            directors = directors,
            writers = writers,
            recommendations = recommendations,
        )
    }

    /** Episode list for one season of a TMDB series; used when no provider supplies episodes. */
    suspend fun seasonEpisodes(tvId: String, seasonNumber: Int): List<app.ayzal.core.model.UnifiedEpisode> {
        if (!enabled) return emptyList()
        val season = api("/tv/$tvId/season/$seasonNumber") ?: return emptyList()
        val eps = (season["episodes"] as? JsonArray).orEmptyObjects()
        return eps.mapNotNull { e ->
            val num = (e["episode_number"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: return@mapNotNull null
            app.ayzal.core.model.UnifiedEpisode(
                id = "tmdb:$tvId:$seasonNumber:$num",
                title = e.str("name") ?: "Episode $num",
                season = seasonNumber,
                episode = num,
                overview = e.str("overview"),
                thumbnail = e.str("still_path")?.let { "https://image.tmdb.org/t/p/w500$it" },
                released = e.str("air_date"),
                runtime = (e["runtime"] as? JsonPrimitive)?.contentOrNull?.let { "$it min" },
            )
        }.sortedBy { it.episode }
    }

    private fun extractCertification(o: JsonObject, isSeries: Boolean): String? {
        if (isSeries) {
            val ratings = (o["content_ratings"] as? JsonObject)?.get("results") as? JsonArray ?: return null
            val list = ratings.orEmptyObjects()
            return (list.firstOrNull { it.str("iso_3166_1") == "US" } ?: list.firstOrNull())?.str("rating")
        }
        val dates = (o["release_dates"] as? JsonObject)?.get("results") as? JsonArray ?: return null
        val list = dates.orEmptyObjects()
        val us = list.firstOrNull { it.str("iso_3166_1") == "US" } ?: list.firstOrNull()
        val releases = us?.get("release_dates") as? JsonArray
        return releases.orEmptyObjects().firstNotNullOfOrNull { it.str("certification") }
    }
}

private fun JsonArray?.orEmptyObjects(): List<JsonObject> = this?.mapNotNull { it as? JsonObject }.orEmpty()

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonObject.long(key: String): Long? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.toLongOrNull()
