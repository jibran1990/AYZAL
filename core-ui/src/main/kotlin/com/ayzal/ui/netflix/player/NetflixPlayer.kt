package com.ayzal.ui.netflix.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawArc
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.ayzal.ui.netflix.AyzalNetflixTheme.*
import com.ayzal.core.model.UnifiedSubtitle
import com.ayzal.core.model.UnifiedAudioTrack

/**
 * Netflix-Style Video Player UI
 * 
 * Exact Netflix player design:
 * - Large play/pause control
 * - Timeline with scrubber
 * - Current and remaining time
 * - Subtitle selector
 * - Audio selector
 * - Next episode
 - Source selector
 * - Playback settings
 * - Controls fade out automatically
 * - Skip intro/outro buttons
 * - Auto-play next episode
 */
@Composable
fun NetflixVideoPlayer(
    isPlaying: Boolean,
    currentPosition: Long,
    totalDuration: Long,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSubtitleClick: () -> Unit,
    onAudioClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSourceClick: () -> Unit,
    onSkipIntro: () -> Unit,
    onSkipOutro: () -> Unit,
    selectedSubtitle: String?,
    selectedAudio: String?,
    availableSubtitles: List<String> = emptyList(),
    availableAudio: List<String> = emptyList(),
    showSkipIntro: Boolean = false,
    showSkipOutro: Boolean = false,
    isSkippingIntro: Boolean = false,
    isSkippingOutro: Boolean = false,
    modifier: Modifier = Modifier
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var isExpanded by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    // Calculate progress
    val progressValue = if (totalDuration > 0) currentPosition.toFloat() / totalDuration.toFloat() else 0f
    
    // Format time
    val currentTime = formatTime(currentPosition)
    val remainingTime = formatTime(totalDuration - currentPosition)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { 
                        controlsVisible = !controlsVisible
                    }
                )
            }
    ) {
        // Video surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .weight(1f)
        ) {
            // Video content would go here (ExoPlayer surface)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.DarkGray)
            ) {
                Text(
                    text = "Video Content",
                    style = MaterialTheme.typography.body2,
                    color = TextGray,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Large play/pause overlay (like Netflix)
            if (!isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onPlayPause() }
                ) {
                    Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier
                            .size(80.dp)
                            .align(Alignment.Center)
                            .background(
                                Color.Black.copy(alpha = 0.4f),
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    )
                }
            }

            // Skip Intro button
            if (showSkipIntro && !isSkippingIntro) {
                SkipButton(
                    text = "Skip Intro",
                    onClick = onSkipIntro,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = SpacingL)
                )
            }

            // Skip Outro button
            if (showSkipOutro && !isSkippingOutro) {
                SkipButton(
                    text = "Skip Outro",
                    onClick = onSkipOutro,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = SpacingL + 60.dp)
                )
            }

            // Auto-play next episode indicator
            if (currentPosition >= totalDuration - 5000) {
                NextEpisodeCard(
                    onClick = onNext,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = SpacingXL)
                )
            }
        }

        // Controls overlay (fade out when not interacting)
        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.fillMaxSize()
        ) {
            // Dark overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f))
            )

            // Controls panel
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalArrangement(Arrangement.spacedBy(SpacingM))
                    .padding(SpacingL)
            ) {
                // Top row - Title and settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = SpacingS),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AYZAL",
                        style = MaterialTheme.typography.h2,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SpacingM)
                    ) {
                        // Source selector
                        SettingsButton(
                            text = selectedSubtitle ?: "Subtitles",
                            onClick = onSubtitleClick,
                            icon = androidx.compose.ui.graphics.vector.ImageVector.Default
                        )
                        
                        // Audio selector
                        SettingsButton(
                            text = selectedAudio ?: "Audio",
                            onClick = onAudioClick,
                            icon = androidx.compose.ui.graphics.vector.ImageVector.Default
                        )
                        
                        // Settings
                        SettingsButton(
                            text = "Settings",
                            onClick = onSettingsClick,
                            icon = androidx.compose.ui.graphics.vector.ImageVector.Default
                        )
                    }
                }

                // Timeline
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = SpacingM)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentTime,
                            style = MaterialTheme.typography.caption,
                            color = TextWhite,
                            modifier = Modifier.width(40.dp)
                        )
                        
                        // Seek bar
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .background(Color(0xFF333333))
                                .clickable { /* Seek */ }
                        ) {
                            Box(
                                modifier = Modifier
                                    .width((progressValue * 100).coerceAtMost(100f).dp)
                                    .height(4.dp)
                                    .background(Red)
                            )
                        }
                        
                        Text(
                            text = remainingTime,
                            style = MaterialTheme.typography.caption,
                            color = TextWhite,
                            modifier = Modifier.width(40.dp)
                        )
                    }
                }

                // Bottom controls row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalArrangement(Arrangement.spacedBy(SpacingXL)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Previous
                    PlayerButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "Previous",
                        onClick = onPrevious
                    )
                    
                    // Play/Pause (large)
                    PlayerButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = if (isPlaying) "Pause" else "Play",
                        onClick = onPlayPause,
                        isLarge = true
                    )
                    
                    // Next
                    PlayerButton(
                        icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        label = "Next",
                        onClick = onNext
                    )
                }
            }
        }
    }
}

/**
 * Skip Intro/Outro Button
 * Shows countdown and skip button
 */
@Composable
fun SkipButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.body2,
            color = TextWhite,
            modifier = Modifier
                .padding(horizontal = SpacingL, vertical = 4.dp)
                .background(Color.Black.copy(alpha = 0.6f))
                .clipShape(ShapePill)
                .clickable { onClick() }
        )
    }
}

/**
 * Next Episode Card
 * Shows next episode preview with auto-play countdown
 */
@Composable
fun NextEpisodeCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var countdown by remember { mutableStateOf(15) }
    
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(300.dp)
                .height(160.dp)
                .background(CardDark)
                .clipShape(ShapeLarge)
                .clickable { onClick() }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Next Episode",
                    style = MaterialTheme.typography.body2,
                    color = TextGray
                )
                Text(
                    text = "Up next in $countdown",
                    style = MaterialTheme.typography.h3,
                    color = TextWhite
                )
            }
        }
    }
}

/**
 * Settings Button
 * Small button with icon and text
 */
@Composable
fun SettingsButton(
    text: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextWhite,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.caption,
            color = TextWhite,
            modifier = Modifier
                .padding(top = 4.dp)
                .clickable { onClick() }
        )
    }
}

/**
 * Player Button
 * Play/pause/next/previous button
 */
@Composable
fun PlayerButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    isLarge: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (isLarge) 60.dp else 40.dp)
                .background(CardDark)
                .clipShape(ShapeCircle)
                .clickable { onClick() }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextWhite,
                modifier = Modifier
                    .size(if (isLarge) 24.dp else 20.dp)
                    .align(Alignment.Center)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = TextWhite,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * Subtitle Selector Dropdown
 */
@Composable
fun SubtitleSelector(
    selected: String?,
    available: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DropdownMenu(
        expanded = true,
        onDismissRequest = { },
        modifier = modifier
    ) {
        available.forEach { subtitle ->
            DropdownMenuItem(
                text = { Text(text = subtitle, style = MaterialTheme.typography.body2, color = TextWhite) },
                onClick = { /* select subtitle */ },
                colors = DropdownMenuDefaults.colors(
                    containerColor = if (selected == subtitle) RedDark else CardDark,
                    contentColor = TextWhite
                )
            )
        }
        DropdownMenuItem(
            text = { Text(text = "Off", style = MaterialTheme.typography.body2, color = TextWhite) },
            onClick = { /* disable subtitles */ },
            colors = DropdownMenuDefaults.colors(
                containerColor = CardDark,
                contentColor = TextWhite
            )
        )
    }
}

/**
 * Audio Selector Dropdown
 */
@Composable
fun AudioSelector(
    selected: String?,
    available: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DropdownMenu(
        expanded = true,
        onDismissRequest = { },
        modifier = modifier
    ) {
        available.forEach { audio ->
            DropdownMenuItem(
                text = { Text(text = audio, style = MaterialTheme.typography.body2, color = TextWhite) },
                onClick = { /* select audio */ },
                colors = DropdownMenuDefaults.colors(
                    containerColor = if (selected == audio) RedDark else CardDark,
                    contentColor = TextWhite
                )
            )
        }
    }
}

/**
 * Format time in MM:SS or HH:MM:SS format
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

/**
 * Netflix-Style Playback Controls Overlay
 * Compact version for minimal UI
 */
@Composable
fun NetflixPlayerControls(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(SpacingL)
            .verticalArrangement(Arrangement.Center),
        horizontalArrangement = Arrangement.spacedBy(SpacingXL),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerButton(
            icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
            label = "Previous",
            onClick = onPrevious
        )
        
        PlayerButton(
            icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
            label = if (isPlaying) "Pause" else "Play",
            onClick = onPlayPause,
            isLarge = true
        )
        
        PlayerButton(
            icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
            label = "Next",
            onClick = onNext
        )
    }
}