package com.ayzal.ui.netflix.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.drawscope.drawArc
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import androidx.compose.ui.unit.dp
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Netflix-Style Hero Banner
 * Full-width cinematic hero with large backdrop artwork, dark gradient overlay,
 * prominent title treatment, play button, My List button
 */
@Composable
fun NetflixHeroBanner(
    media: UnifiedMedia?,
    onPlay: () -> Unit,
    onMyList: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradient by remember {
        LinearGradient(
            colors = listOf(
                Color(0x00000000),
                Color(0x44000000),
                Color(0x88000000),
                Color(0xFF000000)
            ),
            start = Alignment.TopCenter,
            end = Alignment.BottomCenter
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(400.dp)
            .background(Color.Black)
    ) {
        // Background artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(media?.background?.let { 
                    androidx.compose.ui.graphics.painterPainter(
                        painter = androidx.compose.ui.res.painterResource(id = 0) // Placeholder
                    )
                } ?: Color.DarkGray)
        ) {
            // Dark gradient overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Shader(gradient))
            )
        }

        // Content overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(SpacingXL)
                .verticalArrangement(Arrangement.spacedBy(SpacingL)),
            verticalAlignment = Alignment.BottomCenter,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Title
            Text(
                text = media?.title ?: "Featured Content",
                style = MaterialTheme.typography.h1,
                color = TextWhite,
                textAlign = androidx.compose.ui.text.TextAlign.Center,
                maxLines = 2,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
            )

            // Metadata row
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(vertical = SpacingS),
                horizontalArrangement = Arrangement.spacedBy(SpacingM),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${media?.releaseYear?.toString() ?: "2024"}  •  ${media?.genres?.joinToString(",") ?: "Drama"}  •  ${media?.rating?.toString() ?: "7.5"}",
                    style = MaterialTheme.typography.body2,
                    color = TextGray
                )
            }

            // Action buttons
            Row(
                modifier = Modifier.wrapContentWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingM),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play button (like Netflix)
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = ShapePill,
                    modifier = Modifier
                        .width(120.dp)
                        .height(40.dp)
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

                // My List button (like Netflix)
                Button(
                    onClick = onMyList,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardDark,
                        contentColor = TextWhite
                    ),
                    shape = ShapePill,
                    modifier = Modifier
                        .width(120.dp)
                        .height(40.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = null,
                        tint = TextWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "My List",
                        style = MaterialTheme.typography.button,
                        color = TextWhite
                    )
                }

                // Info button
                Button(
                    onClick = onInfo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardDark,
                        contentColor = TextWhite
                    ),
                    shape = ShapeCircle,
                    modifier = Modifier
                        .size(40.dp)
                ) {
                    Text(
                        text = "i",
                        style = MaterialTheme.typography.body1,
                        color = TextWhite,
                        textAlign = androidx.compose.ui.text.TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Netflix-Style Section Header
 * Section title with "See All" link on the right
 */
@Composable
fun NetflixSectionHeader(
    title: String,
    onSeeAll: () -> Unit = { },
    showSeeAll: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SpacingM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.h2,
            color = TextWhite
        )

        Spacer(modifier = Modifier.weight(1f))

        if (showSeeAll) {
            TextButton(
                onClick = onSeeAll,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Red
                )
            ) {
                Text(
                    text = "See All",
                    style = MaterialTheme.typography.button,
                    color = Red
                )
            }
        }
    }
}

/**
 * Netflix-Style Content Rail
 * Horizontal scrolling row of content cards
 */
@Composable
fun NetflixContentRail(
    title: String,
    items: List<UnifiedMedia>,
    onItemClick: (UnifiedMedia) -> Unit,
    showSeeAll: Boolean = true,
    onSeeAll: () -> Unit = { },
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        NetflixSectionHeader(
            title = title,
            onSeeAll = onSeeAll,
            showSeeAll = showSeeAll
        )

        Spacer(modifier = Modifier.height(SpacingS))

        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpacingS),
            horizontalArrangement = Arrangement.spacedBy(SpacingS)
        ) {
            items(items) { media ->
                NetflixContentCard(
                    media = media,
                    onClick = { onItemClick(media) }
                )
            }
        }
    }
}

/**
 * Netflix-Style Content Card
 * Poster artwork with title overlay and focus/hover animation
 */
@Composable
fun NetflixContentCard(
    media: UnifiedMedia?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false
) {
    var isPressed by remember { mutableStateOf(false) }
    val width = if (isLarge) 200.dp else 120.dp
    val height = if (isLarge) 300.dp else 180.dp

    Column(
        modifier = modifier
            .width(width)
            .clickable { onClick() }
            .combinedClickable(
                onClick = onClick,
                onLongClick = null
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { isPressed = true },
                    onRelease = { isPressed = false }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Poster artwork
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .clipShape(ShapeMedium)
                .background(if (isPressed) RedDark else CardDark)
        ) {
            // Poster image placeholder
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardLighter)
            ) {
                Text(
                    text = media?.title?.first()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.body1,
                    color = TextWhite,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Quality badge (HD, 4K, etc.)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(SpacingXS)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clipShape(ShapeSmall)
            ) {
                Text(
                    text = "HD",
                    style = MaterialTheme.typography.caption,
                    color = TextWhite,
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        // Title
        Spacer(modifier = Modifier.height(SpacingXS))
        Text(
            text = media?.title ?: "Untitled",
            style = MaterialTheme.typography.body2,
            color = TextWhite,
            textAlign = androidx.compose.ui.text.TextAlign.Center,
            maxLines = 2,
            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
            modifier = Modifier.width(width)
        )

        // Rating
        if (media?.rating != null) {
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(vertical = SpacingXXS),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    contentDescription = null,
                    tint = Red,
                    modifier = Modifier.size(8.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${media.rating?.toString() ?: "7.5"}",
                    style = MaterialTheme.typography.caption,
                    color = TextWhite
                )
            }
        }
    }
}

/**
 * Netflix-Style Skeleton Loader
 * Shimmer effect for loading states
 */
@Composable
fun NetflixSkeletonCard(
    modifier: Modifier = Modifier,
    width: Dp = 120.dp,
    height: Dp = 180.dp
) {
    var isShimmering by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (isShimmering) {
            delay(3000)
            isShimmering = !isShimmering
        }
    }

    Column(
        modifier = modifier
            .width(width)
            .height(height + 60.dp)
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Poster skeleton
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .clipShape(ShapeMedium)
                .background(
                    if (isShimmering) 
                        LinearGradient(
                            colors = listOf(
                                Color(0xFF222222),
                                Color(0xFF333333),
                                Color(0xFF222222)
                            ),
                            start = Alignment.CenterLeft,
                            end = Alignment.CenterRight
                        )
                    else CardDark
                )
        )

        // Title skeleton
        Spacer(modifier = Modifier.height(SpacingXS))
        Box(
            modifier = Modifier
                .width(80.dp)
                .height(16.dp)
                .clipShape(ShapeSmall)
                .background(
                    if (isShimmering) 
                        LinearGradient(
                            colors = listOf(
                                Color(0xFF222222),
                                Color(0xFF333333),
                                Color(0xFF222222)
                            ),
                            start = Alignment.CenterLeft,
                            end = Alignment.CenterRight
                        )
                    else CardDark
                )
        )
    }
}

/**
 * Netflix-Style Empty State
 */
@Composable
fun NetflixEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
    title: String = "No content found",
    subtitle: String = "Try browsing different categories",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .horizontalAlignment = Alignment.CenterHorizontally
            .verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextDarkGray,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(SpacingL))
        Text(
            text = title,
            style = MaterialTheme.typography.h2,
            color = TextWhite,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(SpacingS))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.body2,
            color = TextGray,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
    }
}

/**
 * Netflix-Style Rating Chip
 * Shows rating with star icon
 */
@Composable
fun NetflixRatingChip(
    rating: Float?,
    modifier: Modifier = Modifier
) {
    if (rating == null) return

    Row(
        modifier = modifier
            .wrapContentWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .background(CardDark)
            .clipShape(ShapePill),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
            contentDescription = null,
            tint = Red,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = rating.toString(),
            style = MaterialTheme.typography.caption,
            color = TextWhite,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        )
    }
}