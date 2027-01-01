package app.ayzal.core.util

import java.util.Locale

/**
 * Title normalisation and fuzzy matching shared by search ranking, duplicate detection
 * and CloudStream provider matching.
 */
object TextNormalizer {
    private val NOISE_WORDS = setOf(
        "download", "watch", "online", "free", "full", "movie", "movies", "series", "show", "hd",
        "4k", "2160p", "1080p", "720p", "480p", "360p", "uhd", "fhd", "web", "dl", "webdl",
        "webrip", "bluray", "brrip", "bdrip", "dvdrip", "hdrip", "camrip", "hevc", "x264", "x265",
        "10bit", "dual", "audio", "multi", "dubbed", "subbed", "esub", "esubs", "hq", "org",
    )
    private val STOP_WORDS = setOf(
        "the", "of", "our", "all", "a", "an", "in", "to", "for", "and", "my", "your", "is", "on", "at", "by",
    )
    private val YEAR_REGEX = Regex("""\b(19|20)\d{2}\b""")
    private val QUALITY_REGEX = Regex(
        """\b(2160p|1440p|1080p|720p|480p|360p|4k|uhd|fhd|hdr|hdr10|10bit|hevc|x264|x265|web-?dl|web-?rip|bluray|brrip|bdrip|dvdrip|dual[\s-]?audio|multi[\s-]?audio)\b""",
    )
    private val EPISODE_REGEX = Regex("""\bs\d{1,2}\s?e\d{1,2}\b""")

    fun normalize(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N} ]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    /** Strips release year, quality tags, season/episode markers and punctuation. */
    fun cleanQuery(raw: String): String {
        var t = raw.trim().lowercase(Locale.US).replace(Regex("""\s+"""), " ")
        t = YEAR_REGEX.replace(t, " ")
        t = QUALITY_REGEX.replace(t, " ")
        t = EPISODE_REGEX.replace(t, " ")
        t = Regex("""\bseason\s+\d{1,2}\b""").replace(t, " ")
        t = Regex("""\bepisode\s+\d{1,3}\b""").replace(t, " ")
        t = Regex("""[^\p{L}\p{N}]+""").replace(t, " ")
        return t.trim().replace(Regex("""\s+"""), " ")
    }

    /** Query variants tried against CloudStream providers (raw, cleaned, short, SxxExx). */
    fun searchVariants(query: String, season: Int? = null, episode: Int? = null): List<String> {
        val raw = query.trim().replace(Regex("""\s+"""), " ")
        val clean = cleanQuery(raw)
        val stops = STOP_WORDS
        val short = clean.split(" ").filter { it.isNotEmpty() && it !in stops }.take(3).joinToString(" ")
        val out = LinkedHashSet<String>()
        if (raw.isNotEmpty()) out.add(raw)
        if (clean.isNotEmpty() && !clean.equals(raw, ignoreCase = true)) out.add(clean)
        if (short.isNotEmpty() && short != clean) out.add(short)
        if (season != null && episode != null && clean.isNotEmpty()) {
            out.add("$clean S${"%02d".format(season)}E${"%02d".format(episode)}")
        }
        val beforeColon = raw.substringBefore(":").trim()
        if (beforeColon.length >= 4 && beforeColon != raw) out.add(beforeColon)
        return out.take(4).toList().ifEmpty { listOf(raw) }
    }

    fun yearOf(text: String?): Int? = text?.let { YEAR_REGEX.find(it)?.value?.toIntOrNull() }

    /** 0..1 similarity used to rank provider search hits against a requested title. */
    fun scoreMatch(query: String, candidate: String, year: Int? = null): Double {
        val a = normalize(query)
        val bRaw = normalize(candidate)
        if (a.isEmpty() || bRaw.isEmpty()) return 0.0
        if (a == bRaw) return 1.0

        val qTokens = a.split(" ").filter { it.isNotEmpty() }
        val cTokensRaw = bRaw.split(" ").filter { it.isNotEmpty() }
        val cTokensClean = cTokensRaw.filter {
            it !in NOISE_WORDS && !Regex("""^s\d{1,2}(e\d{1,2})?$""").matches(it) && !Regex("""^(19|20)\d{2}$""").matches(it)
        }.ifEmpty { cTokensRaw }
        val b = cTokensClean.joinToString(" ")

        if (a == b) return if (year != null && bRaw.contains(year.toString())) 0.99 else 0.96

        val qSet = qTokens.toSet()
        val cSet = cTokensClean.toSet()
        val overlap = qSet.intersect(cSet).size.toDouble()
        val recall = overlap / qSet.size
        var score = when {
            " $b ".contains(" $a ") -> 0.90
            b.startsWith(a) || a.startsWith(b) -> 0.86
            else -> recall * 0.85
        }
        val qDistinct = qSet.filter { it !in STOP_WORDS }.ifEmpty { qSet }
        val cDistinct = cSet.filter { it !in STOP_WORDS }.ifEmpty { cSet }
        val dOverlap = qDistinct.intersect(cDistinct).size.toDouble()
        if (dOverlap > 0) {
            val dRecall = dOverlap / qDistinct.size
            val dJaccard = dOverlap / maxOf(1, minOf(qDistinct.size, cDistinct.size))
            score = maxOf(score, dRecall * 0.85, dJaccard * 0.72)
        }
        val extra = (cSet - qSet).size
        if (extra > 0 && score < 0.96) score -= minOf(0.25, extra * 0.04)
        if (year != null && bRaw.contains(year.toString())) score += 0.08
        return score.coerceIn(0.0, 1.0)
    }
}
