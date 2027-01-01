package app.ayzal.provider.manager

import app.ayzal.core.model.Ecosystem
import app.ayzal.database.ProviderDao
import app.ayzal.database.ProviderEntity
import app.ayzal.network.AyzalHttp
import app.ayzal.provider.api.ProviderCapability
import app.ayzal.provider.api.ProviderDescriptor
import app.ayzal.provider.api.ProviderHealth
import app.ayzal.provider.api.ProviderStatus
import app.ayzal.provider.cloudstream.CsInstalledPlugin
import app.ayzal.provider.cloudstream.CsPluginManager
import app.ayzal.provider.cloudstream.CsRemotePlugin
import app.ayzal.provider.cloudstream.CsStorage
import app.ayzal.provider.nuvio.NuvioAddonClient
import app.ayzal.provider.nuvio.NuvioAddonFactory
import app.ayzal.provider.stremio.AddonManifest
import app.ayzal.provider.stremio.AddonManifestParser
import app.ayzal.provider.stremio.AddonProtocolClient
import app.ayzal.provider.stremio.AddonUrls
import app.ayzal.provider.stremio.StremioAddonClient
import app.ayzal.provider.stremio.StremioResultMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * One manager for all three ecosystems: Nuvio add-ons, Stremio add-ons and CloudStream extensions.
 * Provider failures are recorded and isolated; none of these methods throw to callers.
 */
class UnifiedProviderManager(
    private val dao: ProviderDao,
    private val protocol: AddonProtocolClient,
    private val nuvioFactory: NuvioAddonFactory,
    private val cloudstream: CsPluginManager,
    private val logger: ProviderLogger,
) {
    private val addonClients = ConcurrentHashMap<String, StremioAddonClient>()

    val providers: Flow<List<ProviderStatus>> = dao.observeAll().map { list -> list.map { it.toStatus() } }

    /* ---------------------------------- bootstrap ---------------------------------- */

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        loadStoredAddons()
        try {
            cloudstream.loadAllEnabled()
        } catch (t: Throwable) {
            CsStorage.log("CloudStream loadAllEnabled failed: ${t.message}")
        }
        syncCloudstreamProviders()
    }

    private suspend fun loadStoredAddons() {
        addonClients.clear()
        for (entity in dao.getAll()) {
            if (entity.kind != KIND_ADDON) continue
            try {
                val manifest = AddonManifestParser.parse(entity.sourceUrl, entity.manifestJson)
                addonClients[entity.id] = buildClient(entity.ecosystem, entity.sourceUrl, manifest)
            } catch (t: Throwable) {
                logger.log(
                    ProviderLogEntry(
                        at = System.currentTimeMillis(), providerId = entity.id, providerName = entity.name,
                        action = "load", success = false, durationMs = 0, message = "Stored manifest unreadable: ${t.message}",
                    ),
                )
            }
        }
    }

    private fun buildClient(ecosystem: String, manifestUrl: String, manifest: AddonManifest): StremioAddonClient =
        if (ecosystem == Ecosystem.NUVIO.name) {
            NuvioAddonClient(manifestUrl, manifest, protocol)
        } else {
            StremioAddonClient(
                manifestUrl = manifestUrl,
                manifest = manifest,
                protocol = protocol,
                mapper = StremioResultMapper(Ecosystem.STREMIO),
                ecosystem = Ecosystem.STREMIO,
            )
        }

    /* ---------------------------------- add-ons ------------------------------------ */

    suspend fun addAddon(rawUrl: String, ecosystem: Ecosystem): Result<ProviderDescriptor> = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val manifestUrl = AddonUrls.normalizeManifestUrl(rawUrl)
        if (manifestUrl.isBlank() || !(manifestUrl.startsWith("http://") || manifestUrl.startsWith("https://"))) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid add-on manifest URL"))
        }
        val id = "addon:$manifestUrl"
        if (dao.getById(id) != null) {
            return@withContext Result.failure(IllegalStateException("This add-on is already installed"))
        }
        try {
            val manifest = protocol.fetchManifest(manifestUrl)
            val client = buildClient(ecosystem.name, manifestUrl, manifest)
            addonClients[id] = client
            val nextOrder = (dao.getAll().maxOfOrNull { it.orderIndex } ?: -1) + 1
            val warnings = AddonManifestParser.validationWarnings(manifest.raw)
            val compat = (warnings + AddonManifestParser.limitations(manifest)).joinToString("; ").takeIf { it.isNotBlank() }
            val entity = ProviderEntity(
                id = id,
                ecosystem = ecosystem.name,
                kind = KIND_ADDON,
                name = manifest.name,
                version = manifest.version,
                description = manifest.description.takeIf { it.isNotBlank() },
                logo = manifest.logo,
                sourceUrl = manifestUrl,
                manifestJson = manifest.raw.toString(),
                enabled = true,
                orderIndex = nextOrder,
                installedAt = System.currentTimeMillis(),
                lastCheckedAt = System.currentTimeMillis(),
                capabilities = AddonManifestParser.capabilities(manifest).joinToString(",") { it.name },
                compatibility = compat,
            )
            dao.upsert(entity)
            logger.log(
                ProviderLogEntry(
                    at = System.currentTimeMillis(), providerId = id, providerName = manifest.name,
                    action = "install", success = true, durationMs = System.currentTimeMillis() - started,
                    message = "${manifest.catalogs.size} catalogue(s), ${manifest.resources.size} resource(s)",
                ),
            )
            Result.success(entity.toStatus().descriptor)
        } catch (t: Throwable) {
            val msg = t.message ?: t.javaClass.simpleName
            logger.log(ProviderLogEntry(System.currentTimeMillis(), id, manifestUrl, "install", false, System.currentTimeMillis() - started, msg))
            Result.failure(IllegalStateException(msg, t))
        }
    }

    suspend fun removeProvider(id: String) = withContext(Dispatchers.IO) {
        val entity = dao.getById(id)
        if (entity?.kind == KIND_CLOUDSTREAM) {
            internalNameOf(id)?.let { cloudstream.uninstallPlugin(it) }
            syncCloudstreamProviders()
            return@withContext
        }
        addonClients.remove(id)
        dao.delete(id)
        logger.log(ProviderLogEntry(System.currentTimeMillis(), id, entity?.name ?: id, "remove", true, 0))
    }

    suspend fun setEnabled(id: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext
        if (entity.kind == KIND_CLOUDSTREAM) {
            internalNameOf(id)?.let { cloudstream.setPluginEnabled(it, enabled) }
            syncCloudstreamProviders()
        } else {
            dao.setEnabled(id, enabled)
        }
    }

    /** Re-fetches an add-on manifest (keeping its configured URL) or a CloudStream extension's repo data. */
    suspend fun refreshProvider(id: String): Result<ProviderDescriptor> = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext Result.failure(IllegalStateException("Provider not found"))
        if (entity.kind == KIND_CLOUDSTREAM) return@withContext refreshCloudstreamExtension(id)
        refreshAddon(entity)
    }

    private suspend fun refreshAddon(entity: ProviderEntity): Result<ProviderDescriptor> {
        val started = System.currentTimeMillis()
        return try {
            val manifest = protocol.fetchManifest(entity.sourceUrl)
            val client = buildClient(entity.ecosystem, entity.sourceUrl, manifest)
            addonClients[entity.id] = client
            val warnings = AddonManifestParser.validationWarnings(manifest.raw)
            val compat = (warnings + AddonManifestParser.limitations(manifest)).joinToString("; ").takeIf { it.isNotBlank() }
            val now = System.currentTimeMillis()
            dao.updateManifest(
                id = entity.id,
                name = manifest.name,
                version = manifest.version,
                description = manifest.description.takeIf { it.isNotBlank() },
                logo = manifest.logo,
                manifestJson = manifest.raw.toString(),
                capabilities = AddonManifestParser.capabilities(manifest).joinToString(",") { it.name },
                compatibility = compat,
                checkedAt = now,
            )
            val updateAvailable = manifest.version != entity.version
            dao.updateVersionInfo(entity.id, if (updateAvailable) manifest.version else entity.remoteVersion, updateAvailable)
            dao.recordSuccess(entity.id, now, System.currentTimeMillis() - started)
            logger.log(ProviderLogEntry(now, entity.id, manifest.name, "manifest refresh", true, System.currentTimeMillis() - started,
                if (updateAvailable) "Updated ${entity.version} → ${manifest.version}" else "v${manifest.version}"))
            Result.success((dao.getById(entity.id) ?: entity).toStatus().descriptor)
        } catch (t: Throwable) {
            val msg = t.message ?: t.javaClass.simpleName
            recordFailure(entity.id, entity.name, "manifest refresh", System.currentTimeMillis() - started, msg)
            Result.failure(IllegalStateException(msg, t))
        }
    }

    private suspend fun refreshCloudstreamExtension(id: String): Result<ProviderDescriptor> {
        val installed = cloudstream.getInstalled()
        val internal = internalNameOf(id) ?: return Result.failure(IllegalStateException("Extension not found"))
        val local = installed.firstOrNull { it.internalName == internal }
            ?: return Result.failure(IllegalStateException("Extension not found"))
        val remote = cloudstream.getAllRemotePlugins().firstOrNull {
            it.internalName == local.internalName || it.url == local.downloadUrl
        }
        if (remote == null) {
            syncCloudstreamProviders()
            val e = dao.getById(id) ?: return Result.failure(IllegalStateException("Extension not found"))
            return Result.success(e.toStatus().descriptor)
        }
        val hasUpdate = remote.version > local.version
        dao.updateVersionInfo(id, remote.version.toString(), hasUpdate)
        if (hasUpdate) {
            logger.log(ProviderLogEntry(System.currentTimeMillis(), id, local.name, "update check", true, 0,
                "v${local.version} → v${remote.version} available"))
        }
        syncCloudstreamProviders()
        val e = dao.getById(id) ?: return Result.failure(IllegalStateException("Extension not found"))
        return Result.success(e.toStatus().descriptor)
    }

    /** Installs the newer version of an extension whose update is known. */
    suspend fun installUpdate(id: String): Result<ProviderDescriptor> = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext Result.failure(IllegalStateException("Provider not found"))
        if (entity.kind != KIND_CLOUDSTREAM) return@withContext refreshAddon(entity)
        val internal = internalNameOf(id) ?: return@withContext Result.failure(IllegalStateException("Extension not found"))
        val local = cloudstream.getInstalled().firstOrNull { it.internalName == internal }
            ?: return@withContext Result.failure(IllegalStateException("Extension not found"))
        val remote = findRemote(local)
            ?: return@withContext Result.failure(IllegalStateException("No remote package found for ${local.name}"))
        val started = System.currentTimeMillis()
        cloudstream.installOrUpdate(remote).fold(
            onSuccess = {
                logger.log(ProviderLogEntry(System.currentTimeMillis(), id, it.name, "update", true, System.currentTimeMillis() - started,
                    "v${local.version} → v${it.version}"))
                syncCloudstreamProviders()
                val e = dao.getById(id)
                if (e != null) Result.success(e.toStatus().descriptor) else Result.failure(IllegalStateException("Extension not found after update"))
            },
            onFailure = { t ->
                recordFailure(id, local.name, "update", System.currentTimeMillis() - started, t.message ?: "failed")
                Result.failure(t)
            },
        )
    }

    private fun findRemote(local: CsInstalledPlugin): CsRemotePlugin? =
        cloudstream.getAllRemotePlugins().firstOrNull {
            it.url == local.downloadUrl || (it.internalName == local.internalName && it.repoUrl == local.repoUrl)
        } ?: cloudstream.getAllRemotePlugins().firstOrNull { it.internalName == local.internalName }

    /* --------------------------------- cloudstream --------------------------------- */

    suspend fun addCloudstreamRepo(url: String): Result<String> = withContext(Dispatchers.IO) {
        val res = cloudstream.addRepo(url)
        res.fold(
            onSuccess = { repo ->
                logger.log(ProviderLogEntry(System.currentTimeMillis(), "repo:${repo.url}", repo.name.ifBlank { repo.url }, "repo add", true, 0,
                    "${repo.pluginCount} extension(s)"))
                syncCloudstreamProviders()
                Result.success(repo.url)
            },
            onFailure = { t ->
                logger.log(ProviderLogEntry(System.currentTimeMillis(), "repo:$url", url, "repo add", false, 0, t.message))
                Result.failure(t)
            },
        )
    }

    suspend fun removeCloudstreamRepo(url: String) = withContext(Dispatchers.IO) {
        cloudstream.removeRepo(url)
        syncCloudstreamProviders()
    }

    suspend fun refreshCloudstreamRepos(): Int = withContext(Dispatchers.IO) {
        cloudstream.refreshAllRepos()
        syncCloudstreamProviders()
        cloudstream.getRepos().size
    }

    fun cloudstreamRepos() = cloudstream.getRepos()

    fun cloudstreamRemote(repoUrl: String? = null): List<CsRemotePlugin> =
        if (repoUrl == null) cloudstream.getAllRemotePlugins()
        else cloudstream.getAllRemotePlugins().filter { it.repoUrl == repoUrl }

    fun cloudstreamLoaded(): Map<String, app.ayzal.provider.cloudstream.CsLoadedInfo> = cloudstream.getLoadedInfos()

    fun cloudstreamLogs(): List<String> = CsStorage.getLogs()

    suspend fun installCloudstreamExtension(remote: CsRemotePlugin): Result<ProviderDescriptor> = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        cloudstream.installOrUpdate(remote).fold(
            onSuccess = { plugin ->
                logger.log(ProviderLogEntry(System.currentTimeMillis(), "cloudstream:${plugin.internalName}", plugin.name, "install", true,
                    System.currentTimeMillis() - started, "v${plugin.version}"))
                syncCloudstreamProviders()
                val id = "cloudstream:${plugin.internalName}"
                val e = dao.getById(id)
                if (e != null) Result.success(e.toStatus().descriptor)
                else Result.failure(IllegalStateException("Extension installed but not listed"))
            },
            onFailure = { t ->
                logger.log(ProviderLogEntry(System.currentTimeMillis(), "cloudstream:${remote.internalName}", remote.name, "install", false,
                    System.currentTimeMillis() - started, t.message))
                syncCloudstreamProviders()
                Result.failure(t)
            },
        )
    }

    suspend fun setCloudstreamExtensionEnabled(internalName: String, enabled: Boolean) {
        setEnabled("cloudstream:$internalName", enabled)
    }

    /** Mirrors CsPluginManager's installed extension list into the unified providers table. */
    suspend fun syncCloudstreamProviders() = withContext(Dispatchers.IO) {
        val installed = cloudstream.getInstalled()
        val loaded = cloudstream.getLoadedInfos()
        val existing = dao.getAll().filter { it.kind == KIND_CLOUDSTREAM }.associateBy { it.id }
        var order = (dao.getAll().filter { it.kind == KIND_CLOUDSTREAM }.maxOfOrNull { it.orderIndex } ?: 100)
        val installedIds = HashSet<String>()
        for (p in installed) {
            val id = "cloudstream:${p.internalName}"
            installedIds.add(id)
            val old = existing[id]
            val info = loaded[p.internalName]
            val compatParts = ArrayList<String>()
            if (info != null) {
                if (info.loaded) {
                    compatParts += "Loaded: ${info.providerNames.size} provider(s), ${info.extractorCount} extractor(s)"
                    if (info.providerNames.isNotEmpty()) compatParts += info.providerNames.joinToString(", ").take(180)
                } else {
                    compatParts += "Not loaded: ${info.error.ifBlank { "unknown error" }}"
                }
            } else if (!p.enabled) {
                compatParts += "Disabled"
            }
            if (p.tvTypes.isNotEmpty()) compatParts += "Types: ${p.tvTypes.joinToString(", ")}"
            compatParts += "API v${p.apiVersionCompatible()}"
            val caps = if (info?.loaded == true) {
                listOf(ProviderCapability.HOME, ProviderCapability.SEARCH, ProviderCapability.META, ProviderCapability.STREAM, ProviderCapability.SUBTITLES)
            } else {
                listOf(ProviderCapability.SEARCH, ProviderCapability.META, ProviderCapability.STREAM)
            }
            val loadError = if (p.enabled && info != null && !info.loaded) {
                info.error.ifBlank { "Extension failed to load" }
            } else {
                null
            }
            dao.upsert(
                ProviderEntity(
                    id = id,
                    ecosystem = Ecosystem.CLOUDSTREAM.name,
                    kind = KIND_CLOUDSTREAM,
                    name = p.name,
                    version = p.version.toString(),
                    description = p.description.takeIf { it.isNotBlank() },
                    sourceUrl = p.downloadUrl,
                    repoUrl = p.repoUrl.takeIf { it.isNotBlank() },
                    manifestJson = "",
                    enabled = p.enabled,
                    orderIndex = old?.orderIndex ?: order++,
                    installedAt = old?.installedAt ?: System.currentTimeMillis(),
                    lastCheckedAt = old?.lastCheckedAt,
                    lastSuccessAt = old?.lastSuccessAt,
                    lastLatencyMs = old?.lastLatencyMs,
                    lastError = loadError,
                    remoteVersion = old?.remoteVersion,
                    updateAvailable = old?.updateAvailable ?: false,
                    capabilities = caps.joinToString(",") { it.name },
                    compatibility = compatParts.joinToString(" · "),
                ),
            )
        }
        for (row in existing.values) {
            if (row.id !in installedIds) dao.delete(row.id)
        }
    }

    /* ---------------------------------- updates ------------------------------------ */

    /** Checks every add-on manifest and CloudStream repository for updates. */
    suspend fun checkUpdates(): UpdateSummary = withContext(Dispatchers.IO) {
        var checked = 0
        var updates = 0
        val all = dao.getAll()
        for (entity in all) {
            if (entity.kind == KIND_ADDON) {
                val res = refreshAddon(entity)
                checked++
                if (res.isSuccess && (dao.getById(entity.id)?.updateAvailable == true)) updates++
            }
        }
        try {
            cloudstream.refreshAllRepos()
            for (entity in all.filter { it.kind == KIND_CLOUDSTREAM }) {
                val internal = internalNameOf(entity.id) ?: continue
                val local = cloudstream.getInstalled().firstOrNull { it.internalName == internal } ?: continue
                val remote = findRemote(local) ?: continue
                val hasUpdate = remote.version > local.version
                dao.updateVersionInfo(entity.id, remote.version.toString(), hasUpdate)
                dao.recordSuccess(entity.id, System.currentTimeMillis(), 0)
                checked++
                if (hasUpdate) updates++
            }
            syncCloudstreamProviders()
        } catch (t: Throwable) {
            logger.log(ProviderLogEntry(System.currentTimeMillis(), "cloudstream", "CloudStream", "repo refresh", false, 0, t.message))
        }
        UpdateSummary(checked = checked, updatesAvailable = updates, at = System.currentTimeMillis())
    }

    suspend fun updateAll(): UpdateSummary = withContext(Dispatchers.IO) {
        var updated = 0
        var failed = 0
        for (entity in dao.getAll()) {
            if (!entity.enabled && !entity.updateAvailable) continue
            val res = when {
                entity.kind == KIND_CLOUDSTREAM -> if (entity.updateAvailable) installUpdate(entity.id) else refreshProvider(entity.id)
                else -> refreshAddon(entity)
            }
            if (res.isSuccess) updated++ else failed++
        }
        UpdateSummary(checked = updated + failed, updatesAvailable = 0, updated = updated, failed = failed, at = System.currentTimeMillis())
    }

    /* ---------------------------------- registry ----------------------------------- */

    /** Enabled add-on clients ordered by the user's provider order. */
    suspend fun enabledAddonClients(): List<StremioAddonClient> {
        val all = dao.getAll()
        return all.filter { it.kind == KIND_ADDON && it.enabled }.mapNotNull { addonClients[it.id] }
    }

    suspend fun allAddonClients(): List<StremioAddonClient> {
        val all = dao.getAll()
        return all.filter { it.kind == KIND_ADDON }.mapNotNull { addonClients[it.id] }
    }

    fun addonClient(id: String): StremioAddonClient? = addonClients[id]

    suspend fun entity(id: String): ProviderEntity? = dao.getById(id)

    suspend fun providerName(id: String): String = dao.getById(id)?.name ?: id

    suspend fun enabledCount(): Int = dao.getAll().count { it.enabled }

    /** Maps provider ids (unified ids, CloudStream extension ids and CloudStream provider names) to display names. */
    suspend fun providerNamesMap(): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (e in dao.getAll()) out[e.id] = e.name
        for (api in runCatching { cloudstream.getActiveProviders() }.getOrDefault(emptyList())) {
            val name = runCatching { api.name }.getOrNull() ?: continue
            out["cloudstream:$name"] = name
        }
        return out
    }

    /* ----------------------------------- health ------------------------------------ */

    suspend fun recordSuccess(providerId: String, action: String, durationMs: Long) {
        val now = System.currentTimeMillis()
        dao.recordSuccess(providerId, now, durationMs)
        val name = dao.getById(providerId)?.name ?: providerId
        logger.log(ProviderLogEntry(now, providerId, name, action, true, durationMs))
    }

    suspend fun recordFailure(providerId: String, providerName: String, action: String, durationMs: Long, message: String) {
        val now = System.currentTimeMillis()
        if (dao.getById(providerId) != null) dao.recordFailure(providerId, now, message.take(500))
        logger.log(ProviderLogEntry(now, providerId, providerName, action, false, durationMs, message.take(500)))
    }

    suspend fun recordFailure(providerId: String, action: String, durationMs: Long, message: String) {
        recordFailure(providerId, dao.getById(providerId)?.name ?: providerId, action, durationMs, message)
    }

    companion object {
        const val KIND_ADDON = "addon"
        const val KIND_CLOUDSTREAM = "cloudstream"

        fun internalNameOf(providerId: String): String? =
            providerId.removePrefix("cloudstream:").takeIf { providerId.startsWith("cloudstream:") }
    }
}

data class UpdateSummary(
    val checked: Int,
    val updatesAvailable: Int,
    val updated: Int = 0,
    val failed: Int = 0,
    val at: Long,
)

fun ProviderEntity.capabilitySet(): Set<ProviderCapability> =
    capabilities.split(",").mapNotNull { name -> ProviderCapability.entries.firstOrNull { it.name == name } }.toSet()

fun ProviderEntity.toDescriptor(): ProviderDescriptor = ProviderDescriptor(
    id = id,
    name = name,
    ecosystem = runCatching { Ecosystem.valueOf(ecosystem) }.getOrDefault(Ecosystem.STREMIO),
    version = version,
    enabled = enabled,
    description = description,
    logoUrl = logo,
    capabilities = capabilitySet(),
    compatibility = compatibility,
    sourceUrl = sourceUrl,
    repoUrl = repoUrl,
    updateAvailable = updateAvailable,
    remoteVersion = remoteVersion,
    configurable = ProviderCapability.CONFIG in capabilitySet(),
)

fun ProviderEntity.toStatus(): ProviderStatus {
    val state = when {
        !enabled -> ProviderHealth.State.DISABLED
        lastError != null && lastSuccessAt == null -> ProviderHealth.State.FAILING
        lastError != null -> ProviderHealth.State.DEGRADED
        lastSuccessAt != null -> ProviderHealth.State.HEALTHY
        else -> ProviderHealth.State.UNKNOWN
    }
    return ProviderStatus(
        descriptor = toDescriptor(),
        health = ProviderHealth(lastSuccessAt, lastCheckedAt, lastError, lastLatencyMs),
        state = state,
        installedAt = installedAt,
    )
}

private fun CsInstalledPlugin.apiVersionCompatible(): String = "4.9.1"
