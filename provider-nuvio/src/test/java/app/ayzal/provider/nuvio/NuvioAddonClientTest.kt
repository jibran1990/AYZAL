package app.ayzal.provider.nuvio

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.StreamType
import app.ayzal.network.AyzalHttp
import app.ayzal.network.AyzalJson
import app.ayzal.provider.stremio.AddonCatalogItem
import app.ayzal.provider.stremio.AddonCredit
import app.ayzal.provider.stremio.AddonManifestParser
import app.ayzal.provider.stremio.AddonMeta
import app.ayzal.provider.stremio.AddonProtocolClient
import app.ayzal.provider.stremio.AddonVideo
import app.ayzal.provider.stremio.AddonUrls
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

class NuvioAddonClientTest {

    private fun obj(json: String): JsonObject = AyzalJson.parseToJsonElement(json) as JsonObject

    private val metaJson = """
        {
          "meta": {
            "id": "tt0903747", "type": "series", "name": "Breaking Bad",
            "poster": "poster.jpg", "landscapePoster": "landscape.jpg", "description": "Chemistry teacher",
            "releaseInfo": "2008–2013", "imdbRating": "9.5",
            "app_extras": {
              "certification": "TV-MA",
              "cast": [{"name": "Bryan Cranston", "character": "Walter White", "photo": "cast/bryan.jpg"}],
              "directors": [{"name": "Vince Gilligan"}],
              "writers": [{"name": "Peter Gould"}, {"name": "Vince Gilligan"}],
              "seasonPosters": {"1": "s1.jpg"}
            },
            "behaviorHints": {"defaultVideoId": "tt0903747:1:1"},
            "videos": [
              {
                "id": "tt0903747:1:1", "title": "Pilot", "season": 1, "episode": 1,
                "thumbnail": "ep1.jpg", "available": true,
                "streams": [
                  {"name": "Nuvio 1080p", "title": "Direct 1080p", "url": "https://cdn.test/pilot-1080.m3u8",
                   "behaviorHints": {"proxyHeaders": {"request": {"Referer": "https://nuvio.test/"}}}}
                ]
              },
              {
                "id": "tt0903747:1:2", "title": "Cat's in the Bag...", "season": 1, "episode": 2,
                "streams": [
                  {"name": "Nuvio 720p", "url": "https://cdn.test/ep2-720.m3u8"}
                ]
              },
              {
                "id": "tt0903747:1:3", "title": "…And the Bag's in the River", "season": 1, "episode": 3,
                "streams": []
              }
            ]
          }
        }
    """.trimIndent()

    private val manifestJson = """
        {
          "id": "org.nuvio.test", "name": "Nuvio Test", "version": "2.0.0", "description": "Nuvio add-on",
          "types": ["movie", "series"], "idPrefixes": ["tt"],
          "resources": ["meta", "stream", "subtitles"],
          "catalogs": [
            {"type": "series", "id": "nuvio-top", "name": "Nuvio Top", "pageSize": 30},
            {"type": "movie", "id": "nuvio-movies", "name": "Nuvio Movies"}
          ]
        }
    """.trimIndent()

    /* ------------------------------------ mapper --------------------------------------- */

    @Test
    fun mapper_usesNuvioExtensionsWhenPresent() {
        val mapper = NuvioResultMapper()
        val catalogItem = AddonCatalogItem(
            id = "tt1",
            type = "movie",
            name = "Movie",
            poster = null,
            landscapePoster = "https://cdn.test/landscape.jpg",
        )
        val fromCatalog = mapper.mediaFromCatalog(catalogItem, "addon:x", "Nuvio Add-on")
        assertEquals(Ecosystem.NUVIO, fromCatalog.ecosystem)
        assertEquals("https://cdn.test/landscape.jpg", fromCatalog.poster)
        assertEquals("https://cdn.test/landscape.jpg", fromCatalog.landscapePoster)

        val meta = AddonMeta(
            id = "tt0903747",
            type = "series",
            name = "Breaking Bad",
            poster = "https://cdn.test/poster.jpg",
            landscapePoster = "https://cdn.test/landscape.jpg",
            certification = "TV-MA",
            cast = listOf("Bryan Cranston"),
            appCast = listOf(AddonCredit("Bryan Cranston", "Walter White", "https://cdn.test/bryan.jpg")),
            appDirectors = listOf(AddonCredit("Vince Gilligan")),
            appWriters = listOf(AddonCredit("Peter Gould")),
            videos = listOf(
                AddonVideo(
                    id = "tt0903747:1:1",
                    title = "Pilot",
                    season = 1,
                    episode = 1,
                    thumbnail = "https://cdn.test/ep1.jpg",
                    seasonPoster = "https://cdn.test/s1.jpg",
                ),
                AddonVideo(
                    id = "tt0903747:1:2",
                    title = "Ep 2",
                    season = 1,
                    episode = 2,
                    thumbnail = null,
                    seasonPoster = "https://cdn.test/s1.jpg",
                ),
            ),
        )
        val media = mapper.mediaFromMeta(meta, "addon:x", "Nuvio Add-on", MediaType.SERIES, "tt0903747")
        assertEquals(Ecosystem.NUVIO, media.ecosystem)
        assertEquals("https://cdn.test/landscape.jpg", media.landscapePoster)
        assertEquals("TV-MA", media.certification)
        assertEquals("Walter White", media.cast.single().character)
        assertEquals("https://cdn.test/bryan.jpg", media.cast.single().photo)
        assertEquals(listOf("Vince Gilligan"), media.director)
        assertEquals(listOf("Peter Gould"), media.writer)
        // Episode 1 keeps its own thumbnail; episode 2 falls back to the season poster.
        assertEquals("https://cdn.test/ep1.jpg", media.episodes[0].thumbnail)
        assertEquals("https://cdn.test/s1.jpg", media.episodes[1].thumbnail)

        // Without app_extras credits, standard Stremio cast/director/writer values are kept.
        val stremioStyle = meta.copy(
            appCast = emptyList(),
            appDirectors = emptyList(),
            appWriters = emptyList(),
            cast = listOf("Aaron Paul"),
            director = listOf("Director X"),
            writer = listOf("Writer Y"),
        )
        val fallback = mapper.mediaFromMeta(stremioStyle, "addon:x", "Nuvio Add-on", MediaType.SERIES, "tt0903747")
        assertEquals("Aaron Paul", fallback.cast.single().name)
        assertNull(fallback.cast.single().character)
        assertEquals(listOf("Director X"), fallback.director)
        assertEquals(listOf("Writer Y"), fallback.writer)
    }

