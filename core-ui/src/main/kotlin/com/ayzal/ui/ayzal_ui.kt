package com.ayzal.ui

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui Alignement.*
import androidx.compose.ui.text.style.*
import kotlinx.coroutines.launch
import com.ayzal.core.model.*
import com.ayzal.provider.manager.ProviderManager
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalSpacing
import com.ayzal.ui.theme.NavigationDestination

/**
 * Main activity for the AYZAL application.
 * Sets up the Netflix-style UI composition.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AyzalApplicationTheme {
                // Initialize provider manager
                val providerManager = ProviderManager(context = this)
                providerManager.initProviders()
                
                // Initialize UI state
                val selectedDestination = remember { mutableStateOf(NavigationDestination.HOME) }
                
                // Initialize scroll states for content rails
                val homeScrollState = rememberScrollState()
                
                // Track selected content
                val selectedMedia = remember { mutableStateOf<UnifiedMedia?(null) }()
                
                AyzalScreen(
                    selectedDestination = selectedDestination,
                    homeScrollState = homeScrollState,
                    selectedMedia = selectedMedia,
                    onNavigate = { destination ->
                        selectedDestination.value = destination
                    },
                    onMediaSelected = { media ->
                        selectedMedia.value = media
                    },
                    providerManager = providerManager
                )
            }
        }
    }
}

/**
 * AYZAL application theming using the cinematic color palette.
 */
@Composable
fun AyzalApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colors = MaterialTheme.colors.copy(
            primary = AyzaalColors.black,
            primaryVariant = AyzaalColors.secondaryBlack,
            onPrimary = AyzaalColors.white,
            secondary = AyzaalColors.accentRed,
            onSecondary = AyzaalColors.black,
            surface = AyzaalColors.cardBackground,
            onSurface = AyzaalColors.white,
            error = AyzaalColors.accentRed,
            onError = AyzaalColors.white,
        ),
        typography = AyzaalTypography,
        textStyle = MaterialTheme.textStyle,
        curveEasing = androidx.animation.core.defaultEase,
        contentPadding = AyzaalSpacing.none
    ) {
        content()
    }
}

/**
 * Main screen composition that displays the Netflix-style interface.
 */
@Composable
fun AyzalScreen(
    selectedDestination: MutableState<NavigationDestination>,
    homeScrollState: ScrollState,
    selectedMedia: MutableState<UnifiedMedia?>,
    onNavigate: (NavigationDestination) -> Unit,
    onMediaSelected: (UnifiedMedia) -> Unit,
    providerManager: ProviderManager
) {
    val context = remember { LocalContext }
    
    // Bottom navigation for phone
    val isTablet = resources.configuration.screenSizeClass.isAtLeast(androidx.ui.platform.SizeClass.SizeClass_600dp)
    
    // Use side navigation for TV, bottom for phone
    val navBarItems = if (isTablet) NavigationDestination.TvNavBarItems else NavigationDestination.PhoneNavBarItems
    
    Scaffold(
        scaffoldState = rememberScaffoldState(),
        bottomBar = {
            // Bottom navigation for phone
            BoxWithConstraints(
                // TV gets side navigation, phone gets bottom
                isAtLeast(MinimumWidth.WindowWidth820.dp) {
                    // Side navigation for TV
                    NavigationBar(
                        items = navBarItems.map { item ->
                            NavigationBarItem(
                                selected = selectedDestination.value == item,
                                icon = { Icon(
                                    painter = painterResource(id = when (item) {
                                        NavigationDestination.HOME -> R.drawable.ic_home
                                        NavigationDestination.MOVIES -> R.drawable.ic_movies
                                        NavigationDestination.TV_SHOWS -> R.drawable.ic_tv_shows
                                        NavigationDestination.SEARCH -> R.drawable.ic_search
                                        NavigationDestination.MY_LIST -> R.drawable.ic_my_list
                                        NavigationDestination.CONTINUE_WATCHING -> R.drawable.ic_continue
                                        NavigationDestination.PROFILES -> R.drawable.ic_profile
                                        NavigationDestination.SETTINGS -> R.drawable.ic_settings
                                    }),
                                    contentDescription = null
                                ) },
                                label = { Text(item.label) }
                            )
                        }
                    )
                } + {
                    // Bottom navigation for phone
                    BottomNavigation(
                        selectedItemId = when (selectedDestination.value) {
                            NavigationDestination.HOME -> R.id.nav_home
                            NavigationDestination.MOVIES -> R.id.nav_movies
                            NavigationDestination.TV_SHOWS -> R.id.nav_tv_shows
                            NavigationDestination.SEARCH -> R.id.nav_search
                            NavigationDestination.MY_LIST -> R.id.nav_my_list
                            NavigationDestination.CONTINUE_WATCHING -> R.id.nav_continue_watching
                            NavigationDestination.PROFILES -> R.id.nav_profiles
                            NavigationDestination.SETTINGS -> R.id.nav_settings
                        }
                    ) {
                        navBarItems.forEach { item ->
                            BottomNavigationItem(
                                selected = selectedDestination.value == item,
                                label = { Text(item.label) },
                                onClick = {
                                    selectedDestination.value = item
                                    onNavigate(item)
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        // Main content area
        BoxWithConstraints {
            if (isAtLeast(MinimumWidth.WindowWidth600.dp)) {
                // TV/Tablet layout: side navigation + content
                // TODO: Implement side navigation for TV
                Column(modifier = Modifier.fillMaxSize()) {
                    HeroHeader()
                    ContentRails(
                        scrollState = homeScrollState,
                        selectedMedia = selectedMedia,
                        onMediaSelected = onMediaSelected,
                        providerManager = providerManager
                    )
                }
            } else {
                // Phone layout
                Column(modifier = Modifier.fillMaxSize()) {
                    HeroHeader()
                    ContentRails(
                        scrollState = homeScrollState,
                        selectedMedia = selectedMedia,
                        onMediaSelected = onMediaSelected,
                        providerManager = providerManager
                    )
                }
            }
        } + padding
    }
}

/**
 * Hero banner section with cinematic artwork.
 */
@Composable
fun HeroHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(AyzaalSpacing.xxl * 20)
            .padding(AyzaalSpacing.md),
        verticalAlignment = Alignment.CenterStart
    ) {
        // Hero artwork placeholder
        Box(
            modifier = Modifier
                .fillMaxSize()
                .height(AyzaalSpacing.xxl * 16)
                .background(AyzaalColors.black)
        ) {
            // Placeholder for featured artwork
            Text(
                text = "Featured Content",
                style = AyzaalTypography.headlineMedium,
                color = AyzaalColors.white,
                modifier = Modifier
                    .fillMaxSize()
                    .background(AyzaalColors.secondaryBlack)
                    .padding(AyzaalSpacing.xs)
            )
        }
        
        // Section title
        Text(
            text = "Featured",
            style = AyzaalTypography.headlineMedium,
            color = AyzaalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs)
        )
        
        // Description placeholder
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
 * Content rails horizontal scrolling section.
 * Displays multiple content rails like "Continue Watching", "Trending Now", etc.
 */
@Composable
fun ContentRails(
    scrollState: ScrollState,
    selectedMedia: MutableState<UnifiedMedia?>,
    onMediaSelected: (UnifiedMedia) -> Unit,
    providerManager: ProviderManager
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzaalSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
    ) {
        // Featured rail
        FeaturedRail(
            title = "Featured",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // Trending rail
        FeaturedRail(
            title = "Trending Now",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // Popular movies rail
        FeaturedRail(
            title = "Popular Movies",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // Latest movies rail
        FeaturedRail(
            title = "New Releases",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // Popular TV shows rail
        FeaturedRail(
            title = "Popular Series",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // New episodes rail
        FeaturedRail(
            title = "New Episodes",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // Top rated rail
        FeaturedRail(
            title = "Top Rated",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
        
        // My Watchlist rail
        FeaturedRail(
            title = "My Watchlist",
            scrollState = scrollState,
            selectedMedia = selectedMedia,
            onMediaSelected = onMediaSelected,
            providerManager = providerManager
        )
    }
}

/**
 * Individual featured rail with horizontal content scrolling.
 */
@Composable
fun FeaturedRail(
    title: String,
    scrollState: ScrollState,
    selectedMedia: MutableState<UnifiedMedia?>,
    onMediaSelected: (UnifiedMedia) -> Unit,
    providerManager: ProviderManager
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(AyzaalSpacing.xs),
        verticalAlignment = Alignment.Start
    ) {
        // Rail title
        Text(
            text = title,
            style = AyzaalTypography.headlineSmall,
            color = AyzaalColors.white,
            modifier = Modifier
                .wrapContentWidth()
                .padding(AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.sm)
        )
        
        // Horizontal scrollable content grid
        HorizontalScroll(
            modifier = Modifier
                .fillMaxWidth()
                .height(AyzaalSpacing.xxl * 3)
                .padding(AyzaalSpacing.xs),
            state = scrollState
        ) {
            // Content cards - placeholder for now
            // In a full implementation, these would fetch from providers
            Array(6) { index ->
                ContentCard(
                    title = "Movie $index",
                    posterPlaceholder = AyzaalColors.secondaryBlack,
                    onClick = {
                        // Select random media for demo
                        onMediaSelected(UnifiedMedia(
                            id = "demo-$index",
                            title = "Sample Movie $index",
                            poster = null,
                            background = AyzaalColors.secondaryBlack,
                            description = "Sample description for movie $index",
                            releaseYear = 2024,
                            genres = listOf("Drama"),
                            rating = 7.5f,
                            mediaType = UnifiedMedia.MediaType.MOVIE,
                            providerId = "demo",
                            externalIds = UnifiedMedia.ExternalIds()
                        ))
                    }
                )
            }
        }
    }
}

/**
 * Content card with poster artwork and title.
 * On focus/hover, cards expand or emphasize subtly.
 */
@Composable
fun ContentCard(
    title: String,
    posterPlaceholder: Color,
    onClick: () -> Unit
) {
    var hovered by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .width(AyzaalSpacing.xxl * 2.5)
            .height(AyzaalSpacing.xxl * 1.5)
            .background(AyzaalColors.cardBackground)
            .clipRounded(8.dp)
            .onHoverEnter {
                hovered = true
            }
            .onHoverExit {
                hovered = false
            }
            .onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.sm),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            // Poster artwork placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth(height = AyzaalSpacing.xxl * 1.2)
                    .background(if (hovered) AyzaalColors.accentRed else AyzaalColors.secondaryBlack)
                    .clipRounded(4.dp)
            ) {
                Text(
                    text = title.firstCharacter().uppercase(),
                    style = AyzaalTypography.labelSmall,
                    color = AyzaalColors.white,
                    modifier = Modifier.fillMaxSize().align(Alignment.Center)
                )
            }
            
            // Title text
            Text(
                text = title,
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