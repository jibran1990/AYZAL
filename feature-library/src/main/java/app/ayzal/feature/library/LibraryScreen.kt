package app.ayzal.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.PlaybackRequest
import app.ayzal.core.model.PlaybackRequestStore
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.database.ContinueItem
import app.ayzal.database.HistoryEntity
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.ui.components.AyzalChip
import app.ayzal.ui.components.ContinueWatchingCard
import app.ayzal.ui.components.EmptyView
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.components.MediaCard
import app.ayzal.ui.components.PosterImage
import app.ayzal.ui.components.SecondaryButton
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LibraryTab(val label: String) { MY_LIST("My List"), CONTINUE("Continue Watching"), HISTORY("History") }

/** Per-profile library: My List, Continue Watching and watch history. */
@Composable
fun LibraryScreen(
    container: AyzalContainer,
    profileId: Long,
    onOpenMedia: (UnifiedMedia) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isTv = LocalIsTv.current
    var tab by remember { mutableStateOf(LibraryTab.MY_LIST) }
    var myList by remember { mutableStateOf<List<UnifiedMedia>>(emptyList()) }
    var continueItems by remember { mutableStateOf<List<ContinueItem>>(emptyList()) }
    var history by remember { mutableStateOf<List<HistoryEntity>>(emptyList()) }
    var providerNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(profileId) {
        if (profileId > 0) {
            providerNames = runCatching { container.providerManager.providerNamesMap() }.getOrDefault(emptyMap())
            launch { container.libraryRepository.observe(profileId).collect { myList = it } }
            launch { container.progressRepository.observeContinueWatching(profileId).collect { continueItems = it } }
            launch { container.progressRepository.observeHistory(profileId).collect { history = it } }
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

    Column(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        Text(
            text = "My Library",
            color = AyzalColors.White,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibraryTab.entries.toList()) { t ->
                AyzalChip(text = t.label, selected = tab == t, onClick = { tab = t })
            }
        }
        Spacer(Modifier.height(6.dp))

        when (tab) {
            LibraryTab.MY_LIST -> {
                if (myList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyView(
                            title = "Your list is empty",
                            message = "Add movies and series with the My List button on any details page.",
                            actionLabel = "Find something to watch",
                            onAction = onOpenSearch,
                        )
                    }
                } else {
                    val cardWidth: Dp = if (isTv) 160.dp else 108.dp
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = cardWidth),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(myList, key = { "${it.providerId}|${it.id}" }) { media ->
                            MediaCard(
                                media = media,
                                onClick = { onOpenMedia(media) },
                                width = cardWidth,
                                showProvider = false,
                            )
                        }
                    }
                }
            }
            LibraryTab.CONTINUE -> {
                if (continueItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyView(
                            title = "Nothing in progress",
                            message = "Titles you start watching appear here so you can pick up where you left off.",
                            actionLabel = "Browse Home",
                            onAction = onOpenSearch,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 280.dp else 210.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(continueItems, key = { "${it.mediaId}|${it.season}|${it.episode}" }) { item ->
                            val label = buildString {
                                if (item.mediaType == MediaType.SERIES && item.episode > 0) {
                                    append("S${item.season} E${item.episode}")
                                    item.episodeTitle?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                } else if (item.mediaType == MediaType.SERIES) {
                                    append("Resume")
                                }
                                if (item.durationMs > 0) append(" · ${((item.progressFraction) * 100).toInt()}%")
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
            LibraryTab.HISTORY -> {
                if (history.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyView(
                            title = "No watch history yet",
                            message = "Everything you play is recorded here for this profile.",
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        item(key = "clear") {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                                SecondaryButton(
                                    text = "Clear history",
                                    onClick = { scope.launch { container.progressRepository.clearHistory(profileId) } },
                                    compact = true,
                                )
                            }
                        }
                        items(history, key = { it.id }) { row ->
                            HistoryRow(
                                row = row,
                                onClick = {
                                    val rowProviderId = row.providerId
                                    if (rowProviderId != null && rowProviderId.isNotBlank()) {
                                        onOpenMedia(
                                            UnifiedMedia(
                                                id = row.mediaId,
                                                title = row.title,
                                                poster = row.poster,
                                                mediaType = MediaType.fromKey(row.mediaType),
                                                providerId = rowProviderId,
                                                ecosystem = if (row.mediaId.startsWith("cs:")) Ecosystem.CLOUDSTREAM else Ecosystem.STREMIO,
                                            ),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(row: HistoryEntity, onClick: () -> Unit) {
    FocusableScale(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AyzalColors.Card, RoundedCornerShape(10.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(5.dp)),
            ) {
                PosterImage(url = row.poster, contentDescription = row.title, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    color = AyzalColors.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val ep = row.episodeTitle ?: row.episodeId
                if (!ep.isNullOrBlank()) {
                    Text(
                        text = if (row.season > 0 || row.episode > 0) "S${row.season} E${row.episode} · $ep" else ep,
                        color = AyzalColors.Muted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.getDefault()).format(Date(row.watchedAt)),
                    color = AyzalColors.Dim,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
