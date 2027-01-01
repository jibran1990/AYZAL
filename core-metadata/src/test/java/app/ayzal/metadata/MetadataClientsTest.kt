package app.ayzal.metadata

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.network.AyzalHttp
import app.ayzal.network.AyzalJson
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataClientsTest {

    private fun obj(json: String): JsonObject = AyzalJson.parseToJsonElement(json) as JsonObject

    /* ------------------------------------ Cinemeta ------------------------------------- */

    @Test
    fun cinemeta_parseSeriesWithEpisodes() {
        val client = CinemetaClient(AyzalHttp())
        val info = client.parse(
            """
            {"meta":{
              "id":"tt0903747","type":"series","name":"Breaking Bad","year":"2008–2013",
              "poster":"https://images.test/bb.jpg","background":"https://images.test/bb-bg.jpg",
              "description":"Chemistry teacher turns to crime.","genres":["Crime","Drama"],
              "videos":[
                {"id":"tt0903747:1:2","season":1,"episode":2,"title":"Cat's in the Bag...","overview":"Second",
                 "thumbnail":"https://images.test/e2.jpg","released":"2008-01-27T00:00:00.000Z","rating":"8.9"},
                {"id":"tt0903747:1:1","season":1,"episode":1,"name":"Pilot","description":"First",
                 "thumbnail":"https://images.test/e1.jpg","released":"2008-01-20T00:00:00.000Z","rating":9.0},
                {"id":"tt0903747:0:1","season":0,"episode":1,"name":"Special"},
                {"season":1,"episode":3,"name":"No id is dropped"}
              ]
            }}
            """.trimIndent(),
            "series",
            "tt0903747",
        )
        assertNotNull(info)
        info!!
        assertEquals("tt0903747", info.imdbId)
        assertEquals("Breaking Bad", info.title)
        assertEquals(2008, info.year)
        assertEquals("https://images.test/bb.jpg", info.poster)
        assertEquals("https://images.test/bb-bg.jpg", info.background)
        assertEquals(listOf("Crime", "Drama"), info.genres)
        assertEquals(3, info.episodes.size)
        // Sorted by season, then episode.
        assertEquals(listOf(0 to 1, 1 to 1, 1 to 2), info.episodes.take(3).map { it.season to it.episode })
        val pilot = info.episodes[1]
        assertEquals("tt0903747:1:1", pilot.id)
        assertEquals("Pilot", pilot.title)
        assertEquals("First", pilot.overview)
        assertEquals("2008-01-20", pilot.released)
        assertEquals(9.0, pilot.rating!!, 0.0001)
        val second = info.episodes[2]
        assertEquals("Cat's in the Bag...", second.title)
        assertEquals("Second", second.overview)
        assertEquals(8.9, second.rating!!, 0.0001)
        assertEquals("tt0903747:0:1", info.episodes[0].id)
    }

    @Test
    fun cinemeta_parseToleratesMissingOptionalFieldsAndBadPayloads() {
        val client = CinemetaClient(AyzalHttp())
        val minimal = client.parse("""{"meta":{"id":"tt1","type":"movie","name":"Minimal"}}""", "movie", "tt1")
        assertNotNull(minimal)
        minimal!!
        assertEquals("Minimal", minimal.title)
        assertNull(minimal.year)
        assertNull(minimal.poster)
        assertTrue(minimal.episodes.isEmpty())
        assertTrue(minimal.genres.isEmpty())

        assertNull(client.parse("not json", "movie", "tt1"))
        assertNull(client.parse("""{"meta":{"id":"tt1","type":"movie"}}""", "movie", "tt1"))
        assertNull(client.parse("{}", "movie", "tt1"))

        // Numeric year is accepted as well as releaseInfo strings.
        val numeric = client.parse("""{"meta":{"name":"Numeric","year":1999}}""", "movie", "tt2")
        assertEquals(1999, numeric?.year)
        val releaseInfo = client.parse("""{"meta":{"name":"Range","releaseInfo":"2010–2015"}}""", "series", "tt3")
        assertEquals(2010, releaseInfo?.year)
    }

    /* -------------------------------------- TMDB --------------------------------------- */

    @Test
    fun tmdb_disabledWithoutApiKey(): Unit = runBlocking {
        val client = TmdbClient(AyzalHttp(), apiKey = null)
        assertFalse(client.enabled)
        assertNull(client.enricher().lookup(UnifiedMedia(id = "tt1", title = "X", providerId = "p"), MediaType.MOVIE))
        assertTrue(client.seasonEpisodes("1396", 1).isEmpty())

        val blank = TmdbClient(AyzalHttp(), apiKey = "   ")
        assertFalse(blank.enabled)
    }

    @Test
    fun tmdb_parseMovieDetails() {
        val client = TmdbClient(AyzalHttp(), apiKey = "test-key")
        assertTrue(client.enabled)
        val details = client.parseDetails(
            obj(
                """
                {
                  "id": 27205, "title": "Inception", "overview": "Dreams within dreams.",
                  "poster_path": "/poster.jpg", "backdrop_path": "/backdrop.jpg", "release_date": "2010-07-16",
                  "runtime": 148, "genres": [{"id": 28, "name": "Action"}, {"id": 878, "name": "Science Fiction"}],
                  "vote_average": 8.364,
                  "credits": {
                    "cast": [
                      {"name": "Leonardo DiCaprio", "character": "Cobb", "profile_path": "/leo.jpg"},
                      {"name": "Joseph Gordon-Levitt", "character": "Arthur"}
                    ],
                    "crew": [
                      {"name": "Christopher Nolan", "job": "Director"},
                      {"name": "Christopher Nolan", "job": "Writer"},
                      {"name": "Jonathan Nolan", "job": "Screenplay"},
                      {"name": "Emma Thomas", "job": "Producer"}
                    ]
                  },
                  "recommendations": {"results": [
                    {"id": 157336, "title": "Interstellar", "poster_path": "/i.jpg", "backdrop_path": "/ibg.jpg",
                     "overview": "Space.", "release_date": "2014-11-05", "vote_average": 8.4}
                  ]},
                  "release_dates": {"results": [
                    {"iso_3166_1": "GB", "release_dates": [{"certification": "12A"}]},
                    {"iso_3166_1": "US", "release_dates": [{"certification": ""}, {"certification": "PG-13"}]}
                  ]}
                }
                """.trimIndent(),
            ),
            isSeries = false,
        )
        assertNotNull(details)
        details!!
        assertEquals("27205", details.tmdbId)
        assertEquals("Inception", details.title)
        assertEquals(2010, details.releaseYear)
        assertEquals(148, details.runtimeMinutes)
        assertEquals(listOf("Action", "Science Fiction"), details.genres)
        assertEquals("PG-13", details.certification)
        assertEquals(8.364, details.rating!!, 0.0001)
        assertEquals("https://image.tmdb.org/t/p/w500/poster.jpg", details.posterUrl())
        assertEquals("https://image.tmdb.org/t/p/w1280/backdrop.jpg", details.backdropUrl())

        assertEquals(2, details.cast.size)
        assertEquals("Leonardo DiCaprio", details.cast[0].name)
        assertEquals("Cobb", details.cast[0].character)
        assertEquals("https://image.tmdb.org/t/p/w185/leo.jpg", details.cast[0].photo)
        assertNull(details.cast[1].photo)
        assertEquals(listOf("Christopher Nolan"), details.directors)
        assertEquals(listOf("Christopher Nolan", "Jonathan Nolan"), details.writers)

        val rec = details.recommendations.single()
        assertEquals("tmdb:157336", rec.id)
        assertEquals("tmdb", rec.providerId)
        assertEquals("TMDB", rec.providerName)
        assertEquals("Interstellar", rec.title)
        assertEquals(2014, rec.releaseYear)
        assertEquals(8.4, rec.rating!!, 0.0001)
        assertEquals("https://image.tmdb.org/t/p/w500/i.jpg", rec.poster)
        assertEquals("https://image.tmdb.org/t/p/w1280/ibg.jpg", rec.background)
        assertEquals(MediaType.MOVIE, rec.mediaType)
        assertEquals(Ecosystem.STREMIO, rec.ecosystem)
        assertEquals(mapOf("tmdb" to "157336"), rec.externalIds)
    }

    @Test
    fun tmdb_parseSeriesDetailsPrefersUsCertification() {
        val client = TmdbClient(AyzalHttp(), apiKey = "test-key")
        val details = client.parseDetails(
            obj(
                """
                {
                  "id": 1396, "name": "Breaking Bad", "first_air_date": "2008-01-20",
                  "content_ratings": {"results": [
                    {"iso_3166_1": "GB", "rating": "18"},
                    {"iso_3166_1": "US", "rating": "TV-MA"}
                  ]},
                  "credits": {"crew": [{"name": "Vince Gilligan", "job": "Director"}]},
                  "recommendations": {"results": [
                    {"id": 60059, "name": "Better Call Saul", "first_air_date": "2015-02-08", "vote_average": 8.7}
                  ]}
                }
                """.trimIndent(),
            ),
            isSeries = true,
        )!!
        assertEquals("1396", details.tmdbId)
        assertEquals("Breaking Bad", details.title)
        assertEquals(2008, details.releaseYear)
        assertEquals("TV-MA", details.certification)
        assertEquals(listOf("Vince Gilligan"), details.directors)
        val rec = details.recommendations.single()
        assertEquals("tmdb:60059", rec.id)
        assertEquals("Better Call Saul", rec.title)
        assertEquals(MediaType.SERIES, rec.mediaType)
        assertEquals(2015, rec.releaseYear)
        assertEquals(8.7, rec.rating!!, 0.0001)
        assertNull(details.posterUrl())
        assertNull(details.backdropUrl())
    }

    @Test
    fun tmdb_parseDetailsReturnsNullWithoutIdOrTitle() {
        val client = TmdbClient(AyzalHttp(), apiKey = "test-key")
        assertNull(client.parseDetails(obj("""{"title":"No id"}"""), isSeries = false))
        assertNull(client.parseDetails(obj("""{"id": 1}"""), isSeries = false))
        assertNull(client.parseDetails(obj("""{"name":"No id"}"""), isSeries = true))
    }

    @Test
    fun tmdb_lookupByImdbAndSeasonEpisodesOverHttp(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val baseUrl = server.url("/3").toString().trimEnd('/')
            val client = TmdbClient(http, apiKey = "secret-key", baseUrl = baseUrl)
            val media = UnifiedMedia(
                id = "tt1375666",
                title = "Inception",
                mediaType = MediaType.MOVIE,
                providerId = "p",
                releaseYear = 2010,
            )

            // 1. /find by IMDb id
            server.enqueue(MockResponse().setBody("""{"movie_results":[{"id":27205,"title":"Inception"}]}"""))
            // 2. /movie/{id} details
            server.enqueue(MockResponse().setBody("""{"id":27205,"title":"Inception","release_date":"2010-07-16","vote_average":8.4}"""))
            val details = client.enricher().lookup(media, MediaType.MOVIE)
            assertNotNull(details)
            assertEquals("27205", details?.tmdbId)
            assertEquals("Inception", details?.title)
            val findRequest = server.takeRequest()
            assertEquals("secret-key", findRequest.requestUrl?.queryParameter("api_key"))
            assertEquals("imdb_id", findRequest.requestUrl?.queryParameter("external_source"))
            assertEquals("/3/find/tt1375666", findRequest.requestUrl?.encodedPath)
            val detailsRequest = server.takeRequest()
            assertEquals("/3/movie/27205", detailsRequest.requestUrl?.encodedPath)
            assertEquals("credits,recommendations,release_dates,content_ratings", detailsRequest.requestUrl?.queryParameter("append_to_response"))

            // Second lookup is served from the in-memory cache; no network call is made.
            val cached = client.enricher().lookup(media, MediaType.MOVIE)
            assertEquals("Inception", cached?.title)
            assertEquals(2, server.requestCount)

            // 3. Season episodes
            server.enqueue(
                MockResponse().setBody(
                    """
                    {"episodes":[
                      {"episode_number":2,"name":"Cat's in the Bag...","overview":"Second","still_path":"/s2.jpg","air_date":"2008-01-27","runtime":48},
                      {"episode_number":1,"name":"Pilot","overview":"First","still_path":"/s1.jpg","air_date":"2008-01-20","runtime":58}
                    ]}
                    """.trimIndent(),
                ),
            )
            val episodes = client.seasonEpisodes("1396", 1)
            val seasonRequest = server.takeRequest()
            assertEquals("/3/tv/1396/season/1", seasonRequest.requestUrl?.encodedPath)
            assertEquals("secret-key", seasonRequest.requestUrl?.queryParameter("api_key"))
            assertEquals(2, episodes.size)
            assertEquals(listOf(1, 2), episodes.map { it.episode })
            assertEquals("tmdb:1396:1:1", episodes[0].id)
            assertEquals("Pilot", episodes[0].title)
            assertEquals("https://image.tmdb.org/t/p/w500/s1.jpg", episodes[0].thumbnail)
            assertEquals("2008-01-20", episodes[0].released)
            assertEquals("58 min", episodes[0].runtime)
            assertEquals("tmdb:1396:1:2", episodes[1].id)

            // 4. Title search fallback (media without IMDb/TMDB ids)
            server.enqueue(MockResponse().setBody("""{"results":[{"id":603,"name":"The Matrix"}]}"""))
            server.enqueue(MockResponse().setBody("""{"id":603,"name":"The Matrix","first_air_date":"1999-03-30"}"""))
            val noIds = UnifiedMedia(id = "custom", title = "The Matrix", providerId = "p", releaseYear = 1999)
            val searched = client.enricher().lookup(noIds, MediaType.SERIES)
            assertEquals("603", searched?.tmdbId)
            val searchRequest = server.takeRequest()
            assertEquals("/3/search/tv", searchRequest.requestUrl?.encodedPath)
            assertEquals("The Matrix", searchRequest.requestUrl?.queryParameter("query"))
            assertEquals("1999", searchRequest.requestUrl?.queryParameter("first_air_date_year"))
            assertEquals("/3/tv/603", server.takeRequest().requestUrl?.encodedPath)
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }
}
