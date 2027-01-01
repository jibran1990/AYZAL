package app.ayzal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.AyzalDimens
import app.ayzal.ui.theme.LocalIsTv
import coil.compose.AsyncImage

/** Remote image with a branded fallback when the URL is missing or fails to load. */
@Composable
fun PosterImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackTitle: String? = null,
) {
    Box(modifier = modifier.background(AyzalColors.Card), contentAlignment = Alignment.Center) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                AyzalMark(size = 30.dp, accent = AyzalColors.Red.copy(alpha = 0.9f), primary = AyzalColors.Dim)
                if (!fallbackTitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = fallbackTitle,
                        color = AyzalColors.Dim,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

/** Small ecosystem chip: NUVIO / STREMIO / CLOUDSTREAM. */
@Composable
fun EcosystemBadge(ecosystem: Ecosystem, modifier: Modifier = Modifier) {
    val bg = when (ecosystem) {
        Ecosystem.NUVIO -> Color(0xFF2A0A0C)
        Ecosystem.STREMIO -> Color(0xFF1F1F1F)
        Ecosystem.CLOUDSTREAM -> Color(0xFF101C2C)
    }
    val fg = when (ecosystem) {
        Ecosystem.NUVIO -> AyzalColors.Red
        Ecosystem.STREMIO -> AyzalColors.White
        Ecosystem.CLOUDSTREAM -> Color(0xFF7CC4FF)
    }
    Text(
        text = ecosystem.label.uppercase(),
        color = fg,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

/** Standard poster card used in rails and grids on phone and TV. */
@Composable
fun MediaCard(
    media: UnifiedMedia,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    showTitle: Boolean = true,
    showProvider: Boolean = true,
    showProgress: Float? = null,
    badgeText: String? = null,
    subtitleText: String? = null,
) {
    val isTv = LocalIsTv.current
    val cardWidth = width ?: if (isTv) AyzalDimens.railPosterWidthTv else AyzalDimens.railPosterWidthPhone
    Column(
        modifier = modifier.width(cardWidth),
        horizontalAlignment = Alignment.Start,
    ) {
        FocusableScale(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            onClickLabel = "Open ${media.title}",
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(8.dp)),
            ) {
                PosterImage(
                    url = media.poster ?: media.landscapePoster,
                    contentDescription = media.title,
                    modifier = Modifier.fillMaxSize(),
                    fallbackTitle = media.title,
                )
                // bottom gradient for badge legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000)))),
                )
                if (showProvider) {
                    EcosystemBadge(
                        ecosystem = media.ecosystem,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    )
                }
                val badge = badgeText ?: media.certification?.takeIf { it.isNotBlank() }
                if (badge != null) {
                    Text(
                        text = badge,
                        color = AyzalColors.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(AyzalColors.Red)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                if (showProgress != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(AyzalColors.Line),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(showProgress.coerceIn(0f, 1f))
                                .height(4.dp)
                                .background(AyzalColors.Red),
                        )
                    }
                }
            }
        }
        if (showTitle) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = media.title,
                color = AyzalColors.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = subtitleText ?: listOfNotNull(
                media.displayYear().takeIf { it.isNotBlank() },
                media.providerName.takeIf { it.isNotBlank() && !isTv },
            ).joinToString(" · ").takeIf { it.isNotBlank() }
            if (sub != null) {
                Text(
                    text = sub,
                    color = AyzalColors.Dim,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** Compact horizontal card for Continue Watching with episode info and progress. */
@Composable
fun ContinueWatchingCard(
    title: String,
    episodeLabel: String?,
    imageUrl: String?,
    progress: Float,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTv.current
    val cardWidth = if (isTv) 280.dp else 210.dp
    Column(modifier = modifier.width(cardWidth)) {
        FocusableScale(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            onClickLabel = "Resume $title",
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp)),
            ) {
                PosterImage(
                    url = imageUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    fallbackTitle = title,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))),
                )
                // play chip
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99000000))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text("▶", color = AyzalColors.White, fontSize = 18.sp)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(AyzalColors.Line),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(AyzalColors.Red),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = AyzalColors.White,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!episodeLabel.isNullOrBlank()) {
                    Text(
                        text = episodeLabel,
                        color = AyzalColors.Dim,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onRemove != null) {
                FocusableScale(
                    onClick = onRemove,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.padding(start = 6.dp),
                ) {
                    Text(
                        "✕",
                        color = AyzalColors.Muted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(6.dp),
                    )
                }
            }
        }
    }
}
