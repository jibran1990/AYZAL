package com.ayzal.ui.netflix.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Netflix-Style Home Screen (Phone & TV)
 * Complete home screen with hero banner, content rails,
 * and Netflix-style navigation
 */
@Composable
fun NetflixHomeScreen(
    isTablet: Boolean = false,
    featuredMedia: UnifiedMedia?,
    catalogues: Map<String, List<UnifiedMedia>>,
    onMediaClick: (UnifiedMedia) -> Unit,
    onPlay: () -> Unit,
    onMyList: (UnifiedMedia) -> Unit,
    onNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Black)
            .verticalScroll(scrollState)
    ) {
        // Hero Banner (featured content)
        if (featuredMedia != null) {
            NetflixHeroBanner(
                media = featuredMedia,
                onPlay = onPlay,
                onMyList = { onMyList(featuredMedia) },
                onInfo = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTablet) 500.dp else 400.dp)
            )
        }
        
        // Content Rails
        catalogues.forEach { (title, items) ->
            if (items.isNotEmpty()) {
                NetflixContentRail(
                    title = title,
                    items = items.take(8),
                    onItemClick = onMediaClick,
                    showSeeAll = true,
                    onSeeAll = { },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(SpacingXL))
            }
        }
        
        // Bottom padding for navigation
        Spacer(modifier = Modifier.height(80.dp))
    }
}

/**
 * Netflix-Style Home Screen with Bottom Navigation (Phone)
 */
@Composable
fun NetflixPhoneHome(
    selectedTab: Int,
    onTabClick: (Int) -> Unit,
    featuredMedia: UnifiedMedia?,
    catalogues: Map<String, List<UnifiedMedia>>,
    onMediaClick: (UnifiedMedia) -> Unit,
    onPlay: () -> Unit,
    onMyList: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().background(Black)
    ) {
        NetflixHomeScreen(
            isTablet = false,
            featuredMedia = featuredMedia,
            catalogues = catalogues,
            onMediaClick = onMediaClick,
            onPlay = onPlay,
            onMyList = onMyList,
            onNavigate = onTabClick,
            modifier = Modifier.weight(1f)
        )
        
        // Bottom Navigation
        NetflixBottomNavigation(
            selectedIndex = selectedTab,
            onTabClick = onTabClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        )
    }
}

/**
 * Netflix-Style Home Screen with Side Navigation (TV)
 */
@Composable
fun NetflixTvHome(
    selectedItem: String,
    onItemClick: (String) -> Unit,
    featuredMedia: UnifiedMedia?,
    catalogues: Map<String, List<UnifiedMedia>>,
    onMediaClick: (UnifiedMedia) -> Unit,
    onPlay: () -> Unit,
    onMyList: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxSize().background(Black)
    ) {
        // Side Navigation
        NetflixTvNavigation(
            selectedItem = selectedItem,
            onItemClick = onItemClick,
            modifier = Modifier.fillMaxHeight()
        )
        
        // Main Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Top Bar
            NetflixTvTopBar(
                title = selectedItem,
                onSearchClick = { },
                modifier = Modifier.fillMaxWidth()
            )
            
            // Content
            NetflixHomeScreen(
                isTablet = true,
                featuredMedia = featuredMedia,
                catalogues = catalogues,
                onMediaClick = onMediaClick,
                onPlay = onPlay,
                onMyList = onMyList,
                onNavigate = { },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Netflix-Style Profile Selection Screen
 */
@Composable
fun NetflixProfileSelection(
    profiles: List<String>,
    onProfileClick: (String) -> Unit,
    onAddProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Black)
            .padding(SpacingXL)
    ) {
        // Header
        Text(
            text = "Who's watching?",
            style = MaterialTheme.typography.h1,
            color = TextWhite,
            modifier = Modifier.padding(bottom = SpacingXL)
        )
        
        // Profiles Grid
        androidx.compose.foundation.lazy.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpacingS),
            verticalArrangement = Arrangement.spacedBy(SpacingXL),
            horizontalArrangement = Arrangement.spacedBy(SpacingL)
        ) {
            // Existing profiles
            items(profiles) { profile ->
                NetflixProfileCard(
                    profileName = profile,
                    isSelected = false,
                    onClick = { onProfileClick(profile) }
                )
            }
            
            // Add profile
            NetflixProfileCard(
                profileName = "+",
                isSelected = false,
                onClick = onAddProfile,
                modifier = Modifier
                    .width(180.dp)
                    .height(220.dp)
                    .background(CardDark)
                    .clipShape(ShapeLarge)
            )
        }
    }
}

/**
 * Netflix-Style Search Screen
 */
@Composable
fun NetflixSearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<UnifiedMedia>,
    onMediaClick: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Black)
    ) {
        // Search Bar
        NetflixSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            onSearchClick = { },
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpacingM)
        )
        
        // Results
        if (results.isNotEmpty()) {
            Text(
                text = "Results for '$query'",
                style = MaterialTheme.typography.h2,
                color = TextWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingM, vertical = SpacingM)
            )
            
            NetflixContentGrid(
                items = results,
                onItemClick = onMediaClick,
                columns = if (query.isNotEmpty()) 3 else 5,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (query.isNotEmpty()) {
            NetflixEmptyState(
                title = "No results found",
                subtitle = "Try searching for something else"
            )
        }
    }
}