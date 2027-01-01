package app.ayzal.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.PlaybackRequest
import app.ayzal.core.model.PlaybackRequestStore
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.util.TimeUtils
import app.ayzal.database.ContinueItem
import app.ayzal.database.HomeRowConfig
import app.ayzal.database.ProfileEntity
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.ui.components.AvatarBadge
import app.ayzal.ui.components.AyzalIconButton
import app.ayzal.ui.components.AyzalLogo
import app.ayzal.ui.components.ContinueWatchingCard
import app.ayzal.ui.components.EmptyView
import app.ayzal.ui.components.ErrorView
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.components.HeroCarousel
import app.ayzal.ui.components.LoadingView
import app.ayzal.ui.components.MediaRail
import app.ayzal.ui.components.RailContainer
import app.ayzal.ui.components.SecondaryButton
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv
import kotlinx.coroutines.launch

private data class RowUi(
    val config: HomeRowConfig,
    val items: List<UnifiedMedia> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val stale: Boolean = false,
    val hasMore: Boolean = false,
    val page: Int = 0,
) {
    val key: String get() = config.key
}

/**
 * Home screen: featured hero carousel, Continue Watching, and every enabled provider catalogue as
 * horizontal rails. Each rail loads and fails independently and supports "load more" paging.
 */
@Composable
fun HomeScreen(
    container: AyzalContainer,
    profileId: Long,
    onOpenMedia: (UnifiedMedia) -> Unit,
    onPlay: (UnifiedMedia) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenProfiles: () -> Unit,
) {
    val isTv = LocalIsTv.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<RowUi>>(emptyList()) }
    var initialLoading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadToken by remember { mutableIntStateOf(0) }
    var forceNext by remember { mutableStateOf(false) }
    var fatalError by remember { mutableStateOf<String?>(null) }
    var continueItems by remember { mutableStateOf<List<ContinueItem>>(emptyList()) }
    var profile by remember { mutableStateOf<ProfileEntity?>(null) }
    var providerCount by remember { mutableIntStateOf(-1) }
    var heroRotation by remember { mutableStateOf(true) }
    var providerNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(profileId) {
        if (profileId > 0) {
            profile = runCatching { container.profileRepository.get(profileId) }.getOrNull()
            container.progressRepository.observeContinueWatching(profileId).collect { continueItems = it }
        }
    }
    LaunchedEffect(Unit) {
        runCatching { container.settingsStore.settings.collect { heroRotation = it.heroRotation } }
    }

    LaunchedEffect(loadToken) {
        val force = forceNext
        forceNext = false
        if (rows.isEmpty()) initialLoading = true
        fatalError = null
        try {
            container.bootstrap()
            providerCount = container.providerManager.enabledCount()
            providerNames = container.providerManager.providerNamesMap()
            val loaded = container.catalogEngine.loadHome(forceRefresh = force)
            rows = loaded.map { row ->
                RowUi(
                    config = row.config,
                    items = row.page.items,
                    loading = false,
                    error = row.page.errors.firstOrNull(),
                    stale = row.page.fromStaleCache,
                    hasMore = row.page.hasMore,
                )
            }
            val now = System.currentTimeMillis()
            providerCount = container.providerManager.enabledCount()
            @Suppress("UNUSED_VARIABLE")
            val unused = now
        } catch (t: Throwable) {
            fatalError = t.message ?: "Could not load Home"
        } finally {
            initialLoading = false
            refreshing = false
        }
    }

    fun triggerReload(force: Boolean) {
        forceNext = force
        if (force) refreshing = true
        loadToken++
    }

    fun loadMore(row: RowUi) {
        if (row.loadingMore) return
        rows = rows.map { if (it.key == row.key) it.copy(loadingMore = true) else it }
        scope.launch {
            val result = container.catalogEngine.loadMore(row.config, row.page + 1)
            rows = rows.map { r ->
                if (r.key != row.key) r
                else {
                    val merged = (r.items + result.items).distinctBy { it.providerId + "|" + it.id }
                    r.copy(
                        items = merged,
                        loadingMore = false,
                        page = r.page + 1,
                        error = result.errors.firstOrNull(),
                        stale = false,
                        hasMore = if (result.errors.isNotEmpty()) r.hasMore else result.hasMore,
                    )
                }
            }
        }
    }

    fun resume(item: ContinueItem) {
        val media = item.asUnified().copy(
            providerName = providerNames[item.providerId].orEmpty(),
            mediaType = item.mediaType,
        )
        val episode = if (item.mediaType == MediaType.SERIES || item.season > 0 || item.episode > 0) {
            UnifiedEpisode(
                id = item.episodeId ?: "${item.mediaId}:${item.season}:${item.episode}",
                title = item.episodeTitle ?: "Episode ${item.episode}",
                season = item.season,
                episode = item.episode,
            )
        } else {
            null
        }
        PlaybackRequestStore.set(PlaybackRequest(media = media, episode = episode, autoPlay = true))
        onOpenPlayer()
    }

    val heroItems = remember(rows) { pickHeroItems(rows.map { it.items }) }

    Column(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isTv) {
                AyzalLogo(markSize = 28.dp, fontSize = 19.sp)
            } else {
                Text("Home", color = AyzalColors.White, style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.weight(1f))
            if (refreshing) {
                Text("Refreshing…", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(8.dp))
            }
            AyzalIconButton(
                icon = Icons.Filled.Refresh,
                contentDescription = "Refresh Home",
                onClick = { triggerReload(true) },
                tint = AyzalColors.Muted,
            )
            if (!isTv) {
                Spacer(Modifier.width(4.dp))
                FocusableScale(onClick = onOpenProfiles, shape = CircleShape) {
                    AvatarBadge(
                        name = profile?.name ?: "?",
                        avatar = profile?.avatar ?: "ayzal",
                        size = 32.dp,
                        modifier = Modifier.padding(2.dp),
                    )
                }
            }
        }

        when {
            initialLoading -> LoadingView(message = "Loading your catalogues…")
            fatalError != null -> Box(modifier = Modifier.padding(16.dp)) {
                ErrorView(message = fatalError!!, onRetry = { triggerReload(false) })
            }
            rows.isEmpty() && providerCount == 0 -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyView(
                    title = "Welcome to AYZAL",
                    message = "Add a Nuvio add-on, Stremio add-on or CloudStream repository to start streaming.",
                    actionLabel = "Add providers",
                    onAction = onOpenProviders,
                )
            }
            rows.isEmpty() -> Box(modifier = Modifier.padding(16.dp)) {
                ErrorView(
                    message = "Your providers are installed, but no Home catalogue is enabled. Open Provider Manager → Home layout to turn rows on.",
                    onRetry = { onOpenProviders() },
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                if (heroItems.isNotEmpty()) {
                    item(key = "hero") {
                        HeroCarousel(
                            items = heroItems,
                            onPlay = onPlay,
                            onDetails = onOpenMedia,
                            autoRotate = heroRotation,
                        )
                    }
                }
                if (continueItems.isNotEmpty()) {
                    item(key = "continue") {
                        RailContainer(title = "Continue Watching", subtitle = "Pick up where you left off") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(continueItems, key = { "${it.mediaId}|${it.season}|${it.episode}" }) { item ->
                                    val label = buildString {
                                        if (item.mediaType == MediaType.SERIES && item.episode > 0) {
                                            append("S${item.season} E${item.episode}")
                                            item.episodeTitle?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                        }
                                        if (item.durationMs > 0) {
                                            if (isNotEmpty()) append(" · ")
                                            append("${TimeUtils.formatMs(TimeUtils.remainingMs(item.positionMs, item.durationMs))} left")
                                        }
                                    }
                                    ContinueWatchingCard(
                                        title = item.title,
                                        episodeLabel = label.takeIf { it.isNotBlank() },
                                        imageUrl = item.background ?: item.poster,
                                        progress = item.progressFraction,
                                        onClick = { resume(item) },
                                        onRemove = {
                                            scope.launch {
                                                container.progressRepository.removeFromContinueWatching(
                                                    profileId, item.mediaId, item.season, item.episode,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                items(rows, key = { it.key }) { row ->
                    MediaRail(
                        title = row.config.title,
                        subtitle = row.config.providerName,
                        items = row.items,
                        loading = row.loading,
                        error = row.error,
                        fromStaleCache = row.stale,
                        onRetry = { loadMore(row) },
                        hasMore = row.hasMore,
                        loadingMore = row.loadingMore,
                        onLoadMore = { loadMore(row) },
                        onItemClick = onOpenMedia,
                        itemSubtitle = { media -> media.displayYear().takeIf { it.isNotBlank() } },
                    )
                }
                if (rows.isNotEmpty() && rows.all { it.error != null && it.items.isEmpty() }) {
                    item(key = "all-failed") {
                        Box(modifier = Modifier.padding(16.dp)) {
                            SecondaryButton(text = "Manage providers", onClick = onOpenProviders, compact = true)
                        }
                    }
                }
            }
        }
    }
}

/** Chooses up to five featured titles, preferring those with landscape artwork. */
private fun pickHeroItems(rowItems: List<List<UnifiedMedia>>): List<UnifiedMedia> {
    val picked = ArrayList<UnifiedMedia>()
    val seen = HashSet<String>()
    fun addIfEligible(item: UnifiedMedia, requireArt: Boolean): Boolean {
        if (item.mediaType != MediaType.MOVIE && item.mediaType != MediaType.SERIES) return false
        if (requireArt && item.landscapePoster.isNullOrBlank() && item.background.isNullOrBlank()) return false
        if (!seen.add(item.dedupeKey)) return false
        picked.add(item)
        return picked.size >= 5
    }
    for (row in rowItems) {
        for (item in row) {
            if (addIfEligible(item, requireArt = true)) return picked
        }
    }
    for (row in rowItems) {
        for (item in row) {
            if (addIfEligible(item, requireArt = false)) return picked
        }
    }
    return picked
}