    @Test
    fun mapper_streamsReportNuvioEcosystemAndKeepHeaders() {
        val mapper = NuvioResultMapper()
        val stream = app.ayzal.provider.stremio.AddonStream(
            url = "https://cdn.test/v.m3u8",
            name = "Nuvio 1080p",
            title = "1080p",
            requestHeaders = mapOf("Referer" to "https://nuvio.test/"),
        )
        val mapped = mapper.streamFromAddon(stream, 0, "addon:x", "Nuvio Add-on")!!
        assertEquals(Ecosystem.NUVIO, mapped.ecosystem)
        assertEquals("https://nuvio.test/", mapped.requestHeaders["Referer"])
        assertEquals(StreamType.HLS, mapped.streamType)
        assertEquals("1080p", mapped.quality)
    }

    /* --------------------------------- client + HTTP ----------------------------------- */

    @Test
    fun client_fetchesMetaAndMapsNuvioFieldsAndEpisodes(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val base = server.url("/nuvio").toString().trimEnd('/')
            val manifestUrl = "$base/manifest.json?token=abc"
            val manifest = AddonManifestParser.parse(manifestUrl, manifestJson)
            val protocol = AddonProtocolClient(http)
            val client = NuvioAddonClient(manifestUrl, manifest, protocol)

            assertEquals(Ecosystem.NUVIO, client.ecosystem)
            assertEquals("addon:$manifestUrl", client.providerId)
            assertEquals(30, client.pageSizeOf("nuvio-top", "series"))
            assertEquals(20, client.pageSizeOf("nuvio-movies", "movie"))
            assertEquals(20, client.pageSizeOf("does-not-exist", "movie"))
            assertTrue(client.supports(app.ayzal.provider.stremio.AddonResourceName.STREAM, "series", "tt0903747:1:1"))
            assertFalse(client.supports(app.ayzal.provider.stremio.AddonResourceName.STREAM, "series", "kitsu:1"))

            server.enqueue(MockResponse().setBody(metaJson))
            val media = client.meta("series", "tt0903747")
            assertNotNull(media)
            media!!
            assertEquals("/nuvio/meta/series/tt0903747.json?token=abc", server.takeRequest().path)
            assertEquals("Breaking Bad", media.title)
            assertEquals(Ecosystem.NUVIO, media.ecosystem)
            assertEquals("$base/poster.jpg", media.poster)
            assertEquals("$base/landscape.jpg", media.landscapePoster)
            assertEquals("TV-MA", media.certification)
            assertEquals("Walter White", media.cast.single().character)
            assertEquals(listOf("Vince Gilligan"), media.director)
            assertEquals(listOf("Peter Gould", "Vince Gilligan"), media.writer)
            assertEquals("tt0903747:1:1", media.defaultVideoId)
            assertEquals(listOf(1), media.seasons())
            assertEquals(3, media.episodesOf(1).size)
            assertEquals("$base/ep1.jpg", media.episodesOf(1)[0].thumbnail)
            // Episode 2 has no thumbnail, so the Nuvio episode mapper falls back to the season poster.
            assertEquals("$base/s1.jpg", media.episodesOf(1)[1].thumbnail)

            // Episode streams embedded in the meta response are preferred: no /stream request is made.
            val embedded = client.streams("series", "tt0903747:1:1")
            assertEquals(1, embedded.size)
            assertEquals("https://cdn.test/pilot-1080.m3u8", embedded.single().url)
            assertEquals("https://nuvio.test/", embedded.single().requestHeaders["Referer"])
            assertEquals(Ecosystem.NUVIO, embedded.single().ecosystem)
            assertEquals("addon:$manifestUrl#s0", embedded.single().id)
            assertEquals(StreamType.HLS, embedded.single().streamType)
            assertEquals("1080p", embedded.single().quality)

            // An episode with no embedded streams falls back to the regular stream resource.
            // Episode 3 is in the cached meta with an empty stream list.
            server.enqueue(MockResponse().setBody("""{"streams":[{"name":"Fallback 720p","url":"https://cdn.test/ep3.m3u8"}]}"""))
            val fallback = client.streams("series", "tt0903747:1:3")
            assertEquals("/nuvio/stream/series/tt0903747%3A1%3A3.json?token=abc", server.takeRequest().path)
            assertEquals("https://cdn.test/ep3.m3u8", fallback.single().url)
            assertEquals(Ecosystem.NUVIO, fallback.single().ecosystem)
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun client_withoutCachedMetaFetchesSeriesMetaForEmbeddedStreams(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val manifestUrl = server.url("/nuvio/manifest.json").toString()
            val manifest = AddonManifestParser.parse(manifestUrl, manifestJson)
            val client = NuvioAddonClient(manifestUrl, manifest, AddonProtocolClient(http))

            server.enqueue(MockResponse().setBody(metaJson))
            val streams = client.streams("series", "tt0903747:1:2")
            // Only the meta request is made; no /stream request follows.
            assertEquals("/nuvio/meta/series/tt0903747.json", server.takeRequest().path)
            assertEquals(1, server.requestCount)
            assertEquals("https://cdn.test/ep2-720.m3u8", streams.single().url)
            assertEquals("720p", streams.single().quality)
            assertEquals("addon:$manifestUrl#s0", streams.single().id)

            // A second call reuses the raw meta cache and makes no HTTP request at all.
            server.enqueue(MockResponse().setResponseCode(500))
            val again = client.streams("series", "tt0903747:1:2")
            assertEquals("https://cdn.test/ep2-720.m3u8", again.single().url)
            assertEquals(1, server.requestCount)
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun client_malformedEmbeddedStreamDoesNotHideOtherStreams(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val manifestUrl = server.url("/nuvio/manifest.json").toString()
            val manifest = AddonManifestParser.parse(manifestUrl, manifestJson)
            val client = NuvioAddonClient(manifestUrl, manifest, AddonProtocolClient(http))

            server.enqueue(
                MockResponse().setBody(
                    """
                    {"meta":{"id":"tt1","type":"series","name":"Show","videos":[
                      {"id":"tt1:1:1","title":"Ep 1","season":1,"episode":1,
                       "streams":[{"name":"Bad","title":"no playable link"},{"name":"Good 1080p","url":"https://cdn.test/good.m3u8"}]}
                    ]}}
                    """.trimIndent(),
                ),
            )
            val streams = client.streams("series", "tt1:1:1")
            server.takeRequest()
            assertEquals(1, streams.size)
            assertEquals("Good 1080p", streams.single().sourceName)
            assertEquals("https://cdn.test/good.m3u8", streams.single().url)
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun factory_installNormalizesManifestUrlAndUsesNuvioMapper(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            server.enqueue(MockResponse().setBody(manifestJson))
            val factory = NuvioAddonFactory(AddonProtocolClient(http))
            val base = server.url("/nuvio").toString().trimEnd('/')
            val client = factory.install(base)
            assertEquals("/nuvio/manifest.json", server.takeRequest().path)
            assertEquals("$base/manifest.json", client.manifestUrl)
            assertEquals("Nuvio Test", client.providerName)
            assertEquals(Ecosystem.NUVIO, client.ecosystem)
            assertTrue(client.capabilities.contains(app.ayzal.provider.api.ProviderCapability.META))
            assertTrue(client.capabilities.contains(app.ayzal.provider.api.ProviderCapability.STREAM))
            // The Nuvio manifest declares no catalog rows usable on Home? It does: no required extras.
            assertTrue(client.capabilities.contains(app.ayzal.provider.api.ProviderCapability.HOME))
            assertEquals("$base/manifest.json", AddonUrls.normalizeManifestUrl(base))
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun factory_installRejectsInvalidManifest(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            server.enqueue(MockResponse().setBody("""{"name":"no id","version":"1"}"""))
            val factory = NuvioAddonFactory(AddonProtocolClient(http))
            val error = runCatching { factory.install(server.url("/bad/manifest.json").toString()) }.exceptionOrNull()
            assertTrue(error is app.ayzal.provider.api.ProviderException)
            assertTrue(error?.message.orEmpty().contains("missing 'id'"))
            server.takeRequest()
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }
}
