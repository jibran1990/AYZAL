package app.ayzal.provider.manager

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.provider.cloudstream.CloudstreamEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class SearchGroup(
    val providerId: String,
    val providerName: String,
    val ecosystem: Ecosystem,
    val items: List<UnifiedMedia>,
)

data class SearchOutcome(
    val query: String = "",
    val groups: List<SearchGroup> = emptyList(),
    val combined: List<UnifiedMedia> = emptyList(),
    val errors: List<String> = emptyList(),
    val tookMs: Long = 0,
) {
    val isEmpty: Boolean get() = combined.isEmpty()
}

/**
 * Unified search across Nuvio add-ons, Stremio add-ons and CloudStream extensions.
 * Providers run concurrently with individual timeouts, so a slow provider never blocks others.
 */
class SearchEngine(
    private val providerManager: UnifiedProviderManager,
    private val cloudstreamEngine: CloudstreamEngine,
) {
    suspend fun search(
        query: String,
        typeFilter: MediaType? = null,
        providerFilter: String? = null,
        includeAddons: Boolean = true,
        includeCloudstream: Boolean = true,
    ): SearchOutcome = withContext(Dispatchers.Default) {
        val q = query.trim()
        if (q.length < 2) return@withContext SearchOutcome(query = q)
        val started = System.currentTimeMillis()
        val errors = java.util.concurrent.CopyOnWriteArrayList<String>()
        val addonGroups = if (includeAddons) searchAddons(q, typeFilter, providerFilter, errors) else emptyList()
        val csGroups = if (includeCloudstream) searchCloudstream(q, providerFilter, errors) else emptyList()

        // Group order follows the provider manager's order: add-ons first, then extensions.
        val groups = addonGroups + csGroups
        val combined = combine(groups)
        SearchOutcome(
            query = q,
            groups = groups,
            combined = combined,
            errors = errors.toList(),
            tookMs = System.currentTimeMillis() - started,
        )
    }

    private suspend fun searchAddons(
        query: String,
        typeFilter: MediaType?,
        providerFilter: String?,
        errors: MutableList<String>,
    ): List<SearchGroup> {
        val clients = providerManager.enabledAddonClients().filter { providerFilter == null || it.providerId == providerFilter }
        if (clients.isEmpty()) return emptyList()
        val gate = Semaphore(6)
        return coroutineScope {
            clients.map { client ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val started = System.currentTimeMillis()
                        val catalogs = client.manifest.catalogs
                            .filter { it.eligibleForSearch }
                            .filter { typeFilter == null || it.type == typeFilter.key }
                        if (catalogs.isEmpty() || !client.supports(app.ayzal.provider.stremio.AddonResourceName.CATALOG, catalogs.first().type, "search")) {
                            return@withPermit null
                        }
                        val items = LinkedHashMap<String, UnifiedMedia>()
                        var anyOk = false
                        var lastError: String? = null
                        for (catalog in catalogs) {
                            try {
                                client.search(catalog.type, catalog.id, query).forEach { item ->
                                    if (!items.containsKey(item.id)) items[item.id] = item
                                }
                                anyOk = true
                            } catch (t: Throwable) {
                                lastError = t.message ?: "Search failed"
                                errors.add("${client.providerName}: $lastError")
                            }
                        }
                        val took = System.currentTimeMillis() - started
                        if (anyOk) {
                            providerManager.recordSuccess(client.providerId, "search '$query'", took)
                        } else if (lastError != null) {
                            providerManager.recordFailure(client.providerId, client.providerName, "search '$query'", took, lastError)
                        }
                        if (items.isEmpty()) null
                        else SearchGroup(client.providerId, client.providerName, client.ecosystem, items.values.toList())
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun searchCloudstream(
        query: String,
        providerFilter: String?,
        errors: MutableList<String>,
    ): List<SearchGroup> {
        val csFilter = when {
            providerFilter == null -> null
            providerFilter.startsWith("cloudstream:") -> providerFilter.removePrefix("cloudstream:")
            else -> return emptyList()
        }
        val started = System.currentTimeMillis()
        val items = try {
            cloudstreamEngine.deepSearch(query, providerFilter = csFilter)
        } catch (t: Throwable) {
            errors.add("CloudStream: ${t.message ?: "search failed"}")
            emptyList()
        }
        if (items.isEmpty()) return emptyList()
        // deepSearch returns results grouped in provider order.
        val groups = LinkedHashMap<String, MutableList<UnifiedMedia>>()
        for (item in items) {
            groups.getOrPut(item.providerId) { ArrayList() }.add(item)
        }
        providerManager.recordSuccess("cloudstream", "search '$query'", System.currentTimeMillis() - started)
        return groups.map { (providerId, list) ->
            SearchGroup(
                providerId = providerId,
                providerName = list.first().providerName,
                ecosystem = Ecosystem.CLOUDSTREAM,
                items = list,
            )
        }
    }

    private fun combine(groups: List<SearchGroup>): List<UnifiedMedia> {
        val out = LinkedHashMap<String, UnifiedMedia>()
        for (group in groups) {
            for (item in group.items) {
                val key = item.dedupeKey
                val existing = out[key]
                if (existing == null) {
                    out[key] = item
                } else {
                    out[key] = existing.copy(
                        poster = existing.poster ?: item.poster,
                        background = existing.background ?: item.background,
                        logo = existing.logo ?: item.logo,
                        description = existing.description ?: item.description,
                        releaseYear = existing.releaseYear ?: item.releaseYear,
                        releaseInfo = existing.releaseInfo ?: item.releaseInfo,
                        genres = existing.genres.ifEmpty { item.genres },
                        rating = existing.rating ?: item.rating,
                        externalIds = item.externalIds + existing.externalIds,
                    )
                }
            }
        }
        return out.values.toList()
    }
}
