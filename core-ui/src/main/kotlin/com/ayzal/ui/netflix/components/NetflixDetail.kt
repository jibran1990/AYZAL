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
 * Netflix-Style Content Detail Screen
 * Cinematic detail page with hero backdrop, poster, metadata,
 * cast, seasons, episodes, similar content, and actions
 */
@Composable
fun NetflixDetailScreen(
    media: UnifiedMedia?,
    onPlay: () -> Unit,
    onMyList: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMyList by remember { mutableStateOf(false) }
    
    Column(
        modifier = modifier.fillMaxSize().background(Black)
    ) {
        // Top navigation bar
        TopAppBar(
            title = {
                Text(
                    text = media?.title ?: "Details",
                    style = MaterialTheme.typography.body2,
                    color = TextWhite
                )
            },
            actions = {
                IconButton(
                    onClick = { onMyList(!isMyList) },
                    colors = ButtonDefaults.iconButtonColors(
                        containerColor = CardDark,
                        contentColor = TextWhite
                    )
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = null,
                        tint = TextWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(
                    onClick = { },
                    colors = ButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = TextWhite
                    )
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = null,
                        tint = TextWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            ),
            elevation = 0.dp
        )
        
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero section with backdrop and poster
            item {
                NetflixDetailHero(
                    media = media,
                    onPlay = onPlay,
                    onMyList = { onMyList(!isMyList) },
                    isMyList = isMyList
                )
            }
            
            // Divider
            item {
                Divider(color = Divider, thickness = 1.dp)
                    .padding(horizontal = SpacingM)
            }
            
            // Description section
            item {
                NetflixDetailDescription(
                    description = media?.description ?: "No description available",
                    modifier = Modifier.padding(horizontal = SpacingM)
                )
            }
            
            // Divider
            item {
                Divider(color = Divider, thickness = 1.dp)
                    .padding(horizontal = SpacingM)
            }
            
            // Cast & Crew section
            item {
                SectionHeader(
                    title = "Cast",
                    modifier = Modifier.padding(horizontal = SpacingM)
                )
                NetflixCastRow(
                    modifier = Modifier.padding(horizontal = SpacingS)
                )
            }
            
            // Seasons section (for TV shows)
            item {
                SectionHeader(
                    title = "Seasons",
                    modifier = Modifier.padding(horizontal = SpacingM)
                )
                NetflixSeasonsRow(
                    modifier = Modifier.padding(horizontal = SpacingS)
                )
            }
            
            // Similar content
            item {
                SectionHeader(
                    title = "More Like This",
                    modifier = Modifier.padding(horizontal = SpacingM)
                )
                NetflixContentRail(
                    title = "",
                    items = emptyList(),
                    onItemClick = { },
                    showSeeAll = false
                )
            }
        }
    }
}

/**
 * Netflix-Style Detail Hero
 * Large backdrop with poster, metadata, and action buttons
 */
@Composable
fun NetflixDetailHero(
    media: UnifiedMedia?,
    onPlay: () -> Unit,
    onMyList: () -> Unit,
    isMyList: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(500.dp)
            .background(Color.Black)
    ) {
        // Backdrop artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CardDark)
        ) {
            // Backdrop image placeholder
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardLighter)
            ) {
                Text(
                    text = media?.title?.first()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.h1,
                    color = TextGray,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            
            // Dark gradient overlay at bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        androidx.compose.ui.graphics.LinearGradient(
                            colors = listOf(
                                Color(0x00000000),
                                Color(0xFF000000)
                            ),
                            start = Alignment.TopCenter,
                            end = Alignment.BottomCenter
                        )
                    )
                    .height(200.dp)
            )
        }
        
        // Content overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(SpacingL)
                .verticalArrangement(Arrangement.spacedBy(SpacingM)),
            horizontalAlignment = Alignment.Start
        ) {
            // Title and metadata
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = SpacingXL)
            ) {
                Text(
                    text = media?.title ?: "Untitled",
                    style = MaterialTheme.typography.h1,
                    color = TextWhite,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                )
                
                Row(
                    modifier = Modifier
                        .padding(vertical = SpacingS),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${media?.releaseYear?.toString() ?: "2024"}  •  ${media?.genres?.joinToString("  •  ") ?: "Drama"}  •  ${media?.rating?.toString() ?: "7.5"}",
                        style = MaterialTheme.typography.body2,
                        color = TextGray
                    )
                }
            }
            
            // Action buttons (overlay on bottom right)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = SpacingXL, end = SpacingM)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SpacingM)
                ) {
                    // Play button
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = ShapePill,
                        modifier = Modifier
                            .width(140.dp)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Play",
                            style = MaterialTheme.typography.button,
                            color = Color.Black
                        )
                    }
                    
                    // My List button
                    Button(
                        onClick = onMyList,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMyList) Red else CardDark,
                            contentColor = if (isMyList) TextWhite else TextWhite
                        ),
                        shape = ShapePill,
                        modifier = Modifier
                            .width(140.dp)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                            contentDescription = null,
                            tint = TextWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMyList) "My List" else "My List",
                            style = MaterialTheme.typography.button,
                            color = TextWhite
                        )
                    }
                }
            }
        }
    }
}

/**
 * Netflix-Style Description Section
 */
@Composable
fun NetflixDetailDescription(
    description: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = SpacingM)
    ) {
        Text(
            text = "Details",
            style = MaterialTheme.typography.h2,
            color = TextWhite
        )
        
        Spacer(modifier = Modifier.height(SpacingS))
        
        Text(
            text = description ?: "No description available",
            style = MaterialTheme.typography.body1,
            color = TextWhite,
            lineHeight = 24.sp
        )
        
        Spacer(modifier = Modifier.height(SpacingM))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SpacingL)
        ) {
            DetailStat(
                label = "Seasons",
                value = "1"
            )
            DetailStat(
                label = "Episodes",
                value = "8"
            )
            DetailStat(
                label = "Maturity",
                value = "16+"
            )
        }
    }
}

/**
 * Detail Stat Item
 */
@Composable
private fun DetailStat(
    label: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.body1,
            color = TextWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = TextGray
        )
    }
}

/**
 * Netflix-Style Section Header
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = SpacingM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.h2,
            color = TextWhite
        )
    }
}

/**
 * Netflix-Style Cast Row
 * Horizontal scroll of cast members
 */
@Composable
fun NetflixCastRow(
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SpacingS),
        horizontalArrangement = Arrangement.spacedBy(SpacingM)
    ) {
        items(5) { index ->
            CastMemberCard(
                name = "Actor ${index + 1}",
                role = "Character Name"
            )
        }
    }
}

/**
 * Cast Member Card
 */
@Composable
private fun CastMemberCard(
    name: String,
    role: String
) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(CardLighter)
                .clipShape(ShapeCircle)
        ) {
            Text(
                text = name.first().uppercase(),
                style = MaterialTheme.typography.body1,
                color = TextWhite,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        
        Spacer(modifier = Modifier.height(SpacingXS))
        
        Text(
            text = name,
            style = MaterialTheme.typography.caption,
            color = TextWhite,
            maxLines = 1,
            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
        
        Text(
            text = role,
            style = MaterialTheme.typography.caption,
            color = TextDarkGray,
            maxLines = 1,
            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
    }
}

/**
 * Netflix-Style Seasons Row
 * Horizontal scroll of season thumbnails
 */
@Composable
fun NetflixSeasonsRow(
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SpacingS),
        horizontalArrangement = Arrangement.spacedBy(SpacingM)
    ) {
        items(4) { index ->
            SeasonCard(
                season = "Season ${index + 1}",
                episodes = "10 Episodes"
            )
        }
    }
}

/**
 * Season Card
 */
@Composable
private fun SeasonCard(
    season: String,
    episodes: String
) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(180.dp)
                .background(CardLighter)
                .clipShape(ShapeMedium)
        ) {
            Text(
                text = season,
                style = MaterialTheme.typography.body1,
                color = TextWhite,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(SpacingS)
            )
        }
        
        Spacer(modifier = Modifier.height(SpacingXS))
        
        Text(
            text = episodes,
            style = MaterialTheme.typography.caption,
            color = TextGray,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
    }
}