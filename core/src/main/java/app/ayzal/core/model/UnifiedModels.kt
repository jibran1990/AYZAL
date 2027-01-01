package app.ayzal.core.model

/** Content type used across every provider ecosystem. */
enum class MediaType(val key: String) {
    MOVIE("movie"),
    SERIES("series"),
    CHANNEL("tv"),
    OTHER("other");

    val isSeriesLike: Boolean get() = this == SERIES

    companion object {
        fun fromKey(raw: String?): MediaType = when (raw?.lowercase()) {
            "movie" -> MOVIE
            "series", "anime", "show", "ova" -> SERIES
            "tv", "channel", "live" -> CHANNEL
            else -> OTHER
        }
    }
}

/** The three provider ecosystems AYZAL unifies. */
enum class Ecosystem(val label: String, val badge: String) {
    NUVIO("Nuvio", "N"),
    STREMIO("Stremio", "S"),
    CLOUDSTREAM("CloudStream", "CS"),
}

data class UnifiedCredit(
    val name: String,
    val character: String? = null,
    val photo: String? = null,
)

data class UnifiedEpisode(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val overview: String? = null,
    val thumbnail: String? = null,
    val released: String? = null,
    val runtime: String? = null,
    val available: Boolean = true,
    val rating: Double? = null,
)

/** One title, as delivered by any provider. Provider ids are always preserved. */
data class UnifiedMedia(
    val id: String,
    val title: String,
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val landscapePoster: String? = null,
    val description: String? = null,
    val releaseYear: Int? = null,
    val releaseInfo: String? = null,
    val genres: List<String> = emptyList(),
    val rating: Double? = null,
    val runtime: String? = null,
    val mediaType: MediaType = MediaType.MOVIE,
    val providerId: String,
    val providerName: String = "",
    val ecosystem: Ecosystem = Ecosystem.STREMIO,
    val externalIds: Map<String, String> = emptyMap(),
    val certification: String? = null,
    val cast: List<UnifiedCredit> = emptyList(),
    val director: List<String> = emptyList(),
    val writer: List<String> = emptyList(),
    val country: String? = null,
    val language: String? = null,
    val status: String? = null,
    val episodes: List<UnifiedEpisode> = emptyList(),
    val trailerYtId: String? = null,
    val defaultVideoId: String? = null,
    /** True when this item came from a deep CloudStream provider match rather than a catalogue row. */
    val fromProviderSearch: Boolean = false,
) {
    val imdbId: String? get() = externalIds["imdb"] ?: id.takeIf { it.startsWith("tt") }?.substringBefore(":")
    val tmdbId: String? get() = externalIds["tmdb"]

    /** Stable key used for de-duplication across add-ons. */
    val dedupeKey: String
        get() = imdbId?.let { "$it:$mediaType" }
            ?: "${mediaType.key}:${app.ayzal.core.util.TextNormalizer.normalize(title)}:${releaseYear ?: ""}"

    fun displayYear(): String = releaseYear?.toString() ?: releaseInfo?.take(4) ?: ""

    fun seasons(): List<Int> = episodes.map { it.season }.distinct().sorted()

    fun episodesOf(season: Int): List<UnifiedEpisode> =
        episodes.filter { it.season == season }.sortedBy { it.episode }
}

enum class StreamType(val label: String) {
    HLS("HLS"),
    DASH("DASH"),
    HTTP("Direct"),
    MAGNET("P2P"),
    YOUTUBE("YouTube"),
    OTHER("Other"),
}

data class UnifiedSubtitle(
    val language: String,
    val displayName: String? = null,
    val url: String,
    val mimeType: String? = null,
    val format: String? = null,
    val id: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

data class UnifiedStream(
    val id: String,
    val providerId: String,
    val providerName: String,
    val ecosystem: Ecosystem,
    val sourceName: String,
    val url: String,
    val requestHeaders: Map<String, String> = emptyMap(),
    val responseHeaders: Map<String, String> = emptyMap(),
    val mimeType: String? = null,
    val quality: String? = null,
    val streamType: StreamType = StreamType.OTHER,
    val subtitles: List<UnifiedSubtitle> = emptyList(),
    val audioTracks: List<String> = emptyList(),
    val description: String? = null,
    val filename: String? = null,
    val videoSize: Long? = null,
    val videoHash: String? = null,
    val bingeGroup: String? = null,
    val notWebReady: Boolean = false,
    val externalUrl: String? = null,
) {
    /**
     * Streams AYZAL can hand straight to Media3. External web links (`externalUrl`) and
     * YouTube / magnet entries are listed for the user but are not played by Media3.
     */
    val isDirectlyPlayable: Boolean
        get() = externalUrl == null &&
            (streamType == StreamType.HLS || streamType == StreamType.DASH ||
                streamType == StreamType.HTTP || streamType == StreamType.OTHER) &&
            (url.startsWith("http://") || url.startsWith("https://"))
}
