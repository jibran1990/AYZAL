package app.ayzal.feature.details

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.PlaybackRequest
import app.ayzal.core.model.PlaybackRequestStore
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.util.TimeUtils
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.provider.manager.DetailsResult
import app.ayzal.ui.components.AyzalChip
import app.ayzal.ui.components.EcosystemBadge
import app.ayzal.ui.components.ErrorView
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.components.InfoRow
import app.ayzal.ui.components.LoadingView
import app.ayzal.ui.components.MediaRail
import app.ayzal.ui.components.PosterImage
import app.ayzal.ui.components.PrimaryButton
import app.ayzal.ui.components.SecondaryButton
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv
import kotlinx.coroutines.launch

/**
 * Unified details screen. Works for items opened from any ecosystem: add-on metadata is loaded
 * through the originating add-on with fallbacks, CloudStream items through `load()`, and the
 * result can be enriched by Cinemeta/TMDB.
 */
@Composable
fun DetailsScreen(
    container: AyzalContainer,
    profileId: Long,
    providerId: String,
    mediaId: String,
    typeKey: String,
    title: String,
    poster: String?,
    year: Int?,
    autoPlay: Boolean,
    onBack: () -> Unit,
    onPlayRequest: () -> Unit,
    onOpenMedia: (UnifiedMedia) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isTv = LocalIsTv.current

    val input = remember(providerId, mediaId) {
        UnifiedMedia(
            id = mediaId,
            title = title,
            poster = poster?.takeIf { it.isNotBlank() },
            releaseYear = year?.takeIf { it > 0 },
            mediaType = MediaType.fromKey(typeKey),
            providerId = providerId,
            ecosystem = when {
                mediaId.startsWith("cs:") || providerId.startsWith("cloudstream") -> Ecosystem.CLOUDSTREAM
                else -> Ecosystem.STREMIO
            },
        )
    }

    var loading by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<DetailsResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var selectedSeason by remember { mutableStateOf<Int?>(null) }
    var extraEpisodes by remember { mutableStateOf<List<UnifiedEpisode>>(emptyList()) }
    var seasonsLoading by remember { mutableStateOf(false) }
    var inLibrary by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var resumeEpisodeId by remember { mutableStateOf<String?>(null) }
    var resumeLabel by remember { mutableStateOf<String?>(null) }
    var autoPlayed by remember { mutableStateOf(false) }

    LaunchedEffect(reloadToken, providerId, mediaId) {
        loading = true
        error = null
        message = null
        try {
            container.bootstrap()
            val providerName = runCatching { container.providerManager.providerName(providerId) }.getOrDefault("")
            val loaded = container.detailsEngine.load(input.copy(providerName = providerName.takeIf { it != providerId } ?: ""))
            result = loaded
            val m = loaded.media
            if (m != null) {
                val seasons = m.seasons()
                if (selectedSeason == null && seasons.isNotEmpty()) selectedSeason = seasons.first()
                extraEpisodes = emptyList()
                inLibrary = container.libraryRepository.contains(profileId, m.id)
                val latest = container.progressRepository.latestFor(profileId, m.id)
                if (latest != null && !latest.watched && latest.positionMs > 10_000L) {
                    resumeEpisodeId = latest.episodeId ?: if (m.mediaType == MediaType.SERIES) "${m.id}:${latest.season}:${latest.episode}" else null
                    resumeLabel = if (m.mediaType == MediaType.SERIES) {
                        "Resume S${latest.season} E${latest.episode} · ${TimeUtils.formatMs(latest.positionMs)}"
                    } else {
                        "Resume · ${TimeUtils.formatMs(latest.positionMs)}"
                    }
                } else {
                    resumeEpisodeId = null
                    resumeLabel = null
                }
            } else {
                error = loaded.errors.firstOrNull() ?: "No details available for this title"
            }
        } catch (t: Throwable) {
            error = t.message ?: "Could not load details"
        } finally {
            loading = false
        }
    }

    val media = result?.media
    val allEpisodes = remember(media?.episodes, extraEpisodes) {
        ((media?.episodes ?: emptyList()) + extraEpisodes).distinctBy { it.id }.sortedWith(compareBy({ it.season }, { it.episode }))
    }
    val seasons = remember(allEpisodes) { allEpisodes.map { it.season }.distinct().sorted() }
    val seasonEpisodes = remember(allEpisodes, selectedSeason) {
        selectedSeason?.let { s -> allEpisodes.filter { it.season == s } }.orEmpty()
    }

    LaunchedEffect(selectedSeason, media?.episodes) {
        val s = selectedSeason ?: return@LaunchedEffect
        val m = media ?: return@LaunchedEffect
        val existing = m.episodes.filter { it.season == s }
        if (existing.isNotEmpty()) return@LaunchedEffect
        if (m.id.startsWith("cs:") || m.tmdbId == null) return@LaunchedEffect
        seasonsLoading = true
        val eps = runCatching { container.detailsEngine.ensureSeasonEpisodes(m, s) }.getOrDefault(emptyList())
        if (eps.isNotEmpty()) extraEpisodes = (extraEpisodes + eps).distinctBy { it.id }
        seasonsLoading = false
    }

    fun startPlayback(episode: UnifiedEpisode?, startOver: Boolean = false) {
        val m = media ?: return
        if (m.mediaType == MediaType.SERIES && episode == null) {
            message = "No episodes are available for this series yet."
            return
        }
        val episodes = allEpisodes
        PlaybackRequestStore.set(
            PlaybackRequest(
                media = m,
                episode = episode,
                episodes = episodes,
                startOver = startOver,
                autoPlay = true,
            ),
        )
        onPlayRequest()
    }

    fun primaryEpisode(): UnifiedEpisode? {
        val m = media ?: return null
        if (m.mediaType != MediaType.SERIES) return null
        resumeEpisodeId?.let { rid -> allEpisodes.firstOrNull { it.id == rid } }?.let { return it }
        val resumeSeason = resumeEpisodeId?.split(":")?.getOrNull(1)?.toIntOrNull()
        val resumeEpisode = resumeEpisodeId?.split(":")?.getOrNull(2)?.toIntOrNull()
        if (resumeSeason != null && resumeEpisode != null) {
            allEpisodes.firstOrNull { it.season == resumeSeason && it.episode == resumeEpisode }?.let { return it }
        }
        m.defaultVideoId?.let { dv -> allEpisodes.firstOrNull { it.id == dv } }?.let { return it }
        val latest = allEpisodes.firstOrNull() ?: return null
        return latest
    }

    // Auto-play (hero Play button): start the first / resumed episode as soon as details are ready.
    LaunchedEffect(autoPlay, loading, result) {
        if (autoPlay && !autoPlayed && !loading && media != null) {
            if (media.mediaType == MediaType.SERIES) {
                val ep = primaryEpisode()
                if (ep != null) {
                    autoPlayed = true
                    startPlayback(ep)
                }
            } else {
                autoPlayed = true
                startPlayback(null)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        when {
            loading -> LoadingView(message = "Loading details…")
            media == null -> Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.statusBarsPadding().padding(8.dp)) {
                    SecondaryButton(text = "Back", onClick = onBack, compact = true)
                }
                ErrorView(
                    message = error ?: "Details unavailable",
                    modifier = Modifier.padding(16.dp),
                    onRetry = { reloadToken++ },
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 36.dp),
            ) {
                item(key = "header") {
                    DetailsHeader(
                        media = media,
                        resumeLabel = resumeLabel,
                        inLibrary = inLibrary,
                        hasEpisodes = media.mediaType == MediaType.SERIES && allEpisodes.isNotEmpty(),
                        onBack = onBack,
                        onPlay = {
                            if (media.mediaType == MediaType.SERIES) {
                                val ep = primaryEpisode()
                                if (ep != null) startPlayback(ep) else message = "No episodes are available for this series yet."
                            } else {
                                startPlayback(null)
                            }
                        },
                        onToggleLibrary = {
                            scope.launch {
                                val added = container.libraryRepository.toggle(profileId, media)
                                inLibrary = added
                            }
                        },
                        onPlayTrailer = {
                            val yt = media.trailerYtId
                            if (!yt.isNullOrBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$yt")))
                                }
                            }
                        },
                    )
                }
                if (!message.isNullOrBlank()) {
                    item(key = "message") {
                        Text(
                            text = message.orEmpty(),
                            color = AyzalColors.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2A0A0C))
                                .padding(12.dp),
                        )
                    }
                }
                if (!media.description.orEmpty().isBlank()) {
                    item(key = "overview") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("Overview", color = AyzalColors.White, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(media.description.orEmpty(), color = AyzalColors.Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item(key = "info") {
                    DetailsInfo(media = media, result = result)
                }
                if (media.mediaType == MediaType.SERIES) {
                    item(key = "seasons") {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Text(
                                "Episodes",
                                color = AyzalColors.White,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            if (seasons.isEmpty()) {
                                Text(
                                    text = "No episode list was returned by the providers.",
                                    color = AyzalColors.Dim,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(seasons) { s ->
                                        AyzalChip(
                                            text = "Season $s",
                                            selected = selectedSeason == s,
                                            onClick = { selectedSeason = s },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (seasonsLoading) {
                        item(key = "episodes-loading") { LoadingView(message = "Loading episodes…") }
                    } else {
                        items(seasonEpisodes, key = { "ep:" + it.id }) { ep ->
                            EpisodeRow(
                                episode = ep,
                                isResume = ep.id == resumeEpisodeId,
                                onPlay = { startPlayback(ep) },
                                onPlayFromStart = { startPlayback(ep, startOver = true) },
                            )
                        }
                    }
                }
                val recs = result?.recommendations.orEmpty()
                if (recs.isNotEmpty()) {
                    item(key = "recs") {
                        MediaRail(
                            title = "More like this",
                            subtitle = "Recommendations by TMDB",
                            items = recs,
                            onItemClick = onOpenMedia,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
                val notes = buildList {
                    result?.errors?.take(3)?.forEach { add(it) }
                    media.certification?.takeIf { it.isNotBlank() }?.let { if (isTv) add("Rated $it") }
                }
                if (notes.isNotEmpty()) {
                    item(key = "notes") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            notes.distinct().forEach { note ->
                                Text("• $note", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsHeader(
    media: UnifiedMedia,
    resumeLabel: String?,
    inLibrary: Boolean,
    hasEpisodes: Boolean,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onToggleLibrary: () -> Unit,
    onPlayTrailer: () -> Unit,
) {
    val isTv = LocalIsTv.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isTv) Modifier.height(420.dp) else Modifier.aspectRatio(16f / 11f)),
    ) {
        PosterImage(
            url = media.landscapePoster ?: media.background ?: media.poster,
            contentDescription = media.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            fallbackTitle = media.title,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x66000000),
                        0.4f to Color(0x22000000),
                        1f to AyzalColors.Black,
                    ),
                ),
        )
        FocusableScale(
            onClick = onBack,
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = AyzalColors.White,
                modifier = Modifier
                    .padding(10.dp)
                    .size(20.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EcosystemBadge(media.ecosystem)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = listOfNotNull(
                        media.displayYear().takeIf { it.isNotBlank() },
                        media.certification?.takeIf { it.isNotBlank() },
                        media.runtime?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = media.title,
                color = AyzalColors.White,
                style = if (isTv) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val rating = media.rating
            if (rating != null && rating > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "★ ${"%.1f".format(rating)}" + if (media.genres.isNotEmpty()) "  •  " + media.genres.take(3).joinToString(" • ") else "",
                    color = AyzalColors.Success,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val playLabel = when {
                    media.mediaType == MediaType.SERIES && resumeLabel != null -> "Resume"
                    media.mediaType == MediaType.SERIES -> "Play S1 E1"
                    resumeLabel != null -> "Resume"
                    else -> "Play"
                }
                PrimaryButton(
                    text = playLabel,
                    onClick = onPlay,
                    icon = Icons.Filled.PlayArrow,
                    enabled = media.mediaType != MediaType.SERIES || hasEpisodes,
                )
                SecondaryButton(
                    text = if (inLibrary) "In My List" else "My List",
                    onClick = onToggleLibrary,
                    icon = if (inLibrary) Icons.Filled.Check else Icons.Filled.Add,
                    compact = false,
                )
                if (!media.trailerYtId.isNullOrBlank()) {
                    SecondaryButton(text = "Trailer", onClick = onPlayTrailer)
                }
            }
            val resumeText = resumeLabel
            if (resumeText != null && media.mediaType != MediaType.SERIES) {
                Spacer(Modifier.height(6.dp))
                Text(resumeText, color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DetailsInfo(media: UnifiedMedia, result: DetailsResult?) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        if (media.cast.isNotEmpty()) {
            InfoRow("Cast", media.cast.take(8).joinToString(", ") { credit ->
                if (credit.character.isNullOrBlank()) credit.name else "${credit.name} (${credit.character.orEmpty()})"
            })
        }
        if (media.director.isNotEmpty()) InfoRow("Director", media.director.joinToString(", "))
        if (media.writer.isNotEmpty()) InfoRow("Writers", media.writer.joinToString(", "))
        if (media.genres.isNotEmpty()) InfoRow("Genres", media.genres.joinToString(", "))
        if (!media.country.isNullOrBlank()) InfoRow("Country", media.country.orEmpty())
        if (!media.status.isNullOrBlank()) InfoRow("Status", media.status.orEmpty())
        val sources = result?.sources.orEmpty()
        if (sources.isNotEmpty()) InfoRow("Metadata", sources.distinct().joinToString(" · "))
    }
}

@Composable
private fun EpisodeRow(
    episode: UnifiedEpisode,
    isResume: Boolean,
    onPlay: () -> Unit,
    onPlayFromStart: () -> Unit,
) {
    FocusableScale(
        onClick = if (episode.available) onPlay else onPlayFromStart,
        enabled = episode.available,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp),
    ) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(118.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(6.dp)),
            ) {
                PosterImage(
                    url = episode.thumbnail,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xB3000000))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = AyzalColors.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${episode.season}×${episode.episode.toString().padStart(2, '0')}  ${episode.title}",
                    color = AyzalColors.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOfNotNull(
                    isResume.takeIf { it }?.let { "Continue watching" },
                    episode.runtime?.takeIf { it.isNotBlank() },
                    episode.released?.takeIf { it.isNotBlank() },
                    episode.rating?.takeIf { it > 0 }?.let { "★ ${"%.1f".format(it)}" },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 2.dp))
                }
                if (!episode.overview.orEmpty().isBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = episode.overview.orEmpty(),
                        color = AyzalColors.Muted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (focused) 4 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
