package app.ayzal.provider.stremio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddonUrlsTest {

    @Test
    fun baseUrl_stripsManifestSuffixAndQuery() {
        assertEquals("https://addon.test/abc", AddonUrls.baseUrl("https://addon.test/abc/manifest.json"))
        assertEquals("https://addon.test/abc", AddonUrls.baseUrl("https://addon.test/abc/manifest.json?token=xyz"))
        assertEquals("https://addon.test/abc", AddonUrls.baseUrl("https://addon.test/abc/manifest.json?token=xyz#frag"))
        assertEquals("https://addon.test/abc", AddonUrls.baseUrl("https://addon.test/abc/"))
        assertEquals("https://addon.test", AddonUrls.baseUrl("https://addon.test/manifest.json"))
    }

    @Test
    fun query_extractsManifestQueryOnly() {
        assertEquals("token=xyz", AddonUrls.query("https://addon.test/abc/manifest.json?token=xyz"))
        assertNull(AddonUrls.query("https://addon.test/abc/manifest.json"))
    }

    @Test
    fun normalizeManifestUrl_handlesCommonUserInputs() {
        assertEquals("https://example.com/manifest.json", AddonUrls.normalizeManifestUrl("example.com"))
        assertEquals("https://example.com/manifest.json", AddonUrls.normalizeManifestUrl("  https://example.com/  "))
        assertEquals("https://example.com/addon/manifest.json", AddonUrls.normalizeManifestUrl("https://example.com/addon"))
        assertEquals(
            "https://example.com/addon/manifest.json",
            AddonUrls.normalizeManifestUrl("https://example.com/addon/manifest.json"),
        )
        assertEquals(
            "https://example.com/config/manifest.json?token=abc",
            AddonUrls.normalizeManifestUrl("https://example.com/config?token=abc"),
        )
        assertEquals(
            "https://example.com/addon/manifest.json?token=abc",
            AddonUrls.normalizeManifestUrl("https://example.com/addon/manifest.json?token=abc"),
        )
        assertEquals("http://10.0.0.5:8080/manifest.json", AddonUrls.normalizeManifestUrl("http://10.0.0.5:8080"))
        assertEquals("", AddonUrls.normalizeManifestUrl("   "))
    }

    @Test
    fun encodeSegment_escapesReservedCharacters() {
        assertEquals("tt0903747%3A1%3A1", AddonUrls.encodeSegment("tt0903747:1:1"))
        assertEquals("a%20b%2Fc%3Fd", AddonUrls.encodeSegment("a b/c?d"))
        assertEquals("Sci-Fi", AddonUrls.encodeSegment("Sci-Fi"))
    }

    @Test
    fun catalogUrl_encodesExtrasAndAppendsManifestQuery() {
        val manifest = "https://addon.test/abc/manifest.json?token=xyz"
        assertEquals(
            "https://addon.test/abc/catalog/movie/top.json?token=xyz",
            AddonUrls.catalogUrl(manifest, "movie", "top"),
        )
        assertEquals(
            "https://addon.test/abc/catalog/series/top/genre=Sci-Fi&search=star%20wars.json?token=xyz",
            AddonUrls.catalogUrl(manifest, "series", "top", linkedMapOf("genre" to "Sci-Fi", "search" to "star wars")),
        )
        // When the path already contains a query separator, the manifest query is appended with '&'.
        assertEquals(
            "https://addon.test/abc/catalog/movie/top.json?token=xyz",
            AddonUrls.catalogUrl("https://addon.test/abc/manifest.json?token=xyz", "movie", "top", emptyMap()),
        )
    }

    @Test
    fun resourceUrls_encodeIdsAndPropagateManifestQuery() {
        val manifest = "https://addon.test/abc/manifest.json?token=xyz"
        assertEquals(
            "https://addon.test/abc/meta/movie/tt0111161.json?token=xyz",
            AddonUrls.metaUrl(manifest, "movie", "tt0111161"),
        )
        assertEquals(
            "https://addon.test/abc/stream/series/tt0903747%3A1%3A1.json?token=xyz",
            AddonUrls.streamUrl(manifest, "series", "tt0903747:1:1"),
        )
        assertEquals(
            "https://addon.test/abc/subtitles/movie/tt0111161.json?token=xyz",
            AddonUrls.subtitlesUrl(manifest, "movie", "tt0111161"),
        )
        assertEquals(
            "https://addon.test/abc/subtitles/movie/tt0111161/abc123/12345/My%20Movie.srt.json",
            AddonUrls.subtitlesUrl("https://addon.test/abc/manifest.json", "movie", "tt0111161", "abc123", 12345L, "My Movie.srt"),
        )
        assertEquals("https://addon.test/abc/configure", AddonUrls.configureUrl(manifest))
        assertEquals(
            "https://addon.test/abc/manifest.json",
            AddonUrls.manifestUrlFor("https://addon.test/abc/"),
        )
    }
}
