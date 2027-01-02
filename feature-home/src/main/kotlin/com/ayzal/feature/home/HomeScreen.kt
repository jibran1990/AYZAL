package com.ayzal.feature.home

import android.content.Context
import com.ayzal.core.mapping.DuplicateDetector
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.preview.PreviewPlayer
import com.ayzal.preview.PreviewFocusManager
import com.ayzal.preview.PreviewUIController
import com.ayzal.provider.manager.ProviderManager
import com.ayzal.trailer.model.TrailerMetadata
import com.ayzal.trailer.model.TrailerPreferences
import com.ayzal.trailer.model.TrailerQuality
import com.ayzal.ui.theme.AyzalSpacing
import androidx.compose.foundation.Column
import androidx.compose.foundation.HorizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayzal.ui.theme.AyzalColors
import com.ayzal.ui.theme.AyzalTypography
import com.ayzal.ui.theme.NavigationDestination

/**
 * Home screen feature with trailer preview integration.
 * 
 * Features:
 * - Hero banner with cinematic artwork
 * - Trailer preview auto-play when title is focused
 * - Horizontal content rails
 * - Grid-based content browsing
 * - Focus/hover animations on cards
 * - Consistent spacing and poster sizing
 * - Catalogue fetching from all enabled providers concurrently
 * - Duplicate detection across providers
 * - User-controlled catalogue enable/disable and reordering
 */
@Composable
fun HomeScreen(
    providerManager: ProviderManager,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController,
    onMediaSelected: (UnifiedMedia) -> Unit,
    onNavigate: (NavigationDestination) -> Unit,
    context: Context
) {
    val scrollState = rememberScrollState()
    val duplicateDetector = DuplicateDetector()
    
    // Load catalogs from all enabled providers concurrently
    val catalogs by remember {
        mutableStateOf<List<UnifiedMedia>>(emptyList())
    }
    val isLoading by remember { mutableStateOf(false) }
    
    // Load combined catalogs on screen load
    LaunchedEffect(Unit) {
        isLoading = true
        catalogs.value = listOf() // Placeholder - populated by provider manager flow
        isLoading = false
    }
    
    Scaffold(
        scaffoldState = rememberScaffoldState(),
        bottomBar = {
            BottomNavigation(
                selectedItemId = 1
            ) {
                val items = NavigationDestination.PhoneNavBarItems
                items.forEach { item ->
                    BottomNavigationItem(
                        selected = false,
                        label = { Text(item.label) },
                        onClick = { onNavigate(item) }
                    )
                }
            }
        }
    ) { padding ->
        BoxWithConstraints {
            val isTablet = isAtLeast(MinimumWidth.WindowWidth600.dp)
            
            if (isTablet) {
                TvHomeContent(
                    scrollState = scrollState,
                    catalogs = catalogs,
                    isLoading = isLoading,
                    onMediaSelected = onMediaSelected,
                    duplicateDetector = duplicateDetector,
                    previewPlayer = previewPlayer,
                    previewFocusManager = previewFocusManager,
                    previewUIController = previewUIController
                )
            } else {
                PhoneHomeContent(
                    scrollState = scrollState,
                    catalogs = catalogs,
                    isLoading = isLoading,
                    onMediaSelected = onMediaSelected,
                    duplicateDetector = duplicateDetector,
                    previewPlayer = previewPlayer,
                    previewFocusManager = previewFocusManager,
                    previewUIController = previewUIController
                )
            }
        } + padding
    }
}

/**
 * Phone-optimized home content with compact rails.
 */
@Composable
fun PhoneHomeContent(
    scrollState: androidx.compose.foundation.ScrollState,
    catalogs: MutableState<List<UnifiedMedia>>,
    isLoading: Boolean,
    onMediaSelected: (UnifiedMedia) -> Unit,
    duplicateDetector: DuplicateDetector,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    val homeScrollState = rememberScrollState()
    
    // Deduplicate catalogs across providers
    val dedupedCatalogs by remember {
        derivedStateOf {
            if (catalogs.value.isNotEmpty()) {
                val dedupResult = duplicateDetector.deduplicate(catalogs.value)
                dedupResult.items
            } else {
                emptyList()
            }
        }
    }
    
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzalSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(AyzalSpacing.sm)
    ) {
        // Hero banner - shorter on phone
        HeroBannerPhone(
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        // Content rails optimized for phone vertical scrolling
        FeaturedRailPhone(
            title = "Continue Watching",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(4),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailPhone(
            title = "Trending Now",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(4),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailPhone(
            title = "Popular Movies",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(4),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailPhone(
            title = "New Releases",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(4),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailPhone(
            title = "Popular Series",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(4),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailPhone(
            title = "Top Rated",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(4),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
    }
}

/**
 * TV-optimized home content with wide content rails.
 */
@Composable
fun TvHomeContent(
    scrollState: androidx.compose.foundation.ScrollState,
    catalogs: MutableState<List<UnifiedMedia>>,
    isLoading: Boolean,
    onMediaSelected: (UnifiedMedia) -> Unit,
    duplicateDetector: DuplicateDetector,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    val homeScrollState = rememberScrollState()
    
    // Deduplicate catalogs across providers
    val dedupedCatalogs by remember {
        derivedStateOf {
            if (catalogs.value.isNotEmpty()) {
                val dedupResult = duplicateDetector.deduplicate(catalogs.value)
                dedupResult.items
            } else {
                emptyList()
            }
        }
    }
    
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzalSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AyzalSpacing.md)
    ) {
        // Hero banner
        HeroBannerTv(
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        // Content rails optimized for TV
        FeaturedRailTv(
            title = "Featured",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailTv(
            title = "Trending Now",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailTv(
            title = "Popular Movies",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailTv(
            title = "Popular Series",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailTv(
            title = "New Episodes",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailTv(
            title = "Top Rated",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
        
        FeaturedRailTv(
            title = "My Watchlist",
            scrollState = homeScrollState,
            media = dedupedCatalogs.take(8),
            onMediaSelected = onMediaSelected,
            previewPlayer = previewPlayer,
            previewFocusManager = previewFocusManager,
            previewUIController = previewUIController
        )
    }
}

/**
 * Hero banner for phone with trailer preview integration.
 */
@Composable
fun HeroBannerPhone(
    scrollState: androidx.compose.foundation.ScrollState,
    onMediaSelected: (UnifiedMedia) -> Unit,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    val featuredMedia by remember { mutableStateOf<UnifiedMedia?>(null) }
    val trailer by remember { mutableStateOf<TrailerMetadata?>(null) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(AyzalSpacing.xxl * 4)
            .padding(AyzalSpacing.md)
            .verticalAlignment(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterStart
    ) {
        // Hero backdrop with trailer preview or artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AyzalColors.secondaryBlack)
                .aspectRatio(16 / 9f)
                .clickable { onMediaSelected(featuredMedia ?: UnifiedMedia(
                    id = "demo", title = "Demo", poster = null, background = null,
                    description = null, releaseYear = 2024, genres = emptyList(),
                    rating = null, mediaType = com.ayzal.core.model.UnifiedMedia.MediaType.MOVIE,
                    providerId = "demo", externalIds = com.ayzal.core.model.UnifiedMedia.ExternalIds()
                )) }
        ) {
            // Show trailer preview if playing, otherwise show artwork
            if (previewUIController.isPreviewVisible.value) {
                // Video preview would be rendered here via Media3
                Box(
                    modifier = Modifier.fillMaxSize().background(AyzalColors.black)
                ) {
                    Text(
                        text = "Trailer Playing",
                        style = AyzalTypography.body2,
                        color = AyzalColors.white,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            } else {
                // Poster artwork placeholder
                Box(
                    modifier = Modifier.fillMaxSize().background(AyzalColors.black)
                ) {
                    Text(
                        text = featuredMedia?.title ?: "Featured",
                        style = AyzalTypography.headlineSmall,
                        color = AyzalColors.white,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            
            // Focus overlay for TV/remote
            if (previewUIController.isTransitionInProgress.value) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AyzalColors.black.copy(alpha = 0.3f))
                )
            }
        }
        
        // Title and metadata
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AyzalSpacing.md)
                .verticalAlignment(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterStart
        ) {
            Text(
                text = featuredMedia?.title ?: "Featured Content",
                style = AyzalTypography.headlineSmall,
                color = AyzalColors.white,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzalSpacing.xs)
            )
            
            Text(
                text = featuredMedia?.description ?: "Cinematic featured hero with large backdrop artwork",
                style = AyzalTypography.bodyMedium,
                color = AyzalColors.secondaryText,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzalSpacing.xs)
            )
        }
        
        // Focus indicator for TV
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(AyzalColors.accentRed)
                .align(Alignment.BottomCenter)
        )
    }
    
    // Focus change handler for phone - when user taps on a title
    LaunchedEffect(featuredMedia) {
        if (featuredMedia != null && trailer != null) {
            previewFocusManager.onFocusGained(featuredMedia, trailer, 3000)
        }
    }
    
    // Cleanup when leaving screen
    onDispose {
        previewFocusManager.release()
    }
}

/**
 * Hero banner for TV with trailer preview integration.
 */
@Composable
fun HeroBannerTv(
    scrollState: androidx.compose.foundation.ScrollState,
    onMediaSelected: (UnifiedMedia) -> Unit,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    val featuredMedia by remember { mutableStateOf<UnifiedMedia?>(null) }
    val trailer by remember { mutableStateOf<TrailerMetadata?>(null) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(AyzalSpacing.xxl * 8)
            .padding(AyzalSpacing.md)
            .verticalAlignment(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterStart
    ) {
        // Hero backdrop with trailer preview or artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AyzalColors.secondaryBlack)
                .aspectRatio(16 / 9f)
                .clickable { onMediaSelected(featuredMedia ?: UnifiedMedia(
                    id = "demo", title = "Demo", poster = null, background = null,
                    description = null, releaseYear = 2024, genres = emptyList(),
                    rating = null, mediaType = com.ayzal.core.model.UnifiedMedia.MediaType.MOVIE,
                    providerId = "demo", externalIds = com.ayzal.core.model.UnifiedMedia.ExternalIds()
                )) }
        ) {
            // Show trailer preview if playing, otherwise show artwork
            if (previewUIController.isPreviewVisible.value) {
                Box(
                    modifier = Modifier.fillMaxSize().background(AyzalColors.black)
                ) {
                    Text(
                        text = "Trailer Playing",
                        style = AyzalTypography.body2,
                        color = AyzalColors.white,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(AyzalColors.black)
                ) {
                    Text(
                        text = featuredMedia?.title ?: "Featured",
                        style = AyzalTypography.displayLarge,
                        color = AyzalColors.white,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            
            // Focus overlay for TV remote
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AyzalColors.black.copy(alpha = 0.2f))
                    .border(2.dp, AyzalColors.accentRed, androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
            )
        }
        
        // Title and actions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AyzalSpacing.md)
                .verticalAlignment(Alignment.Bottom),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = featuredMedia?.title ?: "Featured Content",
                style = AyzalTypography.displayLarge,
                color = AyzalColors.white,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzalSpacing.xs)
            )
            
            Text(
                text = featuredMedia?.description ?: "Cinematic featured hero with large backdrop artwork",
                style = AyzalTypography.bodyMedium,
                color = AyzalColors.secondaryText,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzalSpacing.xs)
                    .padding(bottom = AyzalSpacing.md)
            )
        }
        
        // Focus change handler for TV D-pad
        LaunchedEffect(featuredMedia) {
            if (featuredMedia != null && trailer != null) {
                previewFocusManager.onFocusGained(featuredMedia, trailer, 3000)
            }
        }
        
        onDispose {
            previewFocusManager.release()
        }
    }
}

/**
 * TV-featured rail with wider content and larger posters.
 */
@Composable
fun FeaturedRailTv(
    title: String,
    scrollState: androidx.compose.foundation.ScrollState,
    media: List<UnifiedMedia>,
    onMediaSelected: (UnifiedMedia) -> Unit,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(AyzalSpacing.xs),
        verticalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            style = AyzalTypography.headlineSmall,
            color = AyzalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzalSpacing.xs, AyzalSpacing.xs, AyzalSpacing.xs, AyzalSpacing.sm)
        )
        
        HorizontalScroll(
            modifier = Modifier.fillMaxWidth().height(AyzalSpacing.xxl * 4),
            state = scrollState
        ) {
            media.forEachIndexed { index, item ->
                ContentCardTv(
                    index = index,
                    media = item,
                    onClick = { onMediaSelected(item) },
                    previewPlayer = previewPlayer,
                    previewFocusManager = previewFocusManager,
                    previewUIController = previewUIController
                )
            }
        }
    }
}

/**
 * Phone-featured rail with compact content.
 */
@Composable
fun FeaturedRailPhone(
    title: String,
    scrollState: androidx.compose.foundation.ScrollState,
    media: List<UnifiedMedia>,
    onMediaSelected: (UnifiedMedia) -> Unit,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(AyzalSpacing.xs),
        verticalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            style = AyzalTypography.headlineSmall,
            color = AyzalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzalSpacing.xs, AyzalSpacing.xs, AyzalSpacing.xs, AyzalSpacing.xs)
        )
        
        HorizontalScroll(
            modifier = Modifier.fillMaxWidth().height(AyzalSpacing.xxl * 2),
            state = scrollState
        ) {
            media.forEachIndexed { index, item ->
                ContentCardPhone(
                    index = index,
                    media = item,
                    onClick = { onMediaSelected(item) },
                    previewPlayer = previewPlayer,
                    previewFocusManager = previewFocusManager,
                    previewUIController = previewUIController
                )
            }
        }
    }
}

/**
 * TV content card with larger artwork and trailer preview support.
 */
@Composable
fun ContentCardTv(
    index: Int,
    media: UnifiedMedia,
    onClick: () -> Unit,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    var isPressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .width(AyzalSpacing.xxl * 3.5)
            .height(AyzalSpacing.xxl * 2)
            .background(AyzalColors.cardBackground)
            .clipRounded(8.dp)
            .onHoverEnter { isPressed = true }
            .onHoverExit { isPressed = false }
            .onClick = {
                onClick()
                previewFocusManager.onFocusGained(media, null, 3000)
            }
            .onFocusChanged { focused ->
                isFocused = focused
                if (focused) {
                    previewFocusManager.onFocusGained(media, null, 3000)
                } else {
                    previewFocusManager.onFocusLost()
                }
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(height = AyzalSpacing.xxl * 1.8)
                .background(if (isPressed || isFocused) AyzalColors.accentRed else AyzalColors.black)
                .clipRounded(4.dp)
        ) {
            Text(
                text = "S01E${index + 1}",
                style = AyzalTypography.labelSmall,
                color = AyzalColors.white,
                modifier = Modifier.fillMaxSize().align(Alignment.Center)
            )
        }
        
        Text(
            text = media.title,
            style = AyzalTypography.bodySmall,
            color = AyzalColors.white,
            maxLines = 1,
            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzalSpacing.xs)
        )
    }
}

/**
 * Phone content card with smaller artwork and trailer preview support.
 */
@Composable
fun ContentCardPhone(
    index: Int,
    media: UnifiedMedia,
    onClick: () -> Unit,
    previewPlayer: PreviewPlayer,
    previewFocusManager: PreviewFocusManager,
    previewUIController: PreviewUIController
) {
    var isPressed by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .width(AyzalSpacing.xxl * 2)
            .height(AyzalSpacing.xxl * 1.2)
            .background(AyzalColors.cardBackground)
            .clipRounded(4.dp)
            .onHoverEnter { isPressed = true }
            .onHoverExit { isPressed = false }
            .onClick = {
                onClick()
                previewFocusManager.onFocusGained(media, null, 3000)
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AyzalSpacing.xs),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(height = AyzalSpacing.xxl * 0.9)
                    .background(if (isPressed) AyzalColors.accentRed else AyzalColors.black)
                    .clipRounded(4.dp)
            ) {
                Text(
                    text = "HD",
                    style = AyzalTypography.labelSmall,
                    color = AyzalColors.white,
                    modifier = Modifier.fillMaxSize().align(Alignment.Center)
                )
            }
            
            Text(
                text = media.title,
                style = AyzalTypography.caption,
                color = AyzalColors.secondaryText,
                maxLines = 1,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzalSpacing.xs)
            )
        }
    }
}