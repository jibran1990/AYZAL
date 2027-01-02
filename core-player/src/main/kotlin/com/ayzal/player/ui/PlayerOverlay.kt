package com.ayzal.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.unit.dp
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Netflix/Stremio Origin-style Video Player Overlay UI.
 * 
 * Dark-glass aesthetic with:
 * - Full-bleed video playback layer with top/bottom gradient scrims
 * - Top-left metadata block with title, season/episode, rating
 * - Top-right action pills (download, lock screen, cast)
 * - Center playback controls (rewind 10s, play/pause, forward 10s)
 * - Bottom timeline with scrub bar
 * - Bottom-left stream info strip
 * - Bottom-right utility pill bar (6 buttons)
 * - Auto-hide after 4 seconds of inactivity
 * - D-pad focus rings for Android TV remote navigation
 */
@Composable
fun AyzaalPlayerOverlay(
    isPlaying: Boolean = true,
    currentPosition: Long = 0,
    totalDuration: Long = 3600000,
    title: String = "Featured Content",
    subtitle: String = "S1 E3 • Attachment",
    rating: String = "TV-14",
    isLoading: Boolean = false,
    onPlayPause: () -> Unit = { },
    onSeek: (Long) -> Unit = { },
    onNext: () -> Unit = { },
    onPrevious: () -> Unit = { },
    onDownload: () -> Unit = { },
    onLockScreen: () -> Unit = { },
    onCast: () -> Unit = { },
    onSkipIntro: () -> Unit = { },
    onSkipOutro: () -> Unit = { },
    onSubtitles: () -> Unit = { },
    onAudio: () -> Unit = { },
    onSources: () -> Unit = { },
    onSettings: () -> Unit = { },
    onSkip10sBack: () -> Unit = { },
    onSkip10sForward: () -> Unit = { },
    modifier: Modifier = Modifier
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var aspectRatio by remember { mutableStateOf("Original") }
    var isSkipIntroVisible by remember { mutableStateOf(false) }
    var isSkipOutroVisible by remember { mutableStateOf(false) }

    // Auto-hide controls after 4 seconds of inactivity
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(4000)
            controlsVisible = false
        }
    }

    // Format time
    val currentTime = formatTime(currentPosition)
    val remainingTime = formatTime(totalDuration - currentPosition)
    val progress = if (totalDuration > 0) currentPosition.toFloat() / totalDuration.toFloat() else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AyzalColors.Black)
    ) {
        // Video playback area with gradient scrims
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AyzalColors.Black)
        ) {
            // Video content placeholder
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AyzalColors.secondaryBlack)
            ) {
                Text(
                    text = title,
                    style = AyzalTypography.body1,
                    color = AyzalColors.white,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Top gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        LinearGradient(
                            colors = listOf(
                                AyzalColors.Black.copy(alpha = 0.65f),
                                Color.Transparent
                            ),
                            start = Alignment.TopCenter,
                            end = Alignment.BottomCenter
                        )
                    )
                    .align(Alignment.TopStart)
            )

            // Bottom gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        LinearGradient(
                            colors = listOf(
                                Color.Transparent,
                                AyzalColors.Black.copy(alpha = 0.65f)
                            ),
                            start = Alignment.TopCenter,
                            end = Alignment.BottomCenter
                        )
                    )
                    .align(Alignment.BottomStart)
            )

            // Top-left metadata block
            Column(
                modifier = Modifier
                    .padding(top = 16.dp, start = 16.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = title,
                    style = AyzalTypography.headlineMedium,
                    color = AyzalColors.white,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = AyzalTypography.caption,
                    color = AyzalColors.white.copy(alpha = 0.9f)
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .background(AyzalColors.cardBackground)
                            .clipRounded(AyzalSpacing.xs)
                    ) {
                        Text(
                            text = rating,
                            style = AyzalTypography.caption.copy(
                                fontSize = 10.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            ),
                            color = AyzalColors.accentRed,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Top-right action pills
            Row(
                modifier = Modifier
                    .padding(top = 16.dp, end = 16.dp)
                    .align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionPillButton(
                    icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    label = "Download",
                    onClick = onDownload
                )
                ActionPillButton(
                    icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    label = "Lock",
                    onClick = onLockScreen
                )
                ActionPillButton(
                    icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    label = "Cast",
                    onClick = onCast
                )
            }

            // Center playback controls
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalArrangement(Arrangement.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .wrapContentWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Rewind 10s
                    PlayerControlButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "10s",
                        onClick = onSkip10sBack
                    )
                    // Play/Pause
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(AyzalColors.accentRed)
                            .clipRounded(32.dp)
                            .clickable { onPlayPause() }
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp).align(Alignment.Center)
                        )
                    }
                    // Forward 10s
                    PlayerControlButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "10s",
                        onClick = onSkip10sForward
                    )
                }

                // Aspect ratio pill
                TextButton(
                    onClick = { },
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = AyzalColors.cardBackground.copy(alpha = 0.8f),
                        contentColor = AyzalColors.white
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = aspectRatio,
                        style = AyzalTypography.caption,
                        color = AyzalColors.white
                    )
                }
            }

            // Skip intro/outro badges
            if (isSkipIntroVisible) {
                SkipButton(
                    text = "Skip Intro",
                    onClick = onSkipIntro,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 200.dp)
                )
            }
            if (isSkipOutroVisible) {
                SkipButton(
                    text = "Skip Outro",
                    onClick = onSkipOutro,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 120.dp)
                )
            }
        }

        // Bottom timeline and controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AyzalSpacing.sm)
                .align(Alignment.Bottom)
        ) {
            // Timeline row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AyzalSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentTime,
                    style = AyzalTypography.caption.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                    ),
                    color = AyzalColors.white,
                    modifier = Modifier.width(48.dp)
                )

                // Scrub bar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(AyzalColors.divider)
                        .clickable { onSeek(currentPosition.toLong()) }
                ) {
                    Box(
                        modifier = Modifier
                            .width((progress * 100).coerceIn(0f, 1f).dp)
                            .height(4.dp)
                            .background(AyzalColors.accentRed)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(Color.White)
                                .clipRounded(AyzalSpacing.xs)
                                .offset(x = ((progress * 100).coerceIn(0f, 1f) * 100).dp - 9.dp)
                        )
                    }
                }

                Text(
                    text = "-$remainingTime",
                    style = AyzalTypography.caption.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                    ),
                    color = AyzalColors.white,
                    modifier = Modifier.width(48.dp)
                )
            }

            // Bottom controls row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AyzalSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AyzalSpacing.md)
            ) {
                // Bottom-left stream info strip
                Row(
                    modifier = Modifier
                        .wrapContentWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StreamInfoChip(
                        text = "1080p",
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default
                    )
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = null,
                        tint = AyzalColors.mutedText,
                        modifier = Modifier.size(8.dp)
                    )
                    StreamInfoChip(
                        text = "AAC • 1.1 GB",
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default
                    )
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = null,
                        tint = AyzalColors.mutedText,
                        modifier = Modifier.size(8.dp)
                    )
                    StreamInfoChip(
                        text = "Speaker • Extraflix.Pw - [Urdu] 5.1",
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom-right utility pill bar
                Row(
                    modifier = Modifier
                        .wrapContentWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityPillButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "Next",
                        onClick = onNext
                    )
                    UtilityPillButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "PiP",
                        onClick = { }
                    )
                    UtilityPillButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "CC",
                        onClick = onSubtitles
                    )
                    UtilityPillButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "Source",
                        onClick = onSources
                    )
                    UtilityPillButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "1×",
                        onClick = { }
                    )
                    UtilityPillButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "Full",
                        onClick = { }
                    )
                }
            }
        }

        // Controls overlay fade
        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AyzalColors.Black.copy(alpha = 0.1f))
            )
        }
    }
}

/**
 * Action pill button for top-right controls.
 */
@Composable
fun ActionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(AyzalColors.cardBackground.copy(alpha = 0.45f))
                .clipRounded(AyzalSpacing.xxl)
                .clickable { onClick() }
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp).align(Alignment.Center)
            )
        }
        Text(
            text = label,
            style = AyzalTypography.caption,
            color = AyzalColors.white,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Player control button (rewind/forward).
 */
@Composable
fun PlayerControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(AyzalColors.cardBackground.copy(alpha = 0.45f))
                .clipRounded(AyzalSpacing.xxl)
                .clickable { onClick() }
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp).align(Alignment.Center)
            )
        }
        Text(
            text = label,
            style = AyzalTypography.caption,
            color = AyzalColors.white,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Skip button overlay.
 */
@Composable
fun SkipButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable { onClick() }
    ) {
        Text(
            text = text,
            style = AyzalTypography.headlineMedium,
            color = Color.White,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .background(AyzalColors.black.copy(alpha = 0.6f))
                .clipRounded(AyzalSpacing.xxl)
        )
    }
}

/**
 * Stream info chip for bottom-left strip.
 */
@Composable
fun StreamInfoChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AyzalColors.mutedText,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            style = AyzalTypography.caption,
            color = AyzalColors.white,
            modifier = Modifier.padding(vertical = 2.dp)
        )
    }
}

/**
 * Utility pill button for bottom-right bar.
 */
@Composable
fun UtilityPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(AyzalColors.cardBackground.copy(alpha = 0.45f))
                .clipRounded(AyzalSpacing.xxl)
                .clickable { onClick() }
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp).align(Alignment.Center)
            )
        }
        Text(
            text = label,
            style = AyzalTypography.caption,
            color = AyzalColors.white,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Format time in MM:SS or HH:MM:SS format.
 */
private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}