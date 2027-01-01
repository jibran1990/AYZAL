package app.ayzal.provider.cloudstream

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle
import app.ayzal.core.util.TextNormalizer
import app.ayzal.provider.api.ProviderException
import app.ayzal.provider.api.StreamResult
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Executes CloudStream extensions and returns AYZAL unified models.
 * Every call into extension code is wrapped so a broken extension cannot crash the app.
 */
/** Resolves an IMDb id to title/year (implemented by provider-manager with Cinemeta). */
fun interface CloudstreamTitleResolver {
    suspend fun resolve(imdbId: String, mediaType: MediaType): ResolvedTitle?
}

data class ResolvedTitle(val title: String, val year: Int?)

class CloudstreamEngine(
    private val manager: CsPluginManager,
    private val titleResolver: CloudstreamTitleResolver? = null,
) {
    private val mapper = CloudstreamResultMapper()
    private val titleCache = ConcurrentHashMap<String, ResolvedTitle?>()

    fun providers(): List<MainAPI> = try {
        manager.getActiveProviders()
    } catch (_: Throwable) {
        emptyList()
    }

    fun providerNames(): List<String> = providers().map { it.name }

    fun providerByName(name: String): MainAPI? = providers().firstOrNull {
        try {
            it.name.equals(name, ignoreCase = true)
        } catch (_: Throwable) {
            false
        }
    }

    /* ------------------------------------ search ------------------------------------ */

    private suspend fun rawSearch(api: MainAPI, query: String): List<SearchResponse> {
        val primary = safe { api.search(query) }.orEmpty()
        if (primary.isNotEmpty()) return primary
        val paged = safe { api.search(query, 1)?.items }.orEmpty()
        if (paged.isNotEmpty()) return paged
        return safe { api.quickSearch(query) }.orEmpty()
    }

    suspend fun searchProvider(api: MainAPI, query: String, timeoutMs: Long = 8_000): List<UnifiedMedia> {
        val list = withTimeoutOrNull(timeoutMs) { rawSearch(api, query) }.orEmpty()
        return list.map { mapper.mediaFromSearch(api.name, it) }.distinctBy { it.id }
    }

    /**
     * Searches every enabled extension (optionally filtered to one provider) concurrently and
     * returns results grouped in provider order, ranked by title similarity inside each provider.
     */
    suspend fun deepSearch(
        query: String,
        providerFilter: String? = null,
        timeoutMs: Long = 8_000,
        maxPerProvider: Int = 12,
    ): List<UnifiedMedia> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val targets = providers().filter { providerFilter == null || it.name.equals(providerFilter, true) }
        if (targets.isEmpty()) return emptyList()
        val variants = TextNormalizer.searchVariants(q)
        val gate = Semaphore(8)
        val perProvider = coroutineScope {
            targets.map { api ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val hits = CopyOnWriteArrayList<SearchResponse>()
                        val seen = ConcurrentHashMap.newKeySet<String>()
                        coroutineScope {
                            val jobs = variants.map { variant ->
                                async {
                                    val list = withTimeoutOrNull(timeoutMs) { rawSearch(api, variant) }.orEmpty()
                                    for (item in list) {
                                        if (item.url.isNotBlank() && seen.add(item.url)) hits.add(item)
                                    }
                                }
                            }
                            withTimeoutOrNull(timeoutMs + 1_500) { jobs.awaitAll() }
                            jobs.forEach { it.cancel() }
                        }
                        val ranked = hits.map { item ->
                            val best = variants.maxOf { v -> TextNormalizer.scoreMatch(v, item.name) }
                            item to best
                        }.sortedByDescending { it.second }
                        val titles = HashSet<String>()
                        ranked.asSequence()
                            .filter { it.second >= 0.20 || ranked.size <= 5 }
                            .filter { titles.add(TextNormalizer.normalize(it.first.name)) }
                            .take(maxPerProvider)
                            .map { mapper.mediaFromSearch(api.name, it.first) }
                            .toList()
                    }
                }
            }.awaitAll()
        }
        return perProvider.flatten()
    }

    /* ---------------------------------- home rows ----------------------------------- */

    suspend fun homeRow(providerName: String, page: Int = 1, timeoutMs: Long = 12_000): List<UnifiedMedia> {
        val api = providerByName(providerName) ?: return emptyList()
        val item = withTimeoutOrNull(timeoutMs) {
            safe {
                val mp = api.mainPage.firstOrNull { it.data.isNotBlank() } ?: return@safe emptyList()
                val resp = api.getMainPage(page, MainPageRequest(mp.name, mp.data, mp.horizontalImages))
                resp?.items?.flatMap { it.list }.orEmpty().take(40)
            }.orEmpty()
        }.orEmpty()
        return item.map { mapper.mediaFromSearch(api.name, it) }.distinctBy { it.id }
    }

    /* ------------------------------- metadata / details ----------------------------- */

    suspend fun meta(csId: String, timeoutMs: Long = 8_000): UnifiedMedia? {
        val parsed = CloudstreamResultMapper.parseCsId(csId) ?: return null
        val api = providerByName(parsed.first) ?: return null
        val id = parsed.second
        val load = withTimeoutOrNull(timeoutMs) { safe { api.load(id) } } ?: return null
        return try {
            mapper.mediaFromLoad(api.name, csId, load)
        } catch (_: Throwable) {
            null
        }
    }

    /* ------------------------------------ streams ----------------------------------- */

    suspend fun streamsForCsId(id: String, timeoutMs: Long = 20_000): StreamResult {
        val parsed = CloudstreamResultMapper.parseCsId(id) ?: return StreamResult()
        val api = providerByName(parsed.first)
            ?: return StreamResult(errors = listOf(ProviderException("cloudstream:${parsed.first}", "Extension is not loaded")))
        return try {
            val dataUrl = resolveDataUrl(api, parsed.second)
            if (dataUrl == null) {
                StreamResult(errors = listOf(ProviderException("cloudstream:${api.name}", "${api.name}: no stream data for this item")))
            } else {
                fetchLinks(api, dataUrl, timeoutMs)
            }
        } catch (t: Throwable) {
            StreamResult(errors = listOf(ProviderException("cloudstream:${api.name}", t.message ?: "Stream extraction failed", t)))
        }
    }

    /**
     * Resolves streams for an IMDb-style id (movie `tt…` or series `tt…:S:E`) through every enabled
     * extension: title search -> ranked candidates -> load -> episode selection -> link extraction.
     */
    suspend fun streamsForImdb(
        imdbId: String,
        title: String? = null,
        year: Int? = null,
        mediaType: MediaType = MediaType.MOVIE,
        season: Int? = null,
        episode: Int? = null,
        providerFilter: String? = null,
        perProviderTimeoutMs: Long = 9_000,
        loadTimeoutMs: Long = 8_000,
        linksTimeoutMs: Long = 20_000,
    ): StreamResult {
        val isSeries = mediaType == MediaType.SERIES && season != null && episode != null
        val info = resolveTitle(imdbId, title, year, mediaType) ?: return StreamResult()
        val targets = providers().filter { providerFilter == null || it.name.equals(providerFilter, true) }
        if (targets.isEmpty()) return StreamResult()

        val gate = Semaphore(4)
        val partials = coroutineScope {
            targets.map { api ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        try {
                            resolveForProvider(api, imdbId, info.title, info.year, season, episode, isSeries, perProviderTimeoutMs, loadTimeoutMs, linksTimeoutMs)
                        } catch (t: Throwable) {
                            StreamResult(errors = listOf(ProviderException("cloudstream:${api.name}", t.message ?: "Extraction failed", t)))
                        }
                    }
                }
            }.awaitAll()
        }
        return merge(partials).let { merged ->
            merged.copy(streams = dedupeStreams(merged.streams), subtitles = merged.subtitles.distinctBy { it.url })
        }
    }

    private data class TitleInfo(val title: String, val year: Int?)

    private suspend fun resolveTitle(imdbId: String, title: String?, year: Int?, mediaType: MediaType): TitleInfo? {
        if (!title.isNullOrBlank()) return TitleInfo(title, year)
        val key = "${mediaType.key}:$imdbId"
        val cached = titleCache[key]
        val info = if (cached != null) cached else titleResolver?.resolve(imdbId, mediaType)?.also { titleCache[key] = it }
        return info?.let { TitleInfo(it.title, year ?: it.year) }
    }

    private suspend fun resolveForProvider(
        api: MainAPI,
        imdbId: String,
        title: String,
        year: Int?,
        season: Int?,
        episode: Int?,
        isSeries: Boolean,
        searchBudgetMs: Long,
        loadBudgetMs: Long,
        linksBudgetMs: Long,
    ): StreamResult {
        val variants = TextNormalizer.searchVariants(title, season, episode)
        val hits = CopyOnWriteArrayList<SearchResponse>()
        val seen = ConcurrentHashMap.newKeySet<String>()
        coroutineScope {
            val jobs = variants.map { q ->
                async(Dispatchers.IO) {
                    val list = withTimeoutOrNull(searchBudgetMs) { rawSearch(api, q) }.orEmpty()
                    for (item in list) if (item.url.isNotBlank() && seen.add(item.url)) hits.add(item)
                }
            }
            withTimeoutOrNull(searchBudgetMs + 1_000) { jobs.awaitAll() }
            jobs.forEach { it.cancel() }
        }
        if (hits.isEmpty()) return StreamResult()
        val scored = hits.map { it to maxOf(TextNormalizer.scoreMatch(title, it.name, year), TextNormalizer.scoreMatch(TextNormalizer.cleanQuery(title), it.name, year)) }
            .sortedByDescending { it.second }
        val candidates = scored.take(5).filter { it.second >= 0.24 }
        if (candidates.isEmpty()) return StreamResult()

        val loads = coroutineScope {
            candidates.map { (resp, _) ->
                async(Dispatchers.IO) {
                    val load = withTimeoutOrNull(loadBudgetMs) { safe { api.load(resp.url) } }
                    load?.let { resp to it }
                }
            }.awaitAll().filterNotNull()
        }
        if (loads.isEmpty()) return StreamResult()

        val dataUrls = LinkedHashSet<String>()
        for ((_, load) in loads) {
            val loadYear = load.year
            if (year != null && loadYear != null && kotlin.math.abs(loadYear - year) > 3) continue
            val data = if (isSeries) {
                val eps: List<Episode> = when (load) {
                    is TvSeriesLoadResponse -> load.episodes
                    is AnimeLoadResponse -> mapper.animeEpisodes(load)
                    else -> emptyList()
                }
                eps.firstOrNull { (it.season ?: 1) == season && it.episode == episode }?.data
                    ?: eps.firstOrNull { it.episode == episode }?.data
            } else {
                when (load) {
                    is MovieLoadResponse -> load.dataUrl
                    is LiveStreamLoadResponse -> load.dataUrl
                    is TvSeriesLoadResponse -> load.episodes.firstOrNull()?.data
                    is AnimeLoadResponse -> mapper.animeEpisodes(load).firstOrNull()?.data
                    else -> null
                }
            }
            if (!data.isNullOrBlank()) dataUrls.add(data)
            if (dataUrls.size >= 3) break
        }
        if (dataUrls.isEmpty()) return StreamResult()

        val results = coroutineScope {
            dataUrls.map { url ->
                async(Dispatchers.IO) {
                    try {
                        fetchLinks(api, url, linksBudgetMs)
                    } catch (t: Throwable) {
                        StreamResult(errors = listOf(ProviderException("cloudstream:${api.name}", t.message ?: "Extraction failed", t)))
                    }
                }
            }.awaitAll()
        }
        return merge(results)
    }

    private suspend fun resolveDataUrl(api: MainAPI, rawData: String): String? {
        if (!rawData.startsWith("http://") && !rawData.startsWith("https://")) return rawData
        val loaded = withTimeoutOrNull(4_000) { safe { api.load(rawData) } }
        return when (loaded) {
            is MovieLoadResponse -> loaded.dataUrl
            is LiveStreamLoadResponse -> loaded.dataUrl
            is TvSeriesLoadResponse -> loaded.episodes.firstOrNull()?.data
            is AnimeLoadResponse -> mapper.animeEpisodes(loaded).firstOrNull()?.data
            else -> rawData
        }
    }

    private suspend fun fetchLinks(api: MainAPI, dataUrl: String, budgetMs: Long): StreamResult {
        val links = CopyOnWriteArrayList<CloudLink>()
        val subs = CopyOnWriteArrayList<SubtitleFile>()
        withTimeoutOrNull(budgetMs) {
            try {
                api.loadLinks(
                    data = dataUrl,
                    isCasting = false,
                    subtitleCallback = { sub ->
                        try {
                            subs.add(sub)
                        } catch (_: Throwable) {
                        }
                    },
                    callback = { link ->
                        try {
                            // Map the library's ExtractorLink to the local CloudLink data class
                            val cloudLink = CloudLink(
                                url = link.url,
                                type = link.type.name.lowercase(),
                                name = link.name,
                                quality = link.quality,
                                referer = link.referer,
                                headers = link.headers,
                                source = link.source
                            )
                            links.add(cloudLink)
                        } catch (_: Throwable) {
                        }
                    },
                )
            } catch (t: Throwable) {
                CsStorage.log("loadLinks error (${api.name}): ${t.javaClass.simpleName}: ${t.message}")
            }
        }
        val streams = mapper.streamsFromLinks(api.name, links.toList(), subs.toList())
        val subtitles = subs.filter { it.url.startsWith("http") }.mapIndexed { idx, s ->
            UnifiedSubtitle(
                language = s.lang.ifBlank { "und" },
                displayName = s.lang.ifBlank { null },
                url = s.url,
                mimeType = CloudstreamResultMapper.mimeTypeOf(s.url),
                id = "cs-ep-sub-$idx",
            )
        }
        return StreamResult(streams = streams, subtitles = subtitles)
    }

    private fun merge(parts: List<StreamResult>): StreamResult = StreamResult(
        streams = parts.flatMap { it.streams },
        subtitles = parts.flatMap { it.subtitles },
        errors = parts.flatMap { it.errors },
    )

    private fun dedupeStreams(streams: List<UnifiedStream>): List<UnifiedStream> =
        streams.distinctBy { it.url }

    private suspend fun <T> safe(block: suspend () -> T): T? = try {
        block()
    } catch (_: Throwable) {
        null
    }
}
