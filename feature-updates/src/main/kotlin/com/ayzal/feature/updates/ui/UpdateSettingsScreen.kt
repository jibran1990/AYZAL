package com.ayzal.feature.updates.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.feature.updates.manager.UpdateManager
import com.ayzal.feature.updates.model.*
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * App Update Centre Screen (Settings → App Updates).
 * 
 * Features:
 * - Check for Updates button
 * - Download Update button
 * - Install Update button
 * - Automatic Update Checks toggle
 * - Stable / Beta Channel selection
 * - View Changelog
 * - Release History
 * - Remind Me Later
 * - Retry Failed Download
 */
@Composable
fun UpdateSettingsScreen(
    updateManager: UpdateManager,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by updateManager.state.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AyzalColors.Black)
            .padding(AyzalSpacing.md)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AyzalSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                colors = ButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = AyzalColors.white
                )
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    contentDescription = "Back",
                    tint = AyzalColors.white,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = "App Updates",
                style = AyzalTypography.headlineLarge,
                color = AyzalColors.white
            )
        }

        Divider(color = AyzalColors.divider, thickness = 1.dp)

        // Current Version
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AyzalSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Current Version",
                style = AyzalTypography.body2,
                color = AyzalColors.secondaryText
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = state.currentVersion,
                style = AyzalTypography.body1,
                color = AyzalColors.white
            )
        }

        Divider(color = AyzalColors.divider, thickness = 1.dp)

        // Update Status
        when (state.status) {
            UpdateStatus.IDLE -> {
                if (state.hasUpdateAvailable() && state.latestUpdate != null) {
                    UpdateAvailableCard(
                        update = state.latestUpdate!!,
                        onCheckForUpdates = { },
                        onDownloadUpdate = { },
                        onInstallUpdate = { },
                        onRemindLater = { }
                    )
                } else {
                    UpdateCheckCard(
                        onCheckForUpdates = { },
                        isChecking = state.status == UpdateStatus.CHECKING
                    )
                }
            }
            UpdateStatus.CHECKING -> {
                UpdateCheckCard(
                    onCheckForUpdates = { },
                    isChecking = true
                )
            }
            UpdateStatus.DOWNLOADING -> {
                DownloadProgressCard(
                    progress = state.downloadProgress!!,
                    onRetry = { }
                )
            }
            UpdateStatus.READY_TO_INSTALL -> {
                ReadyToInstallCard(
                    update = state.latestUpdate!!,
                    onInstall = { },
                    onRetry = { }
                )
            }
            UpdateStatus.INSTALLING -> {
                InstallingCard()
            }
            UpdateStatus.INSTALLED -> {
                InstalledCard(
                    onDismiss = { }
                )
            }
            UpdateStatus.FAILED -> {
                UpdateErrorCard(
                    error = state.error ?: "Unknown error",
                    onRetry = { }
                )
            }
        }

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Update Settings
        SectionTitle(title = "Update Settings")

        // Automatic Update Checks toggle
        var autoCheck by remember { mutableStateOf(updateManager.getSettings().autoCheckEnabled) }
        ToggleSwitch(
            title = "Automatic Update Checks",
            isOn = autoCheck,
            onToggle = { autoCheck = it }
        )

        // Release Channel
        ReleaseChannelSelector(
            currentChannel = updateManager.getSettings().releaseChannel,
            onChannelChange = { }
        )

        // Download over WiFi only
        var wifiOnly by remember { mutableStateOf(updateManager.getSettings().downloadOverWifiOnly) }
        ToggleSwitch(
            title = "Download over WiFi Only",
            isOn = wifiOnly,
            onToggle = { wifiOnly = it }
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.lg))

        // Release History
        SectionTitle(title = "Release History")
        Text(
            text = "No previous releases",
            style = AyzalTypography.body2,
            color = AyzalColors.mutedText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AyzalSpacing.md)
        )
    }
}

/**
 * Update Available Card
 */
@Composable
fun UpdateAvailableCard(
    update: com.ayzal.feature.updates.model.AppUpdate,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onRemindLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        Text(
            text = "Update Available",
            style = AyzalTypography.headlineMedium,
            color = AyzalColors.accentRed
        )

        Text(
            text = "Version ${update.version} is available",
            style = AyzalTypography.body2,
            color = AyzalColors.secondaryText
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.sm))

        if (update.releaseNotes != null) {
            Text(
                text = update.releaseNotes,
                style = AyzalTypography.body2,
                color = AyzalColors.white,
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(AyzalSpacing.sm))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AyzalSpacing.s)
        ) {
            Button(
                onClick = onDownloadUpdate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AyzalColors.accentRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(AyzalSpacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Download",
                    style = AyzalTypography.button,
                    color = Color.White
                )
            }

            Button(
                onClick = onRemindLater,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AyzalColors.cardBackground,
                    contentColor = AyzalColors.white
                ),
                shape = RoundedCornerShape(AyzalSpacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Remind Later",
                    style = AyzalTypography.button,
                    color = AyzalColors.white
                )
            }
        }
    }
}

/**
 * Update Check Card
 */
