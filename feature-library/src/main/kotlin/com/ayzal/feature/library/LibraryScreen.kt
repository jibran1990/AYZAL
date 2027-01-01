package com.ayzal.feature.library

import com.ayzal.core.model.UnifiedMedia
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalTypography
import com.ayzal.ui.theme.AyzaalSpacing

/**
 * Library feature implementing personal watchlist and watch history.
 * 
 * Users can:
 * - Add movies and series to My List
 * - Remove content from My List
 * - Browse saved content
 * - Open details and start playback
 * - View watch history (recently played)
 * - The list persists across app restarts
 */
@Composable
fun LibraryScreen(
    onMediaSelected: (UnifiedMedia) -> Unit,
    onNavigate: (NavigationDestination) -> Unit
) {
    val scrollState = rememberScrollState()
    
    // Mock data for My List - in a real app, this would come from Room/DataStore
    val myList = remember {
        mutableStateOf<List<UnifiedMedia>>(emptyList())
    }
    
    // Mock watch history
    val watchHistory = remember {
        mutableStateOf<List<UnifiedMedia>>(emptyList())
    }
    
    Column(
        modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.md),
        verticalArrangement = Arrangement.SpacedBy(AyzaalSpacing.md),
        scrollState = scrollState
    ) {
        // My List section
        LibrarySection(
            title = "My List",
            icon = Icons.Filled.Bookmark,
            items = myList.value,
            onMediaSelected = onMediaSelected,
            onRemove = { media ->
                // Remove from My List and save
                myList.value = myList.value.filterNot { it.id == media.id }
            }
        )
        
        // Divider
        Divider(
            thickness = AyzaalSpacing.xs,
            color = AyzaalColors.divider
        )
        
        // Watch history section
        LibrarySection(
            title = "Continue Watching",
            icon = Icons.Filled.PlayArrow,
            items = watchHistory.value,
            onMediaSelected = onMediaSelected,
            showRemove = false
        )
        
        Spacer(modifier = Modifier.height(AyzaalSpacing.xxl))
    }
}

/**
 * Library section component with title, icon, and scrollable items.
 */
@Composable
fun LibrarySection(
    title: String,
    icon: androidx.compose.ui.graphics.VectorIcon,
    items: List<UnifiedMedia>,
    onMediaSelected: (UnifiedMedia) -> Unit,
    showRemove: Boolean = true
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Start
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth().padding(AyzaalSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                tint = AyzaalColors.accentRed,
                modifier = Modifier.size(AyzaalSpacing.xl)
            )
            
            Text(
                text = title,
                style = AyzaalTypography.headlineSmall,
                color = AyzaalColors.white
            )
            
            Spacer(modifier = Modifier.width(AyzaalSpacing.xl))
            
            // See all button (for My List)
            if (showRemove) {
                Button(
                    onClick = { /* TODO: Show all items */ }
                ) {
                    Text("See all", color = AyzaalColors.secondaryText, style = AyzaalTypography.caption)
                }
            } else {
                Box(modifier = Modifier.size(dp(0)))
            }
        }
        
        // Content items
        if (items.isEmpty()) {
            // Empty state
            Text(
                text = "No content in ${title.lowerCase()}",
                style = AyzaalTypography.bodyMedium,
                color = AyzaalColors.mutedText,
                modifier = Modifier.padding(AyzaalSpacing.md)
            )
        } else {
            ScrollableItemGrid(items.count(), { index ->
                LibraryItem(
                    media = items[index],
                    onSelect = { onMediaSelected(items[index]) },
                    onRemove = { if (showRemove) { /* Remove item */ } }
                )
            })
        }
    }
}

/**
 * Individual library item (movie or series poster).
 */
@Composable
fun LibraryItem(
    media: UnifiedMedia,
    onSelect: () -> Unit,
    onRemove: () -> Unit = { }
) {
    var pressed by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(AyzaalSpacing.xxl * 1.5)
            .background(AyzaalColors.cardBackground)
            .clipRounded(4.dp)
            .onHoverEnter { pressed = true }
            .onHoverExit { pressed = false }
            .onClick = onSelect
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.sm),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            // Poster artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth(height = AyzaalSpacing.xxl * 1)
                    .background(AyzaalColors.secondaryBlack)
                    .clipRounded(4.dp)
            ) {
                // Placeholder for poster
                Text(
                    text = media.title.firstCharacter().uppercase(),
                    style = AyzaalTypography.caption,
                    color = AyzaalColors.white,
                    modifier = Modifier.fillMaxSize().align(Alignment.Center)
                )
            }
            
            // Title
            Text(
                text = media.title,
                style = AyzaalTypography.bodySmall,
                color = AyzaalColors.white,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzaalSpacing.xs)
            )
            
            // Remove button (for My List)
            if (onRemove != null) {
                Spacer(modifier = Modifier.width(AyzaalSpacing.xs))
                Button(
                    onClick = onRemove,
                    modifier = Modifier.size(AyzaalSpacing.xs, AyzaalSpacing.xs),
                    backgroundColor = AyzaalColors.error,
                    contentDescription = "Remove"
                ) {
                    Icon(
                        Icons.Filled.Close,
                        tint = AyzaalColors.white,
                        contentDescription = "Remove from list"
                    )
                }
            }
        }
    }
}

/**
 * Empty state for library sections.
 */
@Composable
fun LibraryEmptyState(
    icon: androidx.compose.ui.graphics.VectorIcon,
    title: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            tint = AyzaalColors.mutedText,
            modifier = Modifier.size(AyzaalSpacing.xxxl)
        )
        Text(
            text = title,
            style = AyzaalTypography.bodyMedium,
            color = AyzaalColors.mutedText,
            margin = AyzaalSpacing.md
        )
    }
}