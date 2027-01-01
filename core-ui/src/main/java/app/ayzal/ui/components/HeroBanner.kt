package app.ayzal.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv
import kotlinx.coroutines.delay

/**
 * Cinematic featured carousel for the top of Home. Uses a large landscape backdrop, red/black
 * gradient scrims, title, metadata line and Play / Details actions.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeroCarousel(
    items: List<UnifiedMedia>,
    onPlay: (UnifiedMedia) -> Unit,
    onDetails: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier,
    autoRotate: Boolean = true,
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    if (autoRotate && items.size > 1) {
        LaunchedEffect(pagerState.pageCount) {
            while (true) {
                delay(7000)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(next)
                }
            }
        }
    }
    val isTv = LocalIsTv.current
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isTv) Modifier.height(420.dp) else Modifier.aspectRatio(16f / 10f)),
        ) { page ->
            val media = items[page]
            HeroSlide(media = media, onPlay = { onPlay(media) }, onDetails = { onDetails(media) })
        }
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(items.size.coerceAtMost(10)) { index ->
                    val active = index == pagerState.currentPage % 10
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(3.dp)
                            .width(if (active) 18.dp else 8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (active) AyzalColors.Red else AyzalColors.Line),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSlide(
    media: UnifiedMedia,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        PosterImage(
            url = media.landscapePoster ?: media.background ?: media.poster,
            contentDescription = media.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            fallbackTitle = media.title,
        )
        // Left-to-right and bottom scrims keep text legible over any artwork.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xF2000000),
                        0.45f to Color(0x99000000),
                        0.85f to Color(0x22000000),
                        1f to Color(0x66000000),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x33000000),
                        0.6f to Color(0x00000000),
                        1f to AyzalColors.Black,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EcosystemBadge(media.ecosystem)
                val year = media.displayYear()
                if (year.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(year, color = AyzalColors.Muted, style = MaterialTheme.typography.labelMedium)
                }
                media.certification?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.width(8.dp))
                    Text(it, color = AyzalColors.Muted, style = MaterialTheme.typography.labelMedium)
                }
                media.rating?.takeIf { it > 0 }?.let {
                    Spacer(Modifier.width(8.dp))
                    Text("★ ${"%.1f".format(it)}", color = AyzalColors.Success, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = media.title,
                color = AyzalColors.White,
                style = if (LocalIsTv.current) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (media.genres.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = media.genres.take(3).joinToString(" • "),
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val description = media.description
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(text = "Play", onClick = onPlay, icon = Icons.Filled.PlayArrow, compact = true)
                SecondaryButton(text = "More Info", onClick = onDetails, icon = Icons.Filled.Info, compact = true)
            }
        }
    }
}
