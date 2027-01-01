package app.ayzal.core.util

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.PlaybackRequest
import app.ayzal.core.model.PlaybackRequestStore
import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsAndRankingTest {

    private fun stream(
        id: String,
        url: String = "https://cdn.example.com/video.m3u8",
        type: StreamType = StreamType.HLS,
        quality: String? = "1080p",
        headers: Map<String, String> = emptyMap(),
        videoSize: Long? = null,
        sourceName: String = "Source",
        ecosystem: Ecosystem = Ecosystem.STREMIO,
    ) = UnifiedStream(
        id = id,
        providerId = "addon:x",
        providerName = "Addon X",
        ecosystem = ecosystem,
        sourceName = sourceName,
        url = url,
        requestHeaders = headers,
        quality = quality,
        streamType = type,
        videoSize = videoSize,
        description = "desc",
    )

    @Test
    fun mediaType_fromKey() {
        assertEquals(MediaType.MOVIE, MediaType.fromKey("movie"))
        assertEquals(MediaType.SERIES, MediaType.fromKey("series"))
        assertEquals(MediaType.SERIES, MediaType.fromKey("anime"))
        assertEquals(MediaType.CHANNEL, MediaType.fromKey("tv"))
        assertEquals(MediaType.OTHER, MediaType.fromKey("weird"))
        assertEquals(MediaType.OTHER, MediaType.fromKey(null))
    }

    @Test
    fun streamType_detection() {
        assertEquals(StreamType.HLS, StreamUtils.detectStreamType("https://x/master.m3u8?token=1"))
        assertEquals(StreamType.DASH, StreamUtils.detectStreamType("https://x/manifest.mpd"))
        assertEquals(StreamType.MAGNET, StreamUtils.detectStreamType("magnet:?xt=urn:btih:ABC"))
        assertEquals(StreamType.YOUTUBE, StreamUtils.detectStreamType("https://youtube.com/watch?v=abc"))
        assertEquals(StreamType.YOUTUBE, StreamUtils.detectStreamType("https://youtu.be/abc"))
        assertEquals(StreamType.OTHER, StreamUtils.detectStreamType("ftp://x/file.mp4"))
        assertEquals(StreamType.HTTP, StreamUtils.detectStreamType("https://x/file.mp4"))
        assertEquals(StreamType.HTTP, StreamUtils.detectStreamType("https://x/stream", hint = StreamType.HTTP))
    }

    @Test
    fun streamUtils_qualityAndSize() {
        assertEquals("1080p", StreamUtils.detectQuality("Movie 2020 1080p WEB-DL"))
        assertEquals("4K", StreamUtils.detectQuality("Movie 2020 2160p HDR"))
        assertEquals("1080p", StreamUtils.detectQuality("Movie 1080p HD"))
        assertEquals("720p", StreamUtils.detectQuality("Movie HD"))
        assertEquals("CAM", StreamUtils.detectQuality("Movie HD CAM"))
        assertEquals("CAM", StreamUtils.detectQuality("Movie 2020 1080p TS"))
        assertNull(StreamUtils.detectQuality("just a name"))
        assertEquals(1080, StreamUtils.rankOf("1080p"))
        assertEquals(2160, StreamUtils.rankOf("4K"))
        assertEquals("1080p", StreamUtils.qualityLabel(1080))
        assertEquals("4K", StreamUtils.qualityLabel(2160))
        assertEquals("1.5 GB", StreamUtils.formatSize(1_610_612_736L))
        assertEquals("700.0 MB", StreamUtils.formatSize(734_003_200L))
        assertEquals("512 KB", StreamUtils.formatSize(524_288L))
    }

    @Test
    fun unifiedMedia_idsAndDedupe() {
        val imdbMovie = UnifiedMedia(id = "tt1375666", title = "Inception", mediaType = MediaType.MOVIE, providerId = "a")
        assertEquals("tt1375666", imdbMovie.imdbId)
        assertEquals("tt1375666:MOVIE", imdbMovie.dedupeKey)

        val seriesEpisode = UnifiedMedia(id = "tt0903747:1:1", title = "Breaking Bad", mediaType = MediaType.SERIES, providerId = "a")
        assertEquals("tt0903747", seriesEpisode.imdbId)
        assertEquals("tt0903747:SERIES", seriesEpisode.dedupeKey)

        val tmdb = UnifiedMedia(
            id = "tmdb:1396:1:1",
            title = "Breaking Bad",
            mediaType = MediaType.SERIES,
            providerId = "b",
            externalIds = mapOf("tmdb" to "1396"),
        )
        assertEquals("1396", tmdb.tmdbId)
        assertNull(tmdb.imdbId)
        assertEquals("series:breaking bad:", tmdb.dedupeKey)

        val noYear = UnifiedMedia(id = "custom", title = "The Matrix!", mediaType = MediaType.MOVIE, providerId = "c")
        val withYear = noYear.copy(releaseYear = 1999)
        assertEquals("movie:the matrix:", noYear.dedupeKey)
        assertEquals("movie:the matrix:1999", withYear.dedupeKey)
        assertEquals("1999", withYear.displayYear())
    }

    @Test
    fun unifiedMedia_episodeHelpers() {
        val episodes = listOf(
            UnifiedEpisode(id = "e3", title = "Ep 3", season = 1, episode = 3),
            UnifiedEpisode(id = "e1", title = "Ep 1", season = 1, episode = 1),
            UnifiedEpisode(id = "e2", title = "Ep 2", season = 1, episode = 2),
            UnifiedEpisode(id = "s2e1", title = "S2 Ep 1", season = 2, episode = 1),
        )
        val series = UnifiedMedia(
            id = "tt0944947",
            title = "Game of Thrones",
            mediaType = MediaType.SERIES,
            providerId = "a",
            episodes = episodes,
        )
        assertEquals(listOf(1, 2), series.seasons())
        assertEquals(listOf("e1", "e2", "e3"), series.episodesOf(1).map { it.id })
        assertEquals(listOf("s2e1"), series.episodesOf(2).map { it.id })
        assertTrue(series.episodesOf(3).isEmpty())
    }

    @Test
    fun streamRanker_prefersDirectHighQualityHls() {
        val hls1080 = stream("hls1080", quality = "1080p")
        val hls4k = stream("hls4k", url = "https://cdn.example.com/master.m3u8", quality = "4K")
        val http720 = stream("http720", url = "https://cdn.example.com/file.mp4", type = StreamType.HTTP, quality = "720p")
        val cam = stream("cam", quality = "CAM")
        val magnet = stream("magnet", url = "magnet:?xt=urn:btih:ABC", type = StreamType.MAGNET)
        val withHeaders = stream("headers", headers = mapOf("Referer" to "https://site.test/"))

        val externalLink = stream(
            "ext",
            url = "https://ext.test/watch/1",
            type = StreamType.OTHER,
            quality = null,
        ).copy(externalUrl = "https://ext.test/watch/1")

        assertTrue(hls1080.isDirectlyPlayable)
        assertTrue(http720.isDirectlyPlayable)
        assertFalse(magnet.isDirectlyPlayable)
        assertFalse(externalLink.isDirectlyPlayable)
        assertTrue(StreamRanker.score(externalLink) < 0.0)

        val ranked = StreamRanker.rank(listOf(magnet, cam, http720, withHeaders, hls4k, hls1080))
        val ids = ranked.map { it.id }
        // All directly playable streams come before the magnet.
        assertEquals("magnet", ids.last())
        // 4K HLS is first with no quality preference.
        assertEquals("hls4k", ids.first())
        assertTrue(ids.indexOf("hls1080") < ids.indexOf("http720"))
        assertTrue(ids.indexOf("http720") < ids.indexOf("cam"))
        assertTrue(ids.indexOf("hls1080") < ids.indexOf("headers"))

        // With a 1080p preference, the 1080p HLS stream beats 4K.
        val preferredIds = StreamRanker.rank(listOf(hls4k, hls1080), preferredQualityRank = 1080).map { it.id }
        assertEquals("hls1080", preferredIds.first())

        // Non-direct streams always score below every direct stream.
        assertTrue(StreamRanker.score(magnet) < -100.0)
        assertTrue(StreamRanker.score(http720) > 0.0)
    }

    @Test
    fun streamRanker_largerFilesAndHttpsGetSmallBoosts() {
        val plain = stream("plain", videoSize = 100L * 1024 * 1024)
        val big = stream("big", videoSize = 2L * 1024 * 1024 * 1024)
        val http = stream("http", url = "http://cdn.example.com/master.m3u8")
        assertTrue(StreamRanker.score(big) > StreamRanker.score(plain))
        assertTrue(StreamRanker.score(plain) > StreamRanker.score(http))
    }

    @Test
    fun timeUtils_formatsDurations() {
        assertEquals("0:00", TimeUtils.formatMs(0))
        assertEquals("0:00", TimeUtils.formatMs(-1000))
        assertEquals("0:45", TimeUtils.formatMs(45_000))
        assertEquals("1:05", TimeUtils.formatMs(65_000))
        assertEquals("1:02:03", TimeUtils.formatMs(3_723_000))
        assertEquals(30_000, TimeUtils.remainingMs(60_000, 90_000))
        assertEquals(0, TimeUtils.remainingMs(100_000, 90_000))
    }

    @Test
    fun playbackRequestStore_holdsAndUpdatesRequest() {
        PlaybackRequestStore.clear()
        assertNull(PlaybackRequestStore.current.value)

        val media = UnifiedMedia(id = "tt1", title = "Test", mediaType = MediaType.MOVIE, providerId = "p")
        val episode = UnifiedEpisode(id = "tt1:1:1", title = "Pilot", season = 1, episode = 1)
        PlaybackRequestStore.set(PlaybackRequest(media = media, episode = episode, episodes = listOf(episode)))
        assertEquals("tt1", PlaybackRequestStore.current.value?.media?.id)
        assertEquals(episode, PlaybackRequestStore.current.value?.episode)
        assertTrue(PlaybackRequestStore.current.value?.autoPlay == true)

        PlaybackRequestStore.update { it.copy(preferredStreamId = "p#s1", startOver = true) }
        assertEquals("p#s1", PlaybackRequestStore.current.value?.preferredStreamId)
        assertTrue(PlaybackRequestStore.current.value?.startOver == true)

        PlaybackRequestStore.clear()
        assertNull(PlaybackRequestStore.current.value)
    }

    @Test
    fun subtitle_model_defaults() {
        val subtitle = UnifiedSubtitle(language = "en", url = "https://x/a.vtt")
        assertEquals("en", subtitle.language)
        assertNull(subtitle.displayName)
        assertTrue(subtitle.headers.isEmpty())
    }
}