@Composable
fun UpdateCheckCard(
    onCheckForUpdates: () -> Unit,
    isChecking: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        if (isChecking) {
            CircularProgressIndicator(
                color = AyzalColors.accentRed,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AyzalSpacing.sm)
            )
            Text(
                text = "Checking for updates...",
                style = AyzalTypography.body2,
                color = AyzalColors.secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AyzalSpacing.sm)
            )
        }

        Button(
            onClick = onCheckForUpdates,
            colors = ButtonDefaults.buttonColors(
                containerColor = AyzalColors.accentRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(AyzalSpacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Check for Updates",
                style = AyzalTypography.button,
                color = Color.White
            )
        }
    }
}

/**
 * Download Progress Card
 */
@Composable
fun DownloadProgressCard(
    progress: com.ayzal.feature.updates.model.DownloadProgress,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        Text(
            text = "Downloading Update",
            style = AyzalTypography.headlineMedium,
            color = AyzalColors.white
        )

        LinearProgressIndicator(
            progress = progress.progressPercent,
            color = AyzalColors.accentRed,
            trackColor = AyzalColors.divider,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "${(progress.progressPercent * 100).toInt()}%",
            style = AyzalTypography.body2,
            color = AyzalColors.secondaryText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AyzalSpacing.sm)
        )

        if (progress.error != null) {
            Text(
                text = progress.error,
                style = AyzalTypography.caption,
                color = AyzalColors.error,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AyzalColors.cardBackground,
                    contentColor = AyzalColors.white
                ),
                shape = RoundedCornerShape(AyzalSpacing.sm)
            ) {
                Text(
                    text = "Retry",
                    style = AyzalTypography.caption,
                    color = AyzalColors.white
                )
            }
        }
    }
}

/**
 * Ready to Install Card
 */
@Composable
fun ReadyToInstallCard(
    update: com.ayzal.feature.updates.model.AppUpdate,
    onInstall: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        Text(
            text = "Update Ready to Install",
            style = AyzalTypography.headlineMedium,
            color = AyzalColors.accentRed
        )

        Text(
            text = "Version ${update.version} is ready to install",
            style = AyzalTypography.body2,
            color = AyzalColors.secondaryText
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.sm))

        Button(
            onClick = onInstall,
            colors = ButtonDefaults.buttonColors(
                containerColor = AyzalColors.accentRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(AyzalSpacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Install Update",
                style = AyzalTypography.button,
                color = Color.White
            )
        }
    }
}

/**
 * Installing Card
 */
@Composable
fun InstallingCard(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        CircularProgressIndicator(
            color = AyzalColors.accentRed,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AyzalSpacing.sm)
        )
        Text(
            text = "Installing Update...",
            style = AyzalTypography.body2,
            color = AyzalColors.white,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Installed Card
 */
@Composable
fun InstalledCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
            contentDescription = null,
            tint = AyzalColors.accentRed,
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.CenterHorizontally)
        )
        Text(
            text = "Update Installed",
            style = AyzalTypography.headlineMedium,
            color = AyzalColors.white,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AyzalSpacing.sm)
                .textAlign(androidx.compose.ui.text.TextAlign.Center)
        )
        Text(
            text = "AYZAL has been updated. Please restart the app to apply changes.",
            style = AyzalTypography.body2,
            color = AyzalColors.secondaryText,
            modifier = Modifier
                .fillMaxWidth()
                .textAlign(androidx.compose.ui.text.TextAlign.Center)
        )
    }
}

/**
 * Update Error Card
 */
@Composable
fun UpdateErrorCard(
    error: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        Text(
            text = "Update Failed",
            style = AyzalTypography.headlineMedium,
            color = AyzalColors.error
        )
        Text(
            text = error,
            style = AyzalTypography.body2,
            color = AyzalColors.secondaryText,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = AyzalColors.cardBackground,
                contentColor = AyzalColors.white
            ),
            shape = RoundedCornerShape(AyzalSpacing.sm)
        ) {
            Text(
                text = "Retry",
                style = AyzalTypography.caption,
                color = AyzalColors.white
            )
        }
    }
}

/**
 * Release Channel Selector
 */
@Composable
fun ReleaseChannelSelector(
    currentChannel: com.ayzal.feature.updates.model.ReleaseChannel,
    onChannelChange: (com.ayzal.feature.updates.model.ReleaseChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Release Channel",
            style = AyzalTypography.body2,
            color = AyzalColors.secondaryText,
            modifier = Modifier.padding(bottom = AyzalSpacing.sm)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AyzalSpacing.s)
        ) {
            listOf(
                com.ayzal.feature.updates.model.ReleaseChannel.STABLE to "Stable",
                com.ayzal.feature.updates.model.ReleaseChannel.BETA to "Beta"
            ).forEach { (channel, label) ->
                val isSelected = currentChannel == channel
                Button(
                    onClick = { onChannelChange(channel) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) AyzalColors.accentRed else AyzalColors.cardBackground,
                        contentColor = if (isSelected) Color.White else AyzalColors.white
                    ),
                    shape = RoundedCornerShape(AyzalSpacing.sm),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        style = AyzalTypography.caption,
                        color = if (isSelected) Color.White else AyzalColors.secondaryText
                    )
                }
            }
        }
    }
}

/**
 * Section Title
 */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = AyzalTypography.headlineSmall,
        color = AyzalColors.white,
        modifier = modifier.padding(vertical = AyzalSpacing.sm)
    )
}