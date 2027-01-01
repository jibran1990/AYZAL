package com.ayzal.feature.details

import com.ayzal.core.model.*
import com.ayzal.provider.manager.ProviderManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentPlacement
import androidx.compose.ui.layout.layout
import androidx.compose.ui.paint.paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.*
import kotlinx.coroutines.*
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalTypography
import com.ayzal.ui.theme.AyzaalSpacing

/**
 * Content detail screen implementing cinematic detail pages.
 * 
 * Displays when a user selects a movie or series:
 * - Hero artwork (backdrop)
 * - Poster, title, release year, rating
 * - Genre, runtime, description
 * - Cast and crew where available
 * - Seasons and episodes for TV shows
 * - Available providers and streaming sources
 * - Actions: Play, Resume, Add to My List, Choose Source
 */
@Composable
fun DetailScreen(
    media: UnifiedMedia,
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit,
    onNavigate: (NavigationDestination) -> Unit
) {
    val scrollState = rememberScrollState()
    val isTablet = LocalContext.current.resources.configuration.screenSizeClass.isAtLeast(
        androidx.ui.platform.SizeClass.SizeClass_600dp
    )
    
    // Toolbar/app bar
    TopAppBar(
        title = {
            Text(
                text = media.title,
                style = AyzaalTypography.headlineSmall,
                color = AyzaalColors.white
            )
        },
        actions = {
            // Add to My List button
            Button(
                onClick = { /* TODO: Add to My List */ }
            ) {
                Text("List", color = AyzaalColors.accentRed)
            }
        }
    )
    
    // Main content layout
    BoxWithConstraints {
        if (isTablet) {
            // TV/Tablet: two-column layout with hero on left, details on right
            TvDetailContent(
                media = media,
                providerManager = providerManager,
                onMediaSelected = onMediaSelected
            )
        } else {
            // Phone: single-column scrollable layout
            PhoneDetailContent(
                media = media,
                providerManager = providerManager,
                onMediaSelected = onMediaSelected
            )
        }
    }
}

/**
 * TV-optimized detail layout with side hero artwork and details panel.
 */
@Composable
fun TvDetailContent(
    media: UnifiedMedia,
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzaalSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md),
        scrollState = scrollState
    ) {
        // Hero backdrop - full width on TV
        HeroBackdrop(
            media = media,
            width = AyzaalSpacing.xxl * 6,  // Wide for TV
            height = AyzaalSpacing.xxl * 3
        )
        
        // Details panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AyzaalSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
        ) {
            // Metadata line
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Release year and rating
                DetailsMetadata(
                    year = media.releaseYear,
                    rating = media.rating,
                    genres = media.genres
                )
                
                Spacer(modifier = Modifier.width(AyzaalSpacing.xxl))
                
                // Content type indicator
                Text(
                    text = when (media.mediaType) {
                        UnifiedMedia.MediaType.MOVIE -> "Movie"
                        UnifiedMedia.MediaType.TV_SHOW -> "TV Show"
                        else -> "Content"
                    },
                    style = AyzaalTypography.labelSmall,
                    color = AyzaalColors.secondaryText
                )
            }
            
            // Description
            DetailsDescription(description = media.description)
            
            // Available actions
            ActionRow(
                onPlay = { /* TODO: Play selected media */ },
                onResume = { /* TODO: Resume playback */ },
                onAddToList = { /* TODO: Add to My List */ },
                onSelectSource = { /* TODO: Select source */ }
            )
        }
    }
}

/**
 * Phone-optimized detail layout with scrolling hero and compact details.
 */
@Composable
fun PhoneDetailContent(
    media: UnifiedMedia,
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    val scrollState = rememberScrollState()
    
    // Hero section with compact artwork
    HeroSectionPhone(
        media = media,
        height = AyzaalSpacing.xxl * 4,
        onMediaSelected = onMediaSelected
    )
    
    // Details content below hero
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(AyzaalSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
    ) {
        MetadataRow(
            year = media.releaseYear,
            rating = media.rating,
            genres = media.genres
        )
        
        Divider(
            thickness = AyzaalSpacing.xs,
            color = AyzaalColors.divider
        )
        
        DescriptionSection(
            description = media.description
        )
        
        ActionButtonsSection(
            onPlay = { /* TODO: Play selected media */ },
            onResume = { /* TODO: Resume playback */ },
            onAddToList = { /* TODO: Add to My List */ }
        )
    }
}

/**
 * TV hero backdrop with large cinematic artwork.
 */
@Composable
fun HeroBackdrop(
    media: UnifiedMedia,
    width: dp,
    height: dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(if (media.background != null) {
                // In a real implementation, load the background image
                AyzaalColors.secondaryBlack
            } else {
                AyzaalColors.black
            })
            .aspectRatio(16 / 9)
            .clipRounded(4.dp)
    ) {
        // Placeholder text if no artwork
        if (media.background == null) {
            Text(
                text = "Artwork unavailable",
                style = AyzaalTypography.bodyMedium,
                color = AyzaalColors.mutedText,
                modifier = Modifier.fillMaxSize().align(Alignment.Center)
            )
        }
    }
}

/**
 * Phone hero section with compact artwork and key info.
 */
@Composable
fun HeroSectionPhone(
    media: UnifiedMedia,
    height: dp,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(AyzaalSpacing.md)
            .verticalAlignment(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterStart
    ) {
        // Artwork placeholder
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AyzaalColors.secondaryBlack)
                .aspectRatio(16 / 9)
                .clipRounded(4.dp)
        ) {
            // No text placeholder - just artwork
        }
        
        // Title and metadata
        Text(
            text = media.title,
            style = AyzaalTypography.displayLarge,
            color = AyzaalColors.white,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2
        )
        
        // Year and rating
        Row(
            modifier = Modifier.fillMaxWidth().padding(AyzaalSpacing.xs),
            verticalAlignment = Alignment.Center
        ) {
            Text(
                text = media.releaseYear?.toString() ?: "Unknown",
                style = AyzaalTypography.bodySmall,
                color = AyzaalColors.secondaryText
            )
            
            Spacer(modifier = Modifier.width(AyzaalSpacing.xxl))
            
            // Rating stars placeholder
            RatingStars(rating = media.rating ?: 0.0)
        }
    }
}

/**
 * Metadata display showing year, rating, and genres.
 */
@Composable
fun DetailsMetadata(
    year: Int?,
    rating: Float?,
    genres: List<String>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Year
        Text(
            text = year?.toString() ?: "Unknown",
            style = AyzaalTypography.bodySmall,
            color = AyzaalColors.secondaryText
        )
        
        Spacer(modifier = Modifier.width(AyzaalSpacing.xxl))
        
        // Rating
        if (rating != null) {
            RatingStars(rating = rating)
        }
        
        Spacer(modifier = Modifier.width(AyzaalSpacing.xs))
        
        // Genres pill
        Chip(
            label = {
                Text(
                    text = genres.joinToString("/", separator = "/") {
                        it.firstCharacter().uppercase() + it.substring(1)
                    },
                    style = AyzaalTypography.caption
                )
            },
            backgroundColor = AyzaalColors.cardBackground,
            border = ChipBorder.copy(
                color = AyzaalColors.divider
            )
        )
    }
}

/**
 * Rating stars display.
 */
@Composable
fun RatingStars(rating: Float) {
    val filledStars = (rating / 2).coerceIn(0, 5)  // Convert 0-10 scale to 0-5 stars
    val emptyStars = 5 - filledStars
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = Arrangement.Center
    ) {
        Array(5) { index ->
            Icon(
                imageVector = if (index < filledStars) {
                    Icons.Filled.Star
                } else {
                    Icons.Outlined.Star
                },
                contentDescription = null,
                tint = if (index < filledStars) {
                    AyzaalColors.accentRed
                } else {
                    AyzaalColors.mutedText
                },
                modifier = Modifier.size(AyzaalSpacing.xs)
            }
        }
    }
}

/**
 * Description section displaying content synopsis.
 */
@Composable
fun DetailsDescription(description: String?) {
    Text(
        text = description ?: "No description available",
        style = AyzaalTypography.bodyMedium,
        color = AyzaalColors.white,
        maxLines = 4,
        overflow = TextOverflow.Elipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(AyzaalSpacing.xs)
    )
}

/**
 * Action buttons row with Play, Resume, Add to List options.
 */
@Composable
fun ActionRow(
    onPlay: () -> Unit,
    onResume: () -> Unit,
    onAddToList: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Play button
        Expanded(
            modifier = Modifier.fillMaxWidth(0.5f)
        ) {
            Button(
                onClick = onPlay,
                backgroundColor = AyzaalColors.accentRed
            ) {
                Text("Play", color = AyzaalColors.black)
            }
        }
        
        // Resume button
        Expanded(
            modifier = Modifier.fillMaxWidth(0.5f)
        ) {
            Button(
                onClick = onResume,
                backgroundColor = AyzaalColors.secondaryBlack
            ) {
                Text("Resume", color = AyzaalColors.white)
            }
        }
    }
}

/**
 * Action buttons section for phone layout.
 */
@Composable
fun ActionButtonsSection(
    onPlay: () -> Unit,
    onResume: () -> Unit,
    onAddToList: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
    ) {
        // Play/Resume button
        Button(
            onClick = { /* TODO: toggle play/resume */ },
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = AyzaalColors.accentRed
        ) {
            Text(
                if (/* isPlaying */) "Resume" else "Play",
                color = AyzaalColors.black,
                textAlign = TextAlign.Center
            )
        }
        
        // Add to My List button
        Button(
            onClick = onAddToList,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = AyzaalColors.cardBackground
        ) {
            Text(
                "My List",
                color = AyzaalColors.white,
                textAlign = TextAlign.Center
            )
        }
        
        // Source selector
        Text(
            "Select Source",
            style = AyzaalTypography.bodySmall,
            color = AyzaalColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}