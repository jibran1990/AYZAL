package app.ayzal.provider.stremio

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.StreamType
import app.ayzal.network.AyzalHttp
import app.ayzal.network.AyzalJson
import app.ayzal.provider.api.ProviderException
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

class AddonProtocolClientTest {

    private fun obj(json: String): JsonObject = AyzalJson.parseToJsonElement(json) as JsonObject

    /* --------------------------------- response parsing ---------------------------------- */

    @Test
    fun parseCatalogItems_resolvesRelativeArtworkAndKeepsNuvioFields() {
        val manifest = AddonManifestParser.parse(
            "https://addon.test/abc/manifest.json",
            """{"id":"a","name":"A","version":"1","types":["movie"],"resources":["catalog"],"catalogs":[{"type":"movie","id":"top"}]}""",
        )
        val items = AddonProtocolClient.parseCatalogItems(
            obj(
                """
                {"metas":[
                  {"id":"tt0111161","type":"movie","name":"The Shawshank Redemption","poster":"img/p.jpg","background":"//cdn.test/bg.jpg",
                   "releaseInfo":"1994","genres":["Drama","Crime"],"imdbRating":9.3,"runtime":"142 min","landscapePoster":"img/l.jpg"},
                  {"id":"tt0068646","type":"movie","name":"The Godfather","poster":"https://cdn.test/g.jpg"},
                  {"type":"movie","name":"Missing id"},
                  {"id":"tt0108052","type":"movie","name":"Schindler's List","poster":null}
                ]}
                """.trimIndent(),
            ),
            manifest,
        )
        assertEquals(3, items.size)

        val first = items[0]
        assertEquals("tt0111161", first.id)
        assertEquals("The Shawshank Redemption", first.name)
        assertEquals("https://addon.test/abc/img/p.jpg", first.poster)
        assertEquals("https://cdn.test/bg.jpg", first.background)
        assertEquals("https://addon.test/abc/img/l.jpg", first.landscapePoster)
        assertEquals("1994", first.releaseInfo)
        assertEquals(listOf("Drama", "Crime"), first.genres)
        assertEquals("9.3", first.imdbRating)
        assertEquals("142 min", first.runtime)

        assertNull(items[1].landscapePoster)
        assertEquals("https://cdn.test/g.jpg", items[1].poster)
        assertNull(items[2].poster)
    }

    @Test
    fun parseMetaObject_readsStremioAndNuvioExtensions() {
        val manifest = AddonManifestParser.parse(
            "https://addon.test/abc/manifest.json?token=1",
            """{"id":"a","name":"A","version":"1"}""",
        )
        val meta = AddonProtocolClient.parseMeta(
            obj(
                """
                {"meta":{
                  "id":"tt0903747","type":"series","name":"Breaking Bad","poster":"p.jpg","background":"bg.jpg","logo":"logo.png",
                  "description":"Chemistry teacher","releaseInfo":"2008–2013","runtime":"49 min","genres":["Crime","Drama"],
                  "imdbRating":"9.5","cast":["Bryan Cranston"],"director":["Vince Gilligan"],"writer":["Peter Gould"],
                  "country":"US","language":"en","status":"Ended",
                  "landscapePoster":"landscape.jpg",
                  "app_extras":{
                    "certification":"TV-MA",
                    "cast":[{"name":"Bryan Cranston","character":"Walter White","photo":"cast/bryan.jpg"}],
                    "directors":[{"name":"Vince Gilligan"}],
                    "writers":[{"name":"Peter Gould"}],
                    "seasonPosters":{"1":"s1.jpg","2":"https://cdn.test/s2.jpg"}
                  },
                  "links":[{"name":"Wikipedia","category":"Genres","url":"https://wiki.test/bb"}],
                  "trailers":[{"source":"HhesaQXLuRY","type":"Trailer"}],
                  "behaviorHints":{"defaultVideoId":"tt0903747:1:1"},
                  "videos":[
                    {"id":"tt0903747:1:1","title":"Pilot","season":1,"episode":1,"released":"2008-01-20","thumbnail":"ep1.jpg",
                     "overview":"First episode","rating":9.0,"seasonPoster":"s1.jpg",
                     "streams":[{"name":"Nuvio Direct 1080p","url":"https://cdn.test/ep1.m3u8"}]},
                    {"id":"tt0903747:1:2","title":"Cat's in the Bag...","season":1,"episode":2,"available":false}
                  ]
                }}
                """.trimIndent(),
            ),
            manifest,
        )
        assertNotNull(meta)
        meta!!
        assertEquals("tt0903747", meta.id)
        assertEquals("Breaking Bad", meta.name)
        assertEquals("https://addon.test/abc/p.jpg", meta.poster)
        assertEquals("https://addon.test/abc/bg.jpg", meta.background)
        assertEquals("https://addon.test/abc/landscape.jpg", meta.landscapePoster)
        assertEquals("https://addon.test/abc/logo.png", meta.logo)
        assertEquals("TV-MA", meta.certification)
        assertEquals(listOf("Bryan Cranston"), meta.cast)
        assertEquals(1, meta.appCast.size)
        assertEquals("Walter White", meta.appCast[0].character)
        assertEquals("https://addon.test/abc/cast/bryan.jpg", meta.appCast[0].photo)
        assertEquals("Vince Gilligan", meta.appDirectors.single().name)
        assertEquals("Peter Gould", meta.appWriters.single().name)
        assertEquals("https://addon.test/abc/s1.jpg", meta.seasonPosters["1"])
        assertEquals("https://cdn.test/s2.jpg", meta.seasonPosters["2"])
        assertEquals("https://wiki.test/bb", meta.links.single().url)
        assertEquals("HhesaQXLuRY", meta.trailers.single().source)
        assertEquals("tt0903747:1:1", meta.defaultVideoId)
        assertEquals(2, meta.videos.size)

        val pilot = meta.videos[0]
        assertEquals(1, pilot.season)
        assertEquals(1, pilot.episode)
        assertEquals("https://addon.test/abc/ep1.jpg", pilot.thumbnail)
        assertEquals("https://addon.test/abc/s1.jpg", pilot.seasonPoster)
        assertTrue(pilot.available)
        assertEquals(9.0, pilot.rating!!, 0.0001)
        assertEquals(1, pilot.streams.size)
        assertEquals("Nuvio Direct 1080p", pilot.streams[0].name)
        assertEquals("https://cdn.test/ep1.m3u8", pilot.streams[0].url)

        val second = meta.videos[1]
        assertFalse(second.available)
        assertTrue(second.streams.isEmpty())
        assertNull(second.released)
    }

    @Test
    fun parseMetaObject_returnsNullWithoutRequiredFields() {
        assertNull(AddonProtocolClient.parseMeta(obj("""{"meta":{"id":"x","type":"movie"}}""")))
        assertNull(AddonProtocolClient.parseMeta(obj("""{"meta":{"name":"No id","type":"movie"}}""")))
        assertNull(AddonProtocolClient.parseMeta(obj("""{"metas":[]}""")))
    }

    @Test
    fun parseStreams_handlesHttpMagnetYoutubeExternalAndHeaders() {
        val streams = AddonProtocolClient.parseStreams(
            obj(
                """
                {"streams":[
                  {"name":"Direct 1080p","title":"1080p WEB-DL","url":"https://cdn.test/v.m3u8",
                   "behaviorHints":{"proxyHeaders":{"request":{"Referer":"https://ref.test/","User-Agent":"Agent/1"},"response":{"Access-Control-Allow-Origin":"*"}},
                   "filename":"Movie.2020.1080p.mkv","videoSize":2147483648,"videoHash":"abc123","bingeGroup":"grp-1080","notWebReady":true},
                   "subtitles":[{"url":"https://subs.test/en.srt","lang":"en","label":"English"}]},
                  {"name":"Torrent","infoHash":"DEADBEEF","fileIdx":1,"title":"2160p","sources":["tracker:udp://tracker.test:1337/announce","dht:xyz"]},
                  {"name":"YouTube","ytId":"dQw4w9WgXcQ"},
                  {"name":"External","externalUrl":"https://ext.test/watch/1"},
                  {"name":"Useless","title":"no url at all"}
                ]}
                """.trimIndent(),
            ),
        )
        assertEquals(4, streams.size)

        val direct = streams[0]
        assertEquals("https://cdn.test/v.m3u8", direct.url)
        assertEquals("https://ref.test/", direct.requestHeaders["Referer"])
        assertEquals("Agent/1", direct.requestHeaders["User-Agent"])
        assertEquals("*", direct.responseHeaders["Access-Control-Allow-Origin"])
        assertEquals("Movie.2020.1080p.mkv", direct.filename)
        assertEquals(2147483648L, direct.videoSize)
        assertEquals("abc123", direct.videoHash)
        assertEquals("grp-1080", direct.bingeGroup)
        assertTrue(direct.notWebReady)
        assertEquals(1, direct.subtitles.size)
        assertEquals("https://subs.test/en.srt", direct.subtitles[0].url)

        val torrent = streams[1]
        assertNull(torrent.url)
        assertEquals("DEADBEEF", torrent.infoHash)
        assertEquals(1, torrent.fileIdx)
        assertEquals(listOf("tracker:udp://tracker.test:1337/announce", "dht:xyz"), torrent.sources)

        assertEquals("dQw4w9WgXcQ", streams[2].ytId)
        assertEquals("https://ext.test/watch/1", streams[3].externalUrl)
    }

    @Test
    fun parseSubtitles_readsHeadersAndLanguages() {
        val subs = AddonProtocolClient.parseSubtitles(
            obj(
                """
                {"subtitles":[
                  {"id":"sub1","url":"https://subs.test/en.srt","lang":"en","label":"English","headers":{"Referer":"https://subs.test/"}},
                  {"url":"https://subs.test/fr.vtt","language":"fr"},
                  {"url":"relative/hi.srt","lang":"hi"},
                  {"lang":"en"}
                ]}
                """.trimIndent(),
            ),
            AddonManifestParser.parse("https://addon.test/a/manifest.json", """{"id":"a","name":"A","version":"1"}"""),
        )
        assertEquals(3, subs.size)
        assertEquals("https://subs.test/en.srt", subs[0].url)
        assertEquals("en", subs[0].lang)
        assertEquals("English", subs[0].label)
        assertEquals("https://subs.test/", subs[0].headers["Referer"])
        assertEquals("fr", subs[1].lang)
        assertEquals("https://addon.test/a/relative/hi.srt", subs[2].url)
    }

    /* ----------------------------------- HTTP protocol ----------------------------------- */

    @Test
    fun protocol_fetchesEveryResourceAndPropagatesManifestQuery(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val baseUrl = server.url("/addon").toString().trimEnd('/')
            val manifestUrl = "$baseUrl/manifest.json?token=abc"

            server.enqueue(
                MockResponse().setBody(
                    """
                    {"id":"org.test","name":"Test Add-on","version":"1.0.0","description":"Test","types":["movie"],
                     "resources":["catalog","meta","stream","subtitles"],
                     "catalogs":[{"type":"movie","id":"top","name":"Top","extra":[{"name":"genre","options":["Action"]}]},
                                 {"type":"movie","id":"search","name":"Search","extra":[{"name":"search","isRequired":true}]}]}
                    """.trimIndent(),
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"metas":[{"id":"tt0111161","type":"movie","name":"The Shawshank Redemption","poster":"p.jpg","releaseInfo":"1994"}]}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"metas":[{"id":"tt0133093","type":"movie","name":"The Matrix","poster":"https://cdn.test/m.jpg","releaseInfo":"1999"}]}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"meta":{"id":"tt0111161","type":"movie","name":"The Shawshank Redemption","description":"Hope","releaseInfo":"1994","videos":[]}}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"streams":[{"name":"Provider 1080p","title":"Full movie","url":"https://cdn.example.com/1080.m3u8"},
                                   {"name":"Torrent","infoHash":"ABC123","title":"4K"}]}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"subtitles":[{"id":"1","url":"https://subs.test/en.srt","lang":"en","label":"English"}]}""",
                ),
            )

            val protocol = AddonProtocolClient(http)
            val manifest = protocol.fetchManifest(manifestUrl)
            assertEquals("org.test", manifest.id)
            assertEquals("/addon/manifest.json?token=abc", server.takeRequest().path)

            val catalog = protocol.catalog(manifest, "movie", "top", linkedMapOf("genre" to "Sci-Fi"))
            assertEquals(1, catalog.size)
            assertEquals("/addon/catalog/movie/top/genre=Sci-Fi.json?token=abc", server.takeRequest().path)

            val search = protocol.catalog(manifest, "movie", "search", linkedMapOf("search" to "the matrix"))
            assertEquals("The Matrix", search.single().name)
            assertEquals("https://cdn.test/m.jpg", search.single().poster)
            assertEquals("/addon/catalog/movie/search/search=the%20matrix.json?token=abc", server.takeRequest().path)

            val meta = protocol.meta(manifest, "movie", "tt0111161")
            assertNotNull(meta)
            assertEquals("The Shawshank Redemption", meta?.name)
            assertEquals("/addon/meta/movie/tt0111161.json?token=abc", server.takeRequest().path)

            val streams = protocol.streams(manifest, "movie", "tt0111161")
            assertEquals(2, streams.size)
            assertEquals("https://cdn.example.com/1080.m3u8", streams[0].url)
            assertEquals("/addon/stream/movie/tt0111161.json?token=abc", server.takeRequest().path)

            val subs = protocol.subtitles(manifest, "movie", "tt0111161")
            assertEquals("https://subs.test/en.srt", subs.single().url)
            assertEquals("/addon/subtitles/movie/tt0111161.json?token=abc", server.takeRequest().path)
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun protocol_reportsHttpErrorsAndInvalidJsonAsProviderException(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val baseUrl = server.url("/addon").toString().trimEnd('/')
            val manifestUrl = "$baseUrl/manifest.json"

            // 1. manifest returns HTTP 500
            server.enqueue(MockResponse().setResponseCode(500).setBody("boom"))
            val manifestError = runCatching { AddonProtocolClient(http).fetchManifest(manifestUrl) }.exceptionOrNull()
            assertTrue(manifestError is ProviderException)
            assertTrue(manifestError?.message.orEmpty().contains("HTTP 500"))
            server.takeRequest()

            // 2. manifest returns invalid JSON
            server.enqueue(MockResponse().setBody("{\"id\": \"broken\", "))
            val invalidManifest = runCatching { AddonProtocolClient(http).fetchManifest(manifestUrl) }.exceptionOrNull()
            assertTrue(invalidManifest is ProviderException)
            assertTrue(invalidManifest?.message.orEmpty().contains("not valid JSON"))
            server.takeRequest()

            // 3. valid manifest, then a stream endpoint failure and an invalid meta payload
            val manifest = AddonManifestParser.parse(
                manifestUrl,
                """{"id":"a","name":"A","version":"1","types":["movie"],"resources":["stream","meta"],"catalogs":[]}""",
            )
            val protocol = AddonProtocolClient(http)

            server.enqueue(MockResponse().setResponseCode(503))
            val streamError = runCatching { protocol.streams(manifest, "movie", "tt1") }.exceptionOrNull()
            assertTrue(streamError is ProviderException)
            assertTrue(streamError?.message.orEmpty().contains("HTTP 503"))
            assertEquals("addon:$manifestUrl", (streamError as ProviderException).providerId)
            server.takeRequest()

            server.enqueue(MockResponse().setBody("{\"meta\": [}"))
            val metaError = runCatching { protocol.meta(manifest, "movie", "tt1") }.exceptionOrNull()
            assertTrue(metaError is ProviderException)
            assertTrue(metaError?.message.orEmpty().contains("Invalid JSON"))
            server.takeRequest()
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun protocol_connectionFailureIsWrappedInProviderException(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val url = server.url("/addon/manifest.json").toString()
        server.shutdown()
        val http = AyzalHttp()
        try {
            val error = runCatching { AddonProtocolClient(http).fetchManifest(url) }.exceptionOrNull()
            assertTrue("Expected ProviderException but got $error", error is ProviderException)
            assertTrue(error?.message.orEmpty().startsWith("Manifest request failed"))
        } finally {
            http.shutdown()
        }
    }

    /* --------------------------------- Stremio client ------------------------------------ */

    @Test
    fun stremioClient_mapsCatalogMetaStreamsAndSubtitles(): Unit = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = AyzalHttp()
        try {
            val manifestUrl = server.url("/addon/manifest.json").toString()
            val manifest = AddonManifestParser.parse(
                manifestUrl,
                """
                {"id":"org.stremio.test","name":"Stremio Test","version":"1.0.0","types":["movie","series"],"idPrefixes":["tt"],
                 "resources":["catalog","meta","stream","subtitles"],
                 "catalogs":[{"type":"movie","id":"top","name":"Top","extra":[{"name":"search","isRequired":true}]}]}
                """.trimIndent(),
            )
            val client = StremioAddonClient(manifestUrl, manifest, AddonProtocolClient(http))
            assertEquals("addon:$manifestUrl", client.providerId)
            assertEquals(Ecosystem.STREMIO, client.ecosystem)
            assertTrue(client.supports(AddonResourceName.STREAM, "movie", "tt0111161"))
            assertFalse(client.supports(AddonResourceName.STREAM, "movie", "kitsu:1"))

            // Catalog
            server.enqueue(
                MockResponse().setBody(
                    """{"metas":[{"id":"tt0111161","type":"movie","name":"The Shawshank Redemption","poster":"https://cdn.test/p.jpg","releaseInfo":"1994","imdbRating":"9.3","genres":["Drama"]},{"id":"tt0111161","type":"movie","name":"Duplicate","releaseInfo":"1994"}]}""",
                ),
            )
            val catalog = client.catalog("movie", "top")
            server.takeRequest()
            assertEquals(1, catalog.size) // duplicate id is collapsed
            val movie = catalog.single()
            assertEquals("tt0111161", movie.id)
            assertEquals("The Shawshank Redemption", movie.title)
            assertEquals(1994, movie.releaseYear)
            assertEquals(9.3, movie.rating!!, 0.0001)
            assertEquals(listOf("Drama"), movie.genres)
            assertEquals("tt0111161", movie.imdbId)
            assertEquals(Ecosystem.STREMIO, movie.ecosystem)
            assertEquals("Stremio Test", movie.providerName)
            assertEquals("addon:$manifestUrl", movie.providerId)

            // Search passes search/skip extras
            server.enqueue(MockResponse().setBody("""{"metas":[]}"""))
            client.search("movie", "top", "matrix", skip = 20)
            assertEquals("/addon/catalog/movie/top/search=matrix&skip=20.json", server.takeRequest().path)

            // Meta
            server.enqueue(
                MockResponse().setBody(
                    """
                    {"meta":{"id":"tt0903747","type":"series","name":"Breaking Bad","poster":"https://cdn.test/bb.jpg","releaseInfo":"2008–2013","imdbRating":"9.5","cast":["Bryan Cranston"],
                     "trailers":[{"source":"HhesaQXLuRY"}],
                     "videos":[{"id":"tt0903747:1:1","title":"Pilot","season":1,"episode":1,"overview":"First","rating":9.0},
                               {"id":"tt0903747:1:2","title":"Cat's in the Bag...","season":1,"episode":2}]}}
                    """.trimIndent(),
                ),
            )
            val series = client.meta("series", "tt0903747")!!
            server.takeRequest()
            assertEquals(MediaType.SERIES, series.mediaType)
            assertEquals(2008, series.releaseYear)
            assertEquals("HhesaQXLuRY", series.trailerYtId)
            assertEquals(listOf(1), series.seasons())
            assertEquals(2, series.episodesOf(1).size)
            assertEquals("tt0903747:1:2", series.episodesOf(1)[1].id)
            assertEquals("Bryan Cranston", series.cast.single().name)
            assertNull(series.cast.single().character)

            // Streams
            server.enqueue(
                MockResponse().setBody(
                    """
                    {"streams":[
                      {"name":"Web 1080p","title":"1080p WEB-DL","url":"https://cdn.test/1080.m3u8",
                       "behaviorHints":{"proxyHeaders":{"request":{"Referer":"https://ref.test/"}},"filename":"Movie.1080p.mkv","videoSize":1500000000}},
                      {"name":"Torrent 4K","infoHash":"ABC123","title":"2160p","sources":["tracker:udp://tracker.test:80/announce"]},
                      {"name":"YouTube","ytId":"abc123"},
                      {"name":"External","externalUrl":"https://ext.test/1"},
                      {"name":"No URL"}
                    ]}
                    """.trimIndent(),
                ),
            )
            val streams = client.streams("movie", "tt0111161")
            server.takeRequest()
            assertEquals(4, streams.size)

            val direct = streams[0]
            assertEquals(StreamType.HLS, direct.streamType)
            assertEquals("1080p", direct.quality)
            assertEquals("Web 1080p", direct.sourceName)
            assertEquals("https://ref.test/", direct.requestHeaders["Referer"])
            assertEquals("Movie.1080p.mkv", direct.filename)
            assertEquals(1_500_000_000L, direct.videoSize)
            assertTrue(direct.isDirectlyPlayable)
            assertEquals("addon:$manifestUrl#s0", direct.id)

            val torrent = streams[1]
            assertEquals(StreamType.MAGNET, torrent.streamType)
            assertFalse(torrent.isDirectlyPlayable)
            assertTrue(torrent.url.startsWith("magnet:?xt=urn:btih:ABC123"))
            assertTrue(torrent.url.contains("&tr=udp%3A%2F%2Ftracker.test%3A80%2Fannounce"))

            assertEquals(StreamType.YOUTUBE, streams[2].streamType)
            assertFalse(streams[2].isDirectlyPlayable)
            assertEquals("https://www.youtube.com/watch?v=abc123", streams[2].url)

            assertEquals(StreamType.OTHER, streams[3].streamType)
            assertEquals("https://ext.test/1", streams[3].externalUrl)
            assertFalse(streams[3].isDirectlyPlayable)
            assertTrue(streams[0].requestHeaders.isNotEmpty())

            // Subtitles
            server.enqueue(
                MockResponse().setBody(
                    """{"subtitles":[{"id":"1","url":"https://subs.test/en.srt","lang":"en","label":"English"},{"url":"https://subs.test/en.vtt","lang":"en","label":"English VTT"},{"url":"https://subs.test/en.srt","lang":"en"}]}""",
                ),
            )
            val subs = client.subtitles("movie", "tt0111161")
            server.takeRequest()
            assertEquals(2, subs.size)
            assertEquals("en", subs[0].language)
            assertEquals("English", subs[0].displayName)
            assertEquals("https://subs.test/en.srt", subs[0].url)
            assertEquals("srt", subs[0].format)
            assertEquals("application/x-subrip", subs[0].mimeType)
            assertEquals("English VTT", subs[1].displayName)
            assertEquals("vtt", subs[1].format)
        } finally {
            http.shutdown()
            server.shutdown()
        }
    }
}
