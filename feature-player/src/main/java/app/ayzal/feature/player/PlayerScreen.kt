package app.ayzal.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwitchVideo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.PlaybackRequest
import app.ayzal.core.model.PlaybackRequestStore
import app.ayzal.core.model.StreamType
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.core.model.UnifiedStream
import app.ayzal.core.util.StreamUtils
import app.ayzal.core.util.TimeUtils
import app.ayzal.database.AppSettings
import app.ayzal.player.AyzalPlayer
import app.ayzal.player.TrackChoice
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.provider.manager.StreamBundle
import app.ayzal.provider.manager.StreamEngine
import app.ayzal.ui.components.AyzalIconButton
import app.ayzal.ui.components.EcosystemBadge
import app.ayzal.ui.components.EmptyView
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.components.PosterImage
import app.ayzal.ui.components.PrimaryButton
import app.ayzal.ui.components.SecondaryButton
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PlayerSheet { SOURCES, EPISODES, SUBTITLES, AUDIO, SPEED }

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

private fun trackKey(choice: TrackChoice): String = "${choice.language.orEmpty()}|${choice.label}"

/**
 * The single Media3 player used by every ecosystem. Handles:
 *  - gathering sources (with source picker), automatic selection of the best playable stream;
 *  - external + embedded subtitles and audio track selection, playback speed;
 *  - resume from saved progress, periodic progress saving, auto-play next episode;
 *  - automatic fallback to the next playable source when a stream fails.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    container: AyzalContainer,
    profileId: Long,
    onBack: () -> Unit,
    onOpenDetails: (UnifiedMedia) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val isTv = LocalIsTv.current
    val scope = rememberCoroutineScope()
    val request by PlaybackRequestStore.current.collectAsState()

    val ayzalPlayer = remember { AyzalPlayer(context) }
    val player = ayzalPlayer.player

    var media by remember { mutableStateOf<UnifiedMedia?>(null) }
    var episode by remember { mutableStateOf<UnifiedEpisode?>(null) }
    var episodes by remember { mutableStateOf<List<UnifiedEpisode>>(emptyList()) }
    var bundle by remember { mutableStateOf<StreamBundle?>(null) }
    var loadingStreams by remember { mutableStateOf(false) }
    var streamError by remember { mutableStateOf<String?>(null) }
    var currentStream by remember { mutableStateOf<UnifiedStream?>(null) }
    var failedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var ended by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var speed by remember { mutableStateOf(1f) }
    var audioTracks by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var textTracks by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var chosenTextKey by remember { mutableStateOf<String?>(null) }
    var chosenAudioKey by remember { mutableStateOf<String?>(null) }
    var settings by remember { mutableStateOf(AppSettings()) }
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var historySavedFor by remember { mutableStateOf<String?>(null) }
    var lastTracksSignature by remember { mutableStateOf("") }
    var loadGeneration by remember { mutableIntStateOf(0) }

    /* ------------------------------------- helpers ------------------------------------- */

    fun nextEpisodeOf(): UnifiedEpisode? {
        val cur = episode ?: return null
        if (episodes.isEmpty()) return null
        var idx = episodes.indexOfFirst { it.id == cur.id }
        if (idx < 0) idx = episodes.indexOfFirst { it.season == cur.season && it.episode == cur.episode }
        if (idx < 0) return null
        for (i in (idx + 1) until episodes.size) {
            if (episodes[i].available) return episodes[i]
        }
        return null
    }

    fun saveProgressNow(positionOverride: Long? = null, durationOverride: Long? = null, recordHistory: Boolean = false) {
        val m = media ?: return
        val ep = episode
        val pos = positionOverride ?: runCatching { player.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
        val dur = durationOverride
            ?: runCatching { player.duration }.getOrDefault(0L).takeIf { it > 0L }
            ?: durationMs
        if (pos <= 0L) return
        val providerId = currentStream?.providerId
        container.appScope.launch {
            runCatching {
                container.progressRepository.saveProgress(profileId, m, ep, pos, dur, providerId, recordHistory)
            }
        }
    }

    fun applyTrackPreferences() {
        val textKey = chosenTextKey
        when {
            textKey == "off" -> ayzalPlayer.disableText()
            textKey != null -> {
                ayzalPlayer.enableText()
                textTracks.firstOrNull { trackKey(it) == textKey }?.let { ayzalPlayer.selectTrack(it) }
            }
            else -> {
                val pref = settings.defaultSubtitleLang
                if (pref.isBlank() || pref.equals("off", true)) ayzalPlayer.disableText() else ayzalPlayer.preferSubtitleLanguage(pref)
            }
        }
        val audioKey = chosenAudioKey
        if (audioKey != null) {
            audioTracks.firstOrNull { trackKey(it) == audioKey }?.let { ayzalPlayer.selectTrack(it) }
        } else if (settings.defaultAudioLang.isNotBlank()) {
            ayzalPlayer.preferAudioLanguage(settings.defaultAudioLang)
        }
    }

    fun beginPlayback(stream: UnifiedStream, startPositionMs: Long, autoPlay: Boolean) {
        currentStream = stream
        errorMessage = null
        streamError = null
        ended = false
        historySavedFor = null
        lastTracksSignature = ""
        chosenTextKey = null
        chosenAudioKey = null
        audioTracks = emptyList()
        textTracks = emptyList()
        positionMs = startPositionMs.coerceAtLeast(0L)
        val externalSubs = (bundle?.subtitles.orEmpty() + stream.subtitles).distinctBy { it.url }
        try {
            ayzalPlayer.play(stream, startPositionMs.coerceAtLeast(0L), externalSubs, playWhenReady = autoPlay)
            ayzalPlayer.setSpeed(speed)
        } catch (t: Throwable) {
            errorMessage = "Could not start playback: ${t.message ?: "unknown error"}"
            currentStream = null
        }
    }

    fun loadFor(
        targetMedia: UnifiedMedia,
        targetEpisode: UnifiedEpisode?,
        startOver: Boolean,
        preferredId: String?,
    ) {
        val generation = loadGeneration + 1
        loadGeneration = generation
        media = targetMedia
        episode = targetEpisode
        loadingStreams = true
        streamError = null
        errorMessage = null
        ended = false
        currentStream = null
        failedIds = emptySet()
        bundle = null
        chosenTextKey = null
        chosenAudioKey = null
        lastTracksSignature = ""
        historySavedFor = null
        audioTracks = emptyList()
        textTracks = emptyList()
        positionMs = 0L
        durationMs = 0L
        runCatching {
            player.stop()
            player.clearMediaItems()
        }
        scope.launch {
            val gathered = try {
                container.streamEngine.gather(targetMedia, targetEpisode)
            } catch (t: Throwable) {
                if (generation == loadGeneration) {
                    loadingStreams = false
                    streamError = t.message ?: "Could not gather sources"
                }
                return@launch
            }
            if (generation != loadGeneration) return@launch
            bundle = gathered
            loadingStreams = false
            if (gathered.streams.isEmpty()) {
                streamError = gathered.errors.firstOrNull() ?: "No sources were found from your enabled providers."
                return@launch
            }
            val playable = gathered.playable
            if (playable.isEmpty()) {
                streamError = "Found ${gathered.streams.size} source(s), but none can be played directly (P2P or external links only). Open the source list to inspect them."
                return@launch
            }
            val resumePosition = if (startOver) {
                0L
            } else {
                val saved = runCatching {
                    container.progressRepository.get(profileId, targetMedia.id, targetEpisode?.season ?: 0, targetEpisode?.episode ?: 0)
                }.getOrNull()
                if (saved != null && !saved.watched && saved.positionMs > 10_000L &&
                    (saved.durationMs <= 0L || saved.positionMs < (saved.durationMs * 0.95).toLong())
                ) {
                    saved.positionMs
                } else {
                    0L
                }
            }
            val preferred = preferredId?.let { id -> playable.firstOrNull { it.id == id } }
            if (generation != loadGeneration) return@launch
            beginPlayback(preferred ?: playable.first(), resumePosition, autoPlay = true)
        }
    }

    fun handlePlayerError(error: PlaybackException) {
        val failed = currentStream
        val newFailed = if (failed != null) failedIds + failed.id else failedIds
        failedIds = newFailed
        saveProgressNow()
        val fallback = bundle?.streams?.firstOrNull { it.isDirectlyPlayable && it.id !in newFailed }
        if (fallback != null) {
            errorMessage = "Source failed (${failed?.sourceName ?: "unknown"}). Trying ${fallback.sourceName}…"
            beginPlayback(fallback, positionMs.coerceAtLeast(0L), autoPlay = true)
        } else {
            errorMessage = "Playback failed: ${error.errorCodeName.ifBlank { "unknown error" }}. Pick another source or retry."
            currentStream = null
            runCatching { player.stop() }
        }
    }

    fun handleEnded() {
        ended = true
        val dur = runCatching { player.duration }.getOrDefault(0L).takeIf { it > 0L } ?: durationMs
        saveProgressNow(positionOverride = dur, durationOverride = dur, recordHistory = true)
        val next = nextEpisodeOf()
        val m = media
        if (settings.autoPlayNext && next != null && m != null) {
            scope.launch {
                delay(1200)
                // Auto-advance only if playback is still in the finished state and nothing was restarted manually.
                if (ended && currentStream != null && nextEpisodeOf()?.id == next.id && media?.id == m.id) {
                    loadFor(m, next, startOver = true, preferredId = null)
                }
            }
        }
    }

    /* ------------------------------------ listeners ------------------------------------ */

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    val d = player.duration
                    if (d > 0L) durationMs = d
                }
                if (state == Player.STATE_ENDED) handleEnded()
            }

            override fun onTracksChanged(tracks: Tracks) {
                val refreshedAudio = ayzalPlayer.audioTracks()
                val refreshedText = ayzalPlayer.textTracks()
                audioTracks = refreshedAudio
                textTracks = refreshedText
                val signature = (refreshedAudio + refreshedText).joinToString(";") { trackKey(it) }
                if (signature != lastTracksSignature) {
                    lastTracksSignature = signature
                    applyTrackPreferences()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                handlePlayerError(error)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
        }
    }

    // Initial request -> gather & play.
    LaunchedEffect(request) {
        val req = request ?: return@LaunchedEffect
        settings = runCatching { container.settingsStore.current() }.getOrDefault(AppSettings())
        episodes = req.episodes
        loadFor(req.media, req.episode, startOver = req.startOver, preferredId = req.preferredStreamId)
        if (req.episodes.isEmpty() && req.media.mediaType == MediaType.SERIES) {
            launch {
                val loaded = runCatching { container.detailsEngine.load(req.media) }.getOrNull()
                val eps = loaded?.media?.episodes.orEmpty()
                if (eps.isNotEmpty()) {
                    episodes = eps
                }
            }
        }
    }

    // Progress polling + periodic saving.
    LaunchedEffect(player) {
        var tick = 0
        while (true) {
            delay(500)
            tick++
            if (currentStream != null) {
                val pos = runCatching { player.currentPosition }.getOrDefault(0L)
                val dur = runCatching { player.duration }.getOrDefault(0L)
                if (pos > 0L) positionMs = pos
                if (dur > 0L) durationMs = dur
                val m = media
                if (pos > 0L && dur > 0L && m != null && player.isPlaying) {
                    val key = "${m.id}|${episode?.id ?: episode?.let { "${it.season}:${it.episode}" }.orEmpty()}|${currentStream?.id}"
                    val firstSave = historySavedFor != key && pos > 5_000L
                    if (firstSave) historySavedFor = key
                    if (firstSave || tick % 10 == 0) saveProgressNow(recordHistory = firstSave)
                }
            }
        }
    }

    // Save on stop; orientation, immersive mode and release on enter/exit.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                saveProgressNow()
                runCatching { if (player.isPlaying) player.pause() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        val window = activity?.window
        if (window != null) {
            if (!isTv) {
                runCatching { activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE }
            }
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            saveProgressNow()
            runCatching {
                ayzalPlayer.release()
            }
            if (window != null) {
                runCatching { WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars()) }
                if (!isTv) runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            }
        }
    }

    /* --------------------------------------- UI ---------------------------------------- */

    val currentMedia = media
    Box(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        if (currentMedia == null) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                SecondaryButton(text = "Back", onClick = onBack, compact = true)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (request == null) {
                        EmptyView(
                            title = "Nothing to play",
                            message = "Pick a title and choose a source to start watching.",
                            actionLabel = "Go back",
                            onAction = onBack,
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Preparing playback…", color = AyzalColors.Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = ayzalPlayer.player
                        setUseController(true)
                        controllerShowTimeoutMs = 4000
                        controllerAutoShow = true
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        keepScreenOn = true
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { view ->
                    if (view.player !== ayzalPlayer.player) view.player = ayzalPlayer.player
                },
            )

            // Top overlay: back, title, actions
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xDD000000), Color(0x66000000), Color.Transparent)))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AyzalIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", onClick = onBack)
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentMedia.title,
                        color = AyzalColors.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitleLine = buildString {
                        episode?.let { if (it.episode > 0) append("S${it.season} E${it.episode} · ") }
                        currentStream?.let { append("${it.sourceName} · ${it.ecosystem.label}") }
                            ?: append(if (loadingStreams) "Finding sources…" else "No source selected")
                    }
                    Text(
                        text = subtitleLine,
                        color = AyzalColors.Muted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (currentMedia.mediaType == MediaType.SERIES && episodes.isNotEmpty()) {
                    AyzalIconButton(icon = Icons.Filled.PlaylistPlay, contentDescription = "Episodes", onClick = { sheet = PlayerSheet.EPISODES })
                }
                AyzalIconButton(icon = Icons.Filled.SwitchVideo, contentDescription = "Sources", onClick = { sheet = PlayerSheet.SOURCES })
                AyzalIconButton(icon = Icons.Filled.Subtitles, contentDescription = "Subtitles", onClick = { sheet = PlayerSheet.SUBTITLES })
                AyzalIconButton(icon = Icons.Filled.Audiotrack, contentDescription = "Audio", onClick = { sheet = PlayerSheet.AUDIO })
                AyzalIconButton(icon = Icons.Filled.Speed, contentDescription = "Playback speed", onClick = { sheet = PlayerSheet.SPEED })
            }

            // Buffer / non-fatal message strip
            if (!errorMessage.isNullOrBlank() && currentStream != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = AyzalColors.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC2A0A0C))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            // Loading sources overlay
            if (loadingStreams) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xAA000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("Finding sources across your providers…", color = AyzalColors.White, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text("Nuvio · Stremio · CloudStream", color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Error overlay (no stream playing)
            if (!loadingStreams && currentStream == null && !streamError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AyzalColors.Surface)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("No playable source", color = AyzalColors.White, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = (streamError ?: errorMessage).orEmpty(),
                            color = AyzalColors.Muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val firstError = bundle?.errors?.firstOrNull()
                        if (!firstError.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("First provider error: $firstError", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if ((bundle?.streams?.isNotEmpty() == true)) {
                                PrimaryButton(text = "View sources", onClick = { sheet = PlayerSheet.SOURCES }, compact = true)
                            }
                            SecondaryButton(
                                text = "Retry",
                                onClick = { loadFor(currentMedia, episode, startOver = false, preferredId = null) },
                                icon = Icons.Filled.Refresh,
                                compact = true,
                            )
                            SecondaryButton(text = "Back", onClick = onBack, compact = true)
                        }
                    }
                }
            }

            // Ended overlay
            if (ended && !loadingStreams) {
                val next = nextEpisodeOf()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AyzalColors.Surface)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Playback finished", color = AyzalColors.White, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (next != null) "Up next: S${next.season} E${next.episode} · ${next.title}" else currentMedia.title,
                            color = AyzalColors.Muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (next != null) {
                                PrimaryButton(
                                    text = "Next episode",
                                    onClick = { loadFor(currentMedia, next, startOver = true, preferredId = null) },
                                    icon = Icons.Filled.PlayArrow,
                                    compact = true,
                                )
                            }
                            SecondaryButton(
                                text = "Replay",
                                onClick = { beginPlayback(currentStream ?: return@SecondaryButton, 0L, autoPlay = true) },
                                compact = true,
                                enabled = currentStream != null,
                            )
                            SecondaryButton(text = "Details", onClick = { onOpenDetails(currentMedia) }, compact = true)
                            SecondaryButton(text = "Back", onClick = onBack, compact = true)
                        }
                    }
                }
            }
        }
    }

    // Bottom sheets
    val activeSheet = sheet
    if (activeSheet != null && currentMedia != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheet = null },
            sheetState = sheetState,
            containerColor = AyzalColors.Surface,
            contentColor = AyzalColors.White,
        ) {
            when (activeSheet) {
                PlayerSheet.SOURCES -> SourcesSheet(
                    bundle = bundle,
                    currentStreamId = currentStream?.id,
                    failedIds = failedIds,
                    loading = loadingStreams,
                    onSelect = { stream ->
                        sheet = null
                        if (stream.isDirectlyPlayable) {
                            if (stream.id != currentStream?.id) {
                                beginPlayback(stream, positionMs.coerceAtLeast(0L), autoPlay = true)
                            }
                        } else {
                            errorMessage = "This ${stream.streamType.label} source cannot be played directly in AYZAL v1."
                        }
                    },
                )
                PlayerSheet.EPISODES -> EpisodesSheet(
                    episodes = episodes,
                    currentEpisodeId = episode?.id,
                    currentSeason = episode?.season,
                    currentEpisode = episode?.episode,
                    onSelect = { selected ->
                        sheet = null
                        if (selected.id != episode?.id) {
                            loadFor(currentMedia, selected, startOver = true, preferredId = null)
                        }
                    },
                )
                PlayerSheet.SUBTITLES -> SubtitlesSheet(
                    tracks = textTracks,
                    chosenKey = chosenTextKey,
                    autoLanguage = settings.defaultSubtitleLang,
                    onOff = {
                        chosenTextKey = "off"
                        ayzalPlayer.disableText()
                        sheet = null
                    },
                    onAuto = {
                        chosenTextKey = null
                        applyTrackPreferences()
                        sheet = null
                    },
                    onSelect = { choice ->
                        chosenTextKey = trackKey(choice)
                        ayzalPlayer.enableText()
                        ayzalPlayer.selectTrack(choice)
                        sheet = null
                    },
                )
                PlayerSheet.AUDIO -> AudioSheet(
                    tracks = audioTracks,
                    chosenKey = chosenAudioKey,
                    onSelect = { choice ->
                        chosenAudioKey = trackKey(choice)
                        ayzalPlayer.selectTrack(choice)
                        sheet = null
                    },
                    onAuto = {
                        chosenAudioKey = null
                        applyTrackPreferences()
                        sheet = null
                    },
                )
                PlayerSheet.SPEED -> SpeedSheet(
                    current = speed,
                    onSelect = { value ->
                        speed = value
                        ayzalPlayer.setSpeed(value)
                        sheet = null
                    },
                )
            }
        }
    }
}

/* --------------------------------------- sheets ---------------------------------------- */

@Composable
private fun SheetHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
        Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleLarge)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = AyzalColors.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SourcesSheet(
    bundle: StreamBundle?,
    currentStreamId: String?,
    failedIds: Set<String>,
    loading: Boolean,
    onSelect: (UnifiedStream) -> Unit,
) {
    SheetHeader(
        title = "Sources",
        subtitle = when {
            loading -> "Searching providers…"
            bundle == null -> "No sources loaded yet"
            else -> StreamEngine.summary(bundle) + " · ranked by quality and reliability"
        },
    )
    val streams = bundle?.streams.orEmpty()
    if (streams.isEmpty()) {
        Text(
            text = if (loading) "Gathering sources…" else "No sources found. Try another title or enable more providers.",
            color = AyzalColors.Muted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
        Spacer(Modifier.height(24.dp))
        return
    }
    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 28.dp)) {
        items(streams, key = { it.id }) { stream ->
            SourceRow(
                stream = stream,
                isCurrent = stream.id == currentStreamId,
                failed = stream.id in failedIds,
                onClick = { onSelect(stream) },
            )
        }
    }
}

@Composable
private fun SourceRow(stream: UnifiedStream, isCurrent: Boolean, failed: Boolean, onClick: () -> Unit) {
    FocusableScale(
        onClick = onClick,
        enabled = !isCurrent,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        shape = RoundedCornerShape(10.dp),
    ) { _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isCurrent) Color(0xFF241012) else AyzalColors.Card, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stream.sourceName,
                        color = AyzalColors.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    stream.quality?.let { q ->
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = q,
                            color = AyzalColors.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (q == "CAM") AyzalColors.Dim else AyzalColors.Red)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = listOfNotNull(
                        stream.streamType.label,
                        stream.ecosystem.label,
                        stream.providerName.takeIf { it.isNotBlank() && it != stream.sourceName },
                        stream.videoSize?.let { StreamUtils.formatSize(it) }?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!stream.description.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stream.description.orEmpty(),
                        color = AyzalColors.Dim,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val warnings = buildList {
                    if (!stream.isDirectlyPlayable) add("Not directly playable in v1")
                    if (stream.requestHeaders.isNotEmpty()) add("Requires headers")
                    if (failed) add("Failed earlier")
                }
                if (warnings.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = warnings.joinToString(" · "),
                        color = if (failed) AyzalColors.Red else AyzalColors.Dim,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            if (isCurrent) {
                Text("NOW PLAYING", color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play source", tint = AyzalColors.White)
            }
        }
    }
}

@Composable
private fun EpisodesSheet(
    episodes: List<UnifiedEpisode>,
    currentEpisodeId: String?,
    currentSeason: Int?,
    currentEpisode: Int?,
    onSelect: (UnifiedEpisode) -> Unit,
) {
    SheetHeader(title = "Episodes", subtitle = "${episodes.size} episode(s)")
    if (episodes.isEmpty()) {
        Text("No episode list available for this title.", color = AyzalColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(18.dp))
        Spacer(Modifier.height(24.dp))
        return
    }
    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 28.dp)) {
        items(episodes, key = { it.id }) { ep ->
            val isCurrent = ep.id == currentEpisodeId || (ep.season == currentSeason && ep.episode == currentEpisode)
            FocusableScale(
                onClick = { onSelect(ep) },
                enabled = ep.available && !isCurrent,
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                shape = RoundedCornerShape(10.dp),
            ) { _ ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isCurrent) Color(0xFF241012) else AyzalColors.Card, RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.width(112.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp))) {
                        PosterImage(url = ep.thumbnail, contentDescription = ep.title, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "S${ep.season} E${ep.episode.toString().padStart(2, '0')} · ${ep.title}",
                            color = AyzalColors.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!ep.overview.isNullOrBlank()) {
                            Text(
                                text = ep.overview.orEmpty(),
                                color = AyzalColors.Muted,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (isCurrent) {
                        Text("NOW PLAYING", color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    FocusableScale(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
        shape = RoundedCornerShape(10.dp),
    ) { _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) Color(0xFF241012) else AyzalColors.Card, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
            if (selected) {
                Text("✓", color = AyzalColors.Red, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SubtitlesSheet(
    tracks: List<TrackChoice>,
    chosenKey: String?,
    autoLanguage: String,
    onOff: () -> Unit,
    onAuto: () -> Unit,
    onSelect: (TrackChoice) -> Unit,
) {
    SheetHeader(title = "Subtitles", subtitle = "${tracks.size} track(s) available for this source")
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        item(key = "off") {
            OptionRow(
                title = "Off",
                subtitle = "Disable all subtitles",
                selected = chosenKey == "off",
                onClick = onOff,
            )
        }
        item(key = "auto") {
            OptionRow(
                title = "Automatic",
                subtitle = if (autoLanguage.isBlank() || autoLanguage.equals("off", true)) {
                    "No preferred subtitle language set"
                } else {
                    "Prefer ${AyzalPlayer.localeName(autoLanguage)} when available"
                },
                selected = chosenKey == null,
                onClick = onAuto,
            )
        }
        items(tracks, key = { "track:${it.groupIndex}:${it.trackIndex}" }) { choice ->
            OptionRow(
                title = choice.label,
                subtitle = choice.language?.let { AyzalPlayer.localeName(it) },
                selected = chosenKey != null && chosenKey == trackKey(choice),
                onClick = { onSelect(choice) },
            )
        }
        if (tracks.isEmpty()) {
            item(key = "none") {
                Text(
                    text = "No embedded or external subtitle tracks were found for this source.",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun AudioSheet(
    tracks: List<TrackChoice>,
    chosenKey: String?,
    onSelect: (TrackChoice) -> Unit,
    onAuto: () -> Unit,
) {
    SheetHeader(title = "Audio", subtitle = "${tracks.size} track(s) available for this source")
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        item(key = "auto") {
            OptionRow(
                title = "Automatic",
                subtitle = "Let the player and your default audio language decide",
                selected = chosenKey == null,
                onClick = onAuto,
            )
        }
        items(tracks, key = { "track:${it.groupIndex}:${it.trackIndex}" }) { choice ->
            OptionRow(
                title = choice.label,
                subtitle = choice.language?.let { AyzalPlayer.localeName(it) },
                selected = (chosenKey != null && chosenKey == trackKey(choice)) || (chosenKey == null && choice.selected),
                onClick = { onSelect(choice) },
            )
        }
        if (tracks.isEmpty()) {
            item(key = "none") {
                Text(
                    text = "Audio tracks appear once the stream has loaded. If this source has multiple languages they will be listed here.",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun SpeedSheet(current: Float, onSelect: (Float) -> Unit) {
    SheetHeader(title = "Playback speed", subtitle = "Applies to the current stream")
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        items(SPEED_OPTIONS) { value ->
            val label = when (value) {
                0.5f -> "0.5×"
                0.75f -> "0.75×"
                1f -> "Normal (1×)"
                1.25f -> "1.25×"
                1.5f -> "1.5×"
                2f -> "2×"
                else -> "${value}×"
            }
            OptionRow(
                title = label,
                selected = kotlin.math.abs(current - value) < 0.01f,
                onClick = { onSelect(value) },
            )
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

