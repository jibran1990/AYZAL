package app.ayzal.provider.manager

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.database.CatalogConfigStore
import app.ayzal.database.HomeRowConfig
import app.ayzal.provider.cloudstream.CloudstreamEngine
import app.ayzal.provider.stremio.AddonResourceName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class CatalogPage(
    val items: List<UnifiedMedia> = emptyList(),
    val hasMore: Boolean = false,
    val errors: List<String> = emptyList(),
    val fromStaleCache: Boolean = false,
)

data class CatalogRow(
    val config: HomeRowConfig,
    val page: CatalogPage = CatalogPage(),
    val loading: Boolean = false,
)

/**
 * Fetches provider catalogues for the Home screen with bounded concurrency, page-0 caching and
 * stale-cache fallback. A failing provider produces an error on its own row only.
 */
class CatalogEngine(
    private val providerManager: UnifiedProviderManager,
    private val cloudstreamEngine: CloudstreamEngine,
    private val configStore: CatalogConfigStore,
) {
    private data class CacheEntry(val page: CatalogPage, val at: Long)

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val cacheTtlMs = 5 * 60_000L
    private var lastReconcileAt = 0L

    /** All Home rows the currently installed providers offer (before user enable/disable/order). */
    suspend fun availableHomeRows(): List<HomeRowConfig> {
        val rows = ArrayList<HomeRowConfig>()
        val addons = providerManager.allAddonClients()
        for (client in addons) {
            val entity = providerManager.entity(client.providerId) ?: continue
            for (catalog in client.manifest.catalogs) {
                if (!catalog.eligibleForHome) continue
                if (!client.manifest.hasResource(AddonResourceName.CATALOG)) continue
                val defaults = catalog.extra
                    .filter { !it.isRequired && !it.defaultValue.isNullOrBlank() }
                    .associate { it.name to it.defaultValue!! }
                rows.add(
                    HomeRowConfig(
                        key = HomeRowConfig.keyOf(client.providerId, catalog.type, catalog.id),
                        title = catalog.name,
                        providerId = client.providerId,
                        providerName = client.providerName,
                        ecosystem = entity.ecosystem,
                        mediaType = catalog.type,
                        catalogId = catalog.id,
                        extras = defaults,
                        kind = HomeRowConfig.KIND_ADDON,
                    ),
                )
            }
        }
        for (api in cloudstreamEngine.providers()) {
            val name = try {
                api.name
            } catch (_: Throwable) {
                continue
            }
            rows.add(
                HomeRowConfig(
                    key = "cloudstream:$name|home|$name",
                    title = name,
                    providerId = "cloudstream:$name",
                    providerName = name,
                    ecosystem = Ecosystem.CLOUDSTREAM.name,
                    mediaType = "mixed",
                    catalogId = name,
                    kind = HomeRowConfig.KIND_CLOUDSTREAM,
                ),
            )
        }
        return rows
    }

    /** Reconciles stored row configuration with installed providers; returns the merged list. */
    suspend fun reconcile(force: Boolean = false): List<HomeRowConfig> {
        val now = System.currentTimeMillis()
        if (!force && now - lastReconcileAt < 30_000L) return configStore.current()
        lastReconcileAt = now
        return configStore.reconcile(availableHomeRows())
    }

    suspend fun enabledRows(): List<HomeRowConfig> = reconcile().filter { it.enabled }

    /** Loads page 0 for all enabled rows concurrently (bounded to 4 requests at once). */
    suspend fun loadHome(forceRefresh: Boolean = false): List<CatalogRow> = withContext(Dispatchers.Default) {
        val rows = enabledRows()
        val gate = Semaphore(4)
        coroutineScope {
            rows.map { row ->
                async {
                    gate.withPermit {
                        val cached = cache[row.key]
                        val now = System.currentTimeMillis()
                        if (!forceRefresh && cached != null && now - cached.at < cacheTtlMs) {
                            return@withPermit CatalogRow(row, cached.page)
                        }
                        try {
                            val page = fetchPage(row, 0)
                            cache[row.key] = CacheEntry(page, now)
                            CatalogRow(row, page)
                        } catch (t: Throwable) {
                            if (cached != null) {
                                CatalogRow(row, cached.page.copy(fromStaleCache = true, errors = listOf(t.message ?: "Refresh failed")))
                            } else {
                                CatalogRow(row, CatalogPage(errors = listOf(t.message ?: "Failed to load")))
                            }
                        }
                    }
                }
            }.awaitAll()
        }
    }

    suspend fun loadMore(row: HomeRowConfig, page: Int): CatalogPage = withContext(Dispatchers.IO) {
        try {
            fetchPage(row, page)
        } catch (t: Throwable) {
            CatalogPage(errors = listOf(t.message ?: "Failed to load page"))
        }
    }

    private suspend fun fetchPage(row: HomeRowConfig, page: Int): CatalogPage {
        return when (row.kind) {
            HomeRowConfig.KIND_CLOUDSTREAM -> {
                val started = System.currentTimeMillis()
                val items = cloudstreamEngine.homeRow(row.catalogId, page = page + 1)
                if (items.isEmpty() && page == 0) {
                    providerManager.recordFailure(row.providerId, row.providerName, "catalogue ${row.title}", System.currentTimeMillis() - started, "No items returned")
                } else {
                    providerManager.recordSuccess(row.providerId, "catalogue ${row.title}", System.currentTimeMillis() - started)
                }
                CatalogPage(items = items, hasMore = items.size >= 20)
            }
            else -> {
                val client = providerManager.addonClient(row.providerId)
                    ?: return CatalogPage(errors = listOf("Add-on is not loaded"))
                val catalogDef = client.manifest.catalogs.firstOrNull { it.id == row.catalogId && it.type == row.mediaType }
                val pageSize = catalogDef?.pageSize?.coerceIn(1, 100) ?: 20
                val extras = LinkedHashMap(row.extras)
                if (page > 0) extras["skip"] = (page * pageSize).toString()
                val started = System.currentTimeMillis()
                val items = client.catalog(row.mediaType, row.catalogId, extras)
                providerManager.recordSuccess(client.providerId, "catalogue ${row.title}", System.currentTimeMillis() - started)
                CatalogPage(items = items, hasMore = items.size >= pageSize)
            }
        }
    }

    fun invalidateCache() {
        cache.clear()
        lastReconcileAt = 0L
    }

    fun cachedRow(key: String): CatalogPage? = cache[key]?.page
}

/** Parses a media type filter safely. */
fun mediaTypeOrNull(raw: String?): MediaType? {
    if (raw.isNullOrBlank() || raw == "mixed") return null
    return MediaType.fromKey(raw)
}
