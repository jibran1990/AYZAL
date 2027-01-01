package app.ayzal.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun normalize_lowercasesAndStripsPunctuation() {
        assertEquals("the matrix", TextNormalizer.normalize("The Matrix!"))
        assertEquals("spider man no way home", TextNormalizer.normalize("Spider-Man: No Way Home"))
        assertEquals("amélie", TextNormalizer.normalize("  Amélie  "))
    }

    @Test
    fun cleanQuery_stripsYearQualityAndEpisodeTags() {
        assertEquals("the dark knight", TextNormalizer.cleanQuery("The Dark Knight 2008 1080p BluRay x264"))
        assertEquals("breaking bad", TextNormalizer.cleanQuery("Breaking.Bad.S01E01.720p.WEB-DL"))
        assertEquals("interstellar", TextNormalizer.cleanQuery("Interstellar (2014) 2160p UHD HDR"))
        assertEquals("friends", TextNormalizer.cleanQuery("Friends Season 04 Episode 12"))
    }

    @Test
    fun searchVariants_buildsBoundedUsefulVariants() {
        val variants = TextNormalizer.searchVariants("The Lord of the Rings: The Fellowship of the Ring 2001 1080p", 1, 2)
        assertTrue(variants.isNotEmpty())
        assertTrue(variants.size <= 4)
        // Raw query is always tried first.
        assertEquals("The Lord of the Rings: The Fellowship of the Ring 2001 1080p", variants.first())
        // A cleaned / shortened variant is included.
        assertTrue(variants.any { it.contains("lord") && !it.contains("1080p") })
        // SxxExx variant built from the cleaned title.
        assertTrue(variants.any { it.endsWith("S01E02") })
        assertFalse(variants.any { it.isBlank() })
    }

    @Test
    fun searchVariants_neverEmptyForBlankQuery() {
        assertEquals(listOf(""), TextNormalizer.searchVariants("   "))
    }

    @Test
    fun yearOf_extractsFourDigitYear() {
        assertEquals(2010, TextNormalizer.yearOf("2010"))
        assertEquals(1999, TextNormalizer.yearOf("1999–2003"))
        assertEquals(null, TextNormalizer.yearOf("S1 E2"))
        assertEquals(null, TextNormalizer.yearOf(null))
    }

    @Test
    fun scoreMatch_exactAndFuzzy() {
        assertEquals(1.0, TextNormalizer.scoreMatch("Inception", "Inception"), 0.0001)
        val noisy = TextNormalizer.scoreMatch("Inception", "Inception 2010 1080p BluRay x264")
        assertTrue("noisy score was $noisy", noisy >= 0.9)
        val partial = TextNormalizer.scoreMatch("Breaking Bad", "Breaking Bad Complete Series")
        assertTrue("partial score was $partial", partial >= 0.7)
        val unrelated = TextNormalizer.scoreMatch("Inception", "The Notebook")
        assertTrue("unrelated score was $unrelated", unrelated < 0.3)
        assertTrue(TextNormalizer.scoreMatch("Dark", "Dark 2017") > TextNormalizer.scoreMatch("Dark", "Dark City"))
        assertEquals(0.0, TextNormalizer.scoreMatch("", "Anything"), 0.0001)
    }

    @Test
    fun topicSanity() {
        // NotNull is just used to confirm JUnit assertions work in this module.
        assertNotNull(TextNormalizer.searchVariants("Dark"))
    }
}
