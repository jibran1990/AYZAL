package app.ayzal.provider.manager

import android.content.Context
import app.ayzal.core.model.MediaType
import app.ayzal.database.AyzalDatabase
import app.ayzal.database.CatalogConfigStore
import app.ayzal.database.LibraryRepository
import app.ayzal.database.ProfileRepository
import app.ayzal.database.ProgressRepository
import app.ayzal.database.SearchHistoryRepository
import app.ayzal.database.SettingsStore
import app.ayzal.metadata.CinemetaClient
import app.ayzal.metadata.TmdbClient
import app.ayzal.network.AyzalHttp
import app.ayzal.provider.cloudstream.CloudstreamEngine
import app.ayzal.provider.cloudstream.CloudstreamTitleResolver
import app.ayzal.provider.cloudstream.CsPluginManager
import app.ayzal.provider.cloudstream.ResolvedTitle
import app.ayzal.provider.nuvio.NuvioAddonFactory
import app.ayzal.provider.stremio.AddonProtocolClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Manual dependency graph shared by the whole app (phone + TV). One instance per process,
 * created in [app.ayzal.AyzalApplication].
 */
class AyzalContainer(context: Context, tmdbApiKey: String? = null) {
    val appContext: Context = context.applicationContext

    /** Process-wide scope for work that must finish after a screen is disposed (e.g. saving progress). */
    val appScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    val http = AyzalHttp()
    val protocol = AddonProtocolClient(http)
    val nuvioFactory = NuvioAddonFactory(protocol)
    val logger = ProviderLogger()

    val database = AyzalDatabase.build(appContext)
    val settingsStore = SettingsStore(appContext)
    val catalogConfigStore = CatalogConfigStore(appContext)

    val cinemeta = CinemetaClient(http)
    val tmdb = TmdbClient(http, tmdbApiKey?.takeIf { it.isNotBlank() })

    val cloudstreamManager = CsPluginManager(appContext)
    val cloudstreamEngine = CloudstreamEngine(
        manager = cloudstreamManager,
        titleResolver = CloudstreamTitleResolver { imdbId, mediaType ->
            val type = if (mediaType == MediaType.SERIES) "series" else "movie"
            cinemeta.lookup(type, imdbId)?.let { ResolvedTitle(it.title, it.year) }
        },
    )

    val providerManager = UnifiedProviderManager(
        dao = database.providerDao(),
        protocol = protocol,
        nuvioFactory = nuvioFactory,
        cloudstream = cloudstreamManager,
        logger = logger,
    )
    val catalogEngine = CatalogEngine(providerManager, cloudstreamEngine, catalogConfigStore)
    val searchEngine = SearchEngine(providerManager, cloudstreamEngine)
    val detailsEngine = DetailsEngine(providerManager, cloudstreamEngine, cinemeta, tmdb)
    val streamEngine = StreamEngine(providerManager, cloudstreamEngine, settingsStore)

    val libraryRepository = LibraryRepository(database)
    val progressRepository = ProgressRepository(database)
    val profileRepository = ProfileRepository(database)
    val searchHistoryRepository = SearchHistoryRepository(database)

    private val bootstrapMutex = Mutex()
    @Volatile
    private var bootstrapped = false

    /** One-time startup work: default profile + load stored add-ons and CloudStream extensions. */
    suspend fun bootstrap() {
        if (bootstrapped) return
        bootstrapMutex.withLock {
            if (bootstrapped) return
            profileRepository.ensureDefault()
            providerManager.loadAll()
            bootstrapped = true
        }
    }

    /** Re-runs provider loading (e.g. after importing data). */
    suspend fun reloadProviders() {
        providerManager.loadAll()
        catalogEngine.invalidateCache()
    }
}
