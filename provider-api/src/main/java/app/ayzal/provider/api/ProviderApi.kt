package app.ayzal.provider.api

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.model.UnifiedSubtitle

/** Capabilities a provider can expose in the unified provider manager. */
enum class ProviderCapability(val label: String) {
    CATALOG("Catalogues"),
    SEARCH("Search"),
    META("Metadata"),
    STREAM("Streams"),
    SUBTITLES("Subtitles"),
    HOME("Home rows"),
    TRACKING("Tracking events"),
    LIBRARY("Library events"),
    P2P("P2P"),
    CONFIG("Configurable"),
}

/** Immutable, UI-facing description of any installed provider (all three ecosystems). */
data class ProviderDescriptor(
    val id: String,
    val name: String,
    val ecosystem: Ecosystem,
    val version: String,
    val enabled: Boolean,
    val installed: Boolean = true,
    val description: String? = null,
    val logoUrl: String? = null,
    val capabilities: Set<ProviderCapability> = emptySet(),
    val compatibility: String? = null,
    val sourceUrl: String? = null,
    val repoUrl: String? = null,
    val updateAvailable: Boolean = false,
    val remoteVersion: String? = null,
    val configurable: Boolean = false,
)

data class ProviderHealth(
    val lastSuccessAt: Long? = null,
    val lastCheckedAt: Long? = null,
    val lastError: String? = null,
    val lastLatencyMs: Long? = null,
) {
    enum class State { UNKNOWN, HEALTHY, DEGRADED, FAILING, DISABLED }
}

data class ProviderStatus(
    val descriptor: ProviderDescriptor,
    val health: ProviderHealth,
    val state: ProviderHealth.State,
    val installedAt: Long? = null,
)

/** Error carrying which provider failed and a user-safe message. */
class ProviderException(
    val providerId: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** One request/result pair, used for diagnostics and tests. */
data class StreamResult(
    val streams: List<UnifiedStream> = emptyList(),
    val subtitles: List<UnifiedSubtitle> = emptyList(),
    val errors: List<ProviderException> = emptyList(),
)

data class MetaResult(
    val media: UnifiedMedia? = null,
    val errors: List<ProviderException> = emptyList(),
)

/** Anything that can supply catalogues for the home screen. */
interface CatalogProvider {
    val providerId: String
    val providerName: String
    val ecosystem: Ecosystem
    suspend fun catalog(type: String, catalogId: String, extras: Map<String, String>): List<UnifiedMedia>
}

/** Anything that can resolve metadata for an id. */
interface MetaProvider {
    val providerId: String
    suspend fun meta(type: String, id: String): UnifiedMedia?
}

/** Anything that can supply playable streams for a movie/episode id. */
interface StreamProvider {
    val providerId: String
    suspend fun streams(type: String, id: String, season: Int? = null, episode: Int? = null): List<UnifiedStream>
}
