package com.ayzal.feature.home

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.provider.manager.ProviderManager
import androidx.compose.foundation.Column
import androidx.compose.foundation.HorizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentPlacement
import androidx.compose.ui.layout.layout
import androidx.compose.ui.paint.paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.*
import kotlinx.coroutines.launch
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalSpacing
import com.ayzal.ui.theme.NavigationDestination

/**
 * Home screen feature implementing Netflix-style browsing layout.
 * Features:
 * - Hero banner with cinematic artwork
 * - Horizontal content rails (Continue Watching, Trending, Popular, etc.)
 * - Grid-based content browsing
 * - Focus/hover animations on cards
 * - Consistent spacing and poster sizing
 */
@Composable
fun HomeScreen(
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit,
    onNavigate: (NavigationDestination) -> Unit
) {
    val scrollState = rememberScrollState()
    val isTablet = LocalContext.current.resources.configuration.screenSizeClass.isAtLeast(
        androidx.ui.platform.SizeClass.SizeClass_600dp
    )
    
    // Phone uses bottom navigation, TV uses side navigation
    val navBarItems = if (isTablet) {
        NavigationDestination.TvNavBarItems
    } else {
        NavigationDestination.PhoneNavBarItems
    }
    
    Scaffold(
        scaffoldState = rememberScaffoldState(),
        bottomBar = {
            if (!isTablet) {
                BottomNavigation(
                    selectedItemId = when {
                        onNavigate != null -> /* determined by current destination */
                        else -> R.id.nav_home
                    }
                ) {
                    navBarItems.forEach { item ->
                        BottomNavigationItem(
                            selected = false, // Placeholder
                            label = { Text(item.label) },
                            onClick = { onNavigate(item) }
                        )
                    }
                }
            } else {
                // TV side navigation placeholder
                Column(Modifier.fillMaxSize()) {
                    // Side nav would go here for TV
                }
            }
        }
    ) { padding ->
        BoxWithConstraints {
            if (isTablet) {
                // TV layout: wider rails, more spacing
                TvHomeContent(
                    scrollState = scrollState,
                    providerManager = providerManager,
                    onMediaSelected = onMediaSelected
                )
            } else {
                // Phone layout
                PhoneHomeContent(
                    scrollState = scrollState,
                    providerManager = providerManager,
                    onMediaSelected = onMediaSelected
                )
            }
        } + padding
    }
}

/**
 * TV-optimized home content with wide content rails.
 */
@Composable
fun TvHomeContent(
    scrollState: androidx.compose.foundation.ScrollState,
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    val homeScrollState = rememberScrollState()
    
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzaalSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
    ) {
        // Hero banner
        HeroBanner(
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        // Content rails optimized for TV
        FeaturedRailTv(
            title = "Featured",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailTv(
            title = "Trending Now",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailTv(
            title = "Popular Movies",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailTv(
            title = "Popular Series",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailTv(
            title = "New Episodes",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailTv(
            title = "Top Rated",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailTv(
            title = "My Watchlist",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
    }
}

/**
 * Phone-optimized home content with compact rails.
 */
@Composable
fun PhoneHomeContent(
    scrollState: androidx.compose.foundation.ScrollState,
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    val homeScrollState = rememberScrollState()
    
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzaalSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.sm)
    ) {
        // Hero banner - shorter on phone
        HeroBannerPhone(
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        // Content rails optimized for phone vertical scrolling
        FeaturedRailPhone(
            title = "Continue Watching",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailPhone(
            title = "Trending Now",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailPhone(
            title = "Popular Movies",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailPhone(
            title = "New Releases",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailPhone(
            title = "Popular Series",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
        
        FeaturedRailPhone(
            title = "Top Rated",
            scrollState = homeScrollState,
            onMediaSelected = onMediaSelected
        )
    }
}

/**
 * Hero banner for TV - large cinematic artwork.
 */
@Composable
fun HeroBanner(
    scrollState: androidx.compose.foundation.ScrollState,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(AyzaalSpacing.xxl * 8)
            .padding(AyzaalSpacing.md)
            .verticalAlignment(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterStart
    ) {
        // Hero backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AyzaalColors.secondaryBlack)
                .aspectRatio(16 / 9)
        ) {
            // Placeholder for hero artwork
            Text(
                text = "Featured Movie",
                style = AyzaalTypography.displayLarge,
                color = AyzaalColors.white,
                modifier = Modifier.fillMaxSize().align(Alignment.Center)
            )
        }
        
        // Title and action
        Text(
            text = "Featured",
            style = AyzaalTypography.headlineMedium,
            color = AyzaalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs)
        )
        
        // Description
        Text(
            text = "Cinematic featured hero with large backdrop artwork",
            style = AyzaalTypography.bodyMedium,
            color = AyzaalColors.secondaryText,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs)
        )
    }
}

/**
 * Hero banner for phone - compact version.
 */
@Composable
fun HeroBannerPhone(
    scrollState: androidx.compose.foundation.ScrollState,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(AyzaalSpacing.xxl * 4)
            .padding(AyzaalSpacing.md)
            .verticalAlignment(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AyzaalColors.secondaryBlack)
                .aspectRatio(16 / 9)
        ) {
            Text(
                text = "Featured",
                style = AyzaalTypography.headlineSmall,
                color = AyzaalColors.white,
                modifier = Modifier.fillMaxSize().align(Alignment.Center)
            )
        }
        
        Text(
            text = "Featured content",
            style = AyzaalTypography.bodyMedium,
            color = AyzaalColors.secondaryText,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs)
        )
    }
}

/**
 * TV-featured rail with wider content and larger posters.
 */
@Composable
fun FeaturedRailTv(
    title: String,
    scrollState: androidx.compose.foundation.ScrollState,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(AyzaalSpacing.xs),
        verticalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            style = AyzaalTypography.headlineSmall,
            color = AyzaalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.sm)
        )
        
        HorizontalScroll(
            modifier = Modifier.fillMaxWidth().height(AyzaalSpacing.xxl * 4),
            state = scrollState
        ) {
            // 4 content cards for TV
            Array(4) { index ->
                ContentCardTv(
                    index = index,
                    onClick = { media -> onMediaSelected(media) }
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
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(AyzaalSpacing.xs),
        verticalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            style = AyzaalTypography.headlineSmall,
            color = AyzaalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.xs)
        )
        
        HorizontalScroll(
            modifier = Modifier.fillMaxWidth().height(AyzaalSpacing.xxl * 2),
            state = scrollState
        ) {
            // 3 content cards for phone
            Array(3) { index ->
                ContentCardPhone(
                    index = index,
                    onClick = { media -> onMediaSelected(media) }
                )
            }
        }
    }
}

/**
 * TV content card with larger artwork.
 */
@Composable
fun ContentCardTv(
    index: Int,
    onClick: (UnifiedMedia) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .width(AyzaalSpacing.xxl * 3.5)
            .height(AyzaalSpacing.xxl * 2)
            .background(AyzaalColors.cardBackground)
            .clipRounded(8.dp)
            .onHoverEnter { pressed = true }
            .onHoverExit { pressed = false }
            .onClick = { onClick(UnifiedMedia(
                id = "tv-demo-$index",
                title = "TV Show ${index + 1}",
                poster = null,
                background = AyzaalColors.secondaryBlack,
                description = "Sample TV show description",
                releaseYear = 2024,
                genres = listOf("Drama"),
                rating = 8.0f + index.toFloat(),
                mediaType = UnifiedMedia.MediaType.TV_SHOW,
                providerId = "demo",
                externalIds = UnifiedMedia.ExternalIds()
            )) }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.md),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(height = AyzaalSpacing.xxl * 1.8)
                    .background(if (pressed) AyzaalColors.accentRed else AyzaalColors.black)
                    .clipRounded(4.dp)
            ) {
                Text(
                    text = "S01E${index + 1}",
                    style = AyzaalTypography.labelSmall,
                    color = AyzaalColors.white,
                    modifier = Modifier.fillMaxSize().align(Alignment.Center)
                )
            }
            
            Text(
                text = "Show ${index + 1}",
                style = AyzaalTypography.bodySmall,
                color = AyzaalColors.white,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzaalSpacing.xs)
            )
        }
    }
}

/**
 * Phone content card with smaller artwork.
 */
@Composable
fun ContentCardPhone(
    index: Int,
    onClick: (UnifiedMedia) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .width(AyzaalSpacing.xxl * 2)
            .height(AyzaalSpacing.xxl * 1.2)
            .background(AyzaalColors.cardBackground)
            .clipRounded(4.dp)
            .onHoverEnter { pressed = true }
            .onHoverExit { pressed = false }
            .onClick = { onClick(UnifiedMedia(
                id = "phone-demo-$index",
                title = "Movie ${index + 1}",
                poster = null,
                background = AyzaalColors.secondaryBlack,
                description = "Sample movie description",
                releaseYear = 2024,
                genres = listOf("Action"),
                rating = 7.0f + index.toFloat() / 2,
                mediaType = UnifiedMedia.MediaType.MOVIE,
                providerId = "demo",
                externalIds = UnifiedMedia.ExternalIds()
            )) }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.xs),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(height = AyzaalSpacing.xxl * 0.9)
                    .background(if (pressed) AyzaalColors.accentRed else AyzaalColors.black)
                    .clipRounded(4.dp)
            ) {
                Text(
                    text = "HD",
                    style = AyzaalTypography.labelSmall,
                    color = AyzaalColors.white,
                    modifier = Modifier.fillMaxSize().align(Alignment.Center)
                )
            }
            
            Text(
                text = "Movie ${index + 1}",
                style = AyzaalTypography.caption,
                color = AyzaalColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzaalSpacing.xs)
            )
        }
    }
}