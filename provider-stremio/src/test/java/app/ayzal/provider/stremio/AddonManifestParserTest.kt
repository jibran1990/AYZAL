package app.ayzal.provider.stremio

import app.ayzal.network.AyzalJson
import app.ayzal.provider.api.ProviderCapability
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonManifestParserTest {

    private val manifestUrl = "https://addon.test/addon/manifest.json"

    private val fullManifest = """
        {
          "id": "org.example.addon",
          "version": "1.2.3",
          "name": "Example Add-on",
          "description": "Test add-on",
          "logo": "logo.png",
          "types": ["movie", "series"],
          "idPrefixes": ["tt"],
          "resources": [
            "catalog",
            "meta",
            {"name": "stream", "types": ["movie"], "idPrefixes": ["tt", "kitsu"]},
            "subtitles",
            "player",
            "library",
            {"name": "catalog", "types": ["series"]}
          ],
          "catalogs": [
            {
              "type": "movie",
              "id": "top",
              "name": "Top Movies",
              "extra": [
                {"name": "genre", "options": ["Action", "Drama"]},
                {"name": "skip", "isRequired": false}
              ]
            },
            {
              "type": "series",
              "id": "search",
              "name": "Search Series",
              "extra": [{"name": "search", "isRequired": true}, {"name": "skip"}]
            },
            {
              "type": "movie",
              "id": "required-genre",
              "extra": [{"name": "genre", "isRequired": true, "options": ["Action"]}]
            },
            {
              "type": "series",
              "id": "nuvio-row",
              "name": "Nuvio Row",
              "pageSize": 30,
              "showInHome": false,
              "extraRequired": ["genre"],
              "extraSupported": ["genre", "skip"]
            },
            {
              "type": "movie",
              "id": "with-default",
              "name": "With Default",
              "extra": [{"name": "genre", "options": ["Action"], "default": "Action"}]
            }
          ],
          "behaviorHints": {"configurable": true, "p2p": true}
        }
    """.trimIndent()

    @Test
    fun parse_readsCoreFieldsAndResolvesRelativeLogo() {
        val manifest = AddonManifestParser.parse(manifestUrl, fullManifest)
        assertEquals("org.example.addon", manifest.id)
        assertEquals("Example Add-on", manifest.name)
        assertEquals("1.2.3", manifest.version)
        assertEquals("Test add-on", manifest.description)
        assertEquals("https://addon.test/addon/logo.png", manifest.logo)
        assertEquals(listOf("movie", "series"), manifest.types)
        assertEquals(listOf("tt"), manifest.idPrefixes)
        assertEquals(manifestUrl, manifest.manifestUrl)
        assertEquals("https://addon.test/addon", manifest.baseUrl)
        assertNull(manifest.manifestQuery)
        assertTrue(manifest.behaviorHints.configurable)
        assertTrue(manifest.behaviorHints.p2p)
        assertFalse(manifest.behaviorHints.configurationRequired)
        assertFalse(manifest.behaviorHints.adult)
    }

    @Test
    fun parse_resourcesSupportStringsAndObjects() {
        val manifest = AddonManifestParser.parse(manifestUrl, fullManifest)
        assertEquals(7, manifest.resources.size)

        // String resource inherits manifest-level types; idPrefixes stay null so the manifest list applies.
        val meta = manifest.resource(AddonResourceName.META)!!
        assertEquals(listOf("movie", "series"), meta.types)
        assertNull(meta.idPrefixes)

        // Object resource overrides types and idPrefixes.
        val stream = manifest.resource(AddonResourceName.STREAM)!!
        assertEquals(listOf("movie"), stream.types)
        assertEquals(listOf("tt", "kitsu"), stream.idPrefixes)

        assertTrue(manifest.hasResource(AddonResourceName.CATALOG))
        assertTrue(manifest.hasResource(AddonResourceName.SUBTITLES))
        assertTrue(manifest.hasResource(AddonResourceName.PLAYER))
        assertTrue(manifest.hasResource(AddonResourceName.LIBRARY))
        assertFalse(manifest.hasResource(AddonResourceName.OTHER))
        assertEquals(listOf("movie", "series"), manifest.resource(AddonResourceName.PLAYER)?.types)
    }

    @Test
    fun parse_catalogsAndExtras() {
        val manifest = AddonManifestParser.parse(manifestUrl, fullManifest)
        assertEquals(5, manifest.catalogs.size)

        val top = manifest.catalogs[0]
        assertEquals("movie", top.type)
        assertEquals("top", top.id)
        assertEquals("Top Movies", top.name)
        assertEquals(2, top.extra.size)
        assertEquals(listOf("Action", "Drama"), top.extra[0].options)
        assertFalse(top.extra[0].isRequired)
        assertFalse(top.extra[1].isRequired)
        assertTrue(top.supportsSkip)
        assertFalse(top.supportsSearch)
        assertTrue(top.eligibleForHome)
        assertFalse(top.eligibleForSearch)

        val search = manifest.catalogs[1]
        assertEquals(setOf("search"), search.requiredExtraNames)
        assertEquals(setOf("search", "skip"), search.allExtraNames)
        assertTrue(search.supportsSearch)
        assertFalse(search.eligibleForHome)
        assertTrue(search.eligibleForSearch)

        val requiredGenre = manifest.catalogs[2]
        assertEquals("required-genre", requiredGenre.name)
        assertFalse(requiredGenre.eligibleForHome)
        assertFalse(requiredGenre.eligibleForSearch)
        assertTrue(requiredGenre.requiredExtraNames.contains("genre"))

        val nuvioRow = manifest.catalogs[3]
        assertEquals(30, nuvioRow.pageSize)
        assertEquals(false, nuvioRow.showInHome)
        assertEquals(setOf("genre"), nuvioRow.requiredExtraNames)
        assertEquals(setOf("genre", "skip"), nuvioRow.allExtraNames)
        assertFalse(nuvioRow.eligibleForHome)
        assertFalse(nuvioRow.eligibleForSearch)

        val withDefault = manifest.catalogs[4]
        assertEquals("Action", withDefault.extra.first().defaultValue)
        assertTrue(withDefault.eligibleForHome)
    }

    @Test
    fun matcher_matchesTypesAndIdPrefixesPerResource() {
        val manifest = AddonManifestParser.parse(manifestUrl, fullManifest)

        assertTrue(AddonMatcher.matches(manifest, AddonResourceName.STREAM, "movie", "tt1234567"))
        assertTrue(AddonMatcher.matches(manifest, AddonResourceName.STREAM, "movie", "kitsu:42"))
        assertFalse(AddonMatcher.matches(manifest, AddonResourceName.STREAM, "series", "tt1234567"))
        assertFalse(AddonMatcher.matches(manifest, AddonResourceName.STREAM, "movie", "tmdb:99"))

        // META has no resource-level prefixes, so the manifest-level ["tt"] applies.
        assertTrue(AddonMatcher.matches(manifest, AddonResourceName.META, "movie", "tt1234567"))
        assertTrue(AddonMatcher.matches(manifest, AddonResourceName.META, "series", "tt0903747:1:1"))
        assertFalse(AddonMatcher.matches(manifest, AddonResourceName.META, "movie", "mm:abc"))
        assertFalse(AddonMatcher.matches(manifest, AddonResourceName.META, "tv", "tt1234567"))

        // Resource that does not exist never matches.
        assertFalse(AddonMatcher.matches(manifest, AddonResourceName.OTHER, "movie", "tt1"))
    }

    @Test
    fun matcher_withoutAnyPrefixesMatchesEveryId() {
        val manifest = AddonManifestParser.parse(
            manifestUrl,
            """{"id":"a","name":"A","version":"1","types":["movie"],"resources":["stream"],"catalogs":[]}""",
        )
        assertTrue(AddonMatcher.matches(manifest, AddonResourceName.STREAM, "movie", "anything"))
        assertFalse(AddonMatcher.matches(manifest, AddonResourceName.STREAM, "series", "anything"))
    }

    @Test
    fun capabilities_andLimitations_reportUnsupportedProtocolFeatures() {
        val manifest = AddonManifestParser.parse(manifestUrl, fullManifest)
        val caps = AddonManifestParser.capabilities(manifest)
        assertTrue(caps.containsAll(listOf(
            ProviderCapability.CATALOG,
            ProviderCapability.HOME,
            ProviderCapability.SEARCH,
            ProviderCapability.META,
            ProviderCapability.STREAM,
            ProviderCapability.SUBTITLES,
            ProviderCapability.TRACKING,
            ProviderCapability.LIBRARY,
            ProviderCapability.P2P,
            ProviderCapability.CONFIG,
        )))
        assertEquals(10, caps.size)

        val limitations = AddonManifestParser.limitations(manifest)
        assertEquals(3, limitations.size)
        assertTrue(limitations.any { it.contains("player") })
        assertTrue(limitations.any { it.contains("library") })
        assertTrue(limitations.any { it.contains("P2P") })

        val minimal = AddonManifestParser.parse(
            manifestUrl,
            """{"id":"b","name":"B","version":"2","types":["movie"],"resources":["stream"],"catalogs":[]}""",
        )
        val minimalCaps = AddonManifestParser.capabilities(minimal)
        assertEquals(setOf(ProviderCapability.STREAM), minimalCaps)
        assertTrue(AddonManifestParser.limitations(minimal).isEmpty())
    }

    @Test
    fun validationWarnings_listsMissingOptionalFields() {
        val empty = AyzalJson.parseToJsonElement("{}") as JsonObject
        assertEquals(5, AddonManifestParser.validationWarnings(empty).size)

        val full = AyzalJson.parseToJsonElement(fullManifest) as JsonObject
        assertTrue(AddonManifestParser.validationWarnings(full).isEmpty())
    }

    @Test
    fun parse_rejectsInvalidManifests() {
        fun failsWith(payload: String, expectedMessage: String) {
            val error = runCatching { AddonManifestParser.parse(manifestUrl, payload) }.exceptionOrNull()
            assertTrue("Expected AddonManifestException but got $error", error is AddonManifestException)
            assertEquals(expectedMessage, error?.message)
        }
        failsWith("not json at all", "Manifest is not valid JSON")
        failsWith("[1,2,3]", "Manifest is not a JSON object")
        failsWith("""{"name":"No id","version":"1"}""", "Manifest is missing 'id'")
        failsWith("""{"id":"a","version":"1"}""", "Manifest is missing 'name'")
        failsWith("""{"id":"a","name":"A"}""", "Manifest is missing 'version'")
    }

    @Test
    fun parse_toleratesUnknownFieldsAndStringExtras() {
        val manifest = AddonManifestParser.parse(
            manifestUrl,
            """
            {
              "id": "a", "name": "A", "version": "1", "futureField": {"x": 1},
              "types": ["movie"], "resources": ["catalog"],
              "catalogs": [{"type": "movie", "id": "c1", "name": "C1", "extra": ["search", "skip"], "unknown": true}]
            }
            """.trimIndent(),
        )
        assertEquals(listOf("search", "skip"), manifest.catalogs[0].extra.map { it.name })
        assertTrue(manifest.catalogs[0].eligibleForSearch)
        assertTrue(manifest.catalogs[0].eligibleForHome)
    }
}
