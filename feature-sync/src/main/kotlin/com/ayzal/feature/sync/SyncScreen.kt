package com.ayzal.feature.sync

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.account.account.ConnectedDevice
import com.ayzal.account.account.AccountManager
import com.ayzal.ui.netflix.AyzalNetflixTheme.*
import com.ayzal.sync.engine.SyncEngine
import com.ayzal.sync.engine.model.SyncStatus

/**
 * Cloud Sync Screen.
 * 
 * Provides:
 * - Sync status indicator
 * * Manual Sync Now button
 * - Connected devices management
 * - Repository management
 * - Extension management
 * - Watch history
 * - My List
 * - Account logout
 */
@Composable
fun CloudSyncScreen(
    syncEngine: SyncEngine,
    accountManager: com.ayzal.account.AccountManager,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val syncState by syncEngine.syncState.collectAsState()
    val lastSyncTime by syncEngine.lastSyncTime.collectAsState()
    val pendingChanges by syncEngine.pendingChanges.collectAsState()
    val conflicts by syncEngine.conflicts.collectAsState()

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
                text = "Cloud Sync",
                style = AyzalTypography.headlineLarge,
                color = AyzalColors.white
            )
        }

        Divider(color = AyzalColors.divider, thickness = 1.dp)

        // Sync Status
        SyncStatusCard(
            status = syncState,
            lastSyncTime = lastSyncTime,
            pendingChanges = pendingChanges,
            conflicts = conflicts.size,
            onSyncNow = { },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Connected Devices
        SectionTitle(title = "Connected Devices")
        ConnectedDevicesList(
            devices = emptyList(), // Would come from account manager
            onDeviceClick: { },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Repository Management
        SectionTitle(title = "Provider Repositories")
        RepositoryList(
            repositories = emptyList(),
            onRepositoryClick: { },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Extension Management
        SectionTitle(title = "Extensions & Add-ons")
        ExtensionList(
            extensions = emptyList(),
            onExtensionClick: { },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Watch History & My List
        SectionTitle(title = "Personal Data")
        SyncStatusRow(
            title = "Watch History",
            subtitle = "Synced across devices",
            status = "Synced",
            modifier = Modifier.fillMaxWidth()
        )
        SyncStatusRow(
            title = "My List",
            subtitle = "Synced across devices",
            status = "Synced",
            modifier = Modifier.fillMaxWidth()
        )
        SyncStatusRow(
            title = "Continue Watching",
            subtitle = "Synced across devices",
            status = "Synced",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(AyzalSpacing.lg))

        // Sign Out
        Button(
            onClick = { },
            colors = ButtonDefaults.buttonColors(
                containerColor = AyzalColors.cardBackground,
                contentColor = AyzalColors.accentRed
            ),
            shape = RoundedCornerShape(AyzalSpacing.xs),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Sign Out",
                style = AyzalTypography.button,
                color = AyzalColors.accentRed
            )
        }
    }
}

/**
 * Sync status card showing current sync state.
 */
@Composable
fun SyncStatusCard(
    status: SyncStatus,
    lastSyncTime: Long?,
    pendingChanges: Int,
    conflicts: Int,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AyzalColors.cardBackground)
            .clipRounded(AyzalSpacing.md)
            .padding(AyzalSpacing.md)
    ) {
        // Status indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(when (status) {
                        SyncStatus.SYNCED -> AyzalColors.accentRed
                        SyncStatus.SYNCING -> AyzalColors.secondaryText
                        SyncStatus.ERROR -> AyzalColors.error
                        else -> AyzalColors.mutedText
                    })
                    .clipRounded(AyzalSpacing.xs)
            )
            Spacer(modifier = Modifier.width(AyzalSpacing.sm))
            Text(
                text = when (status) {
                    SyncStatus.SYNCED -> "Synced"
                    SyncStatus.SYNCING -> "Syncing..."
                    SyncStatus.IDLE -> "Idle"
                    SyncStatus.CONFLICT_DETECTED -> "Conflicts Detected"
                    SyncStatus.SYNC_ERROR -> "Sync Error"
                    else -> "Unknown"
                },
                style = AyzalTypography.body1,
                color = AyzalColors.white
            )
        }

        // Last sync time
        Text(
            text = lastSyncTime?.let { "Last synced: ${android.text.format.DateFormat.format("MMM dd, HH:mm", it)}" }
                ?: "Never synced",
            style = AyzalTypography.caption,
            color = AyzalColors.mutedText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AyzalSpacing.xs)
        )

        // Pending changes
        Text(
            text = "$pendingChanges pending changes",
            style = AyzalTypography.caption,
            color = AyzalColors.secondaryText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AyzalSpacing.sm)
        )

        // Sync button
        Button(
            onClick = onSyncNow,
            colors = ButtonDefaults.buttonColors(
                containerColor = AyzalColors.accentRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(AyzalSpacing.xs),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Sync Now",
                style = AyzalTypography.button,
                color = Color.White
            )
        }
    }
}

/**
 * Connected devices list.
 */
@Composable
fun ConnectedDevicesList(
    devices: List<ConnectedDevice>,
    onDeviceClick: (ConnectedDevice) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (devices.isEmpty()) {
            Text(
                text = "No connected devices",
                style = AyzalTypography.body2,
                color = AyzalColors.mutedText,
                modifier = Modifier.fillMaxWidth().padding(vertical = AyzalSpacing.md)
            )
        } else {
            devices.forEach { device ->
                ConnectedDeviceRow(
                    device = device,
                    onClick = { onDeviceClick(device) }
                )
                Divider(color = AyzalColors.divider, thickness = 1.dp)
            }
        }
    }
}

/**
 * Connected device row.
 */
@Composable
fun ConnectedDeviceRow(
    device: ConnectedDevice,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
            contentDescription = null,
            tint = AyzalColors.secondaryText,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(AyzalSpacing.md))
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = device.deviceName,
                style = AyzalTypography.body1,
                color = AyzalColors.white
            )
            Text(
                text = "${device.deviceType} • Last active: ${device.lastActiveAt}",
                style = AyzalTypography.caption,
                color = AyzalColors.mutedText
            )
        }
        if (device.isCurrentDevice) {
            Text(
                text = "Current",
                style = AyzalTypography.caption,
                color = AyzalColors.accentRed
            )
        }
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
            contentDescription = null,
            tint = AyzalColors.mutedText,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Repository list for sync.
 */
@Composable
fun RepositoryList(
    repositories: List<String>,
    onRepositoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (repositories.isEmpty()) {
            Text(
                text = "No repositories configured",
                style = AyzalTypography.body2,
                color = AyzalColors.mutedText,
                modifier = Modifier.fillMaxWidth().padding(vertical = AyzalSpacing.md)
            )
        } else {
            repositories.forEach { repo ->
                Text(
                    text = repo,
                    style = AyzalTypography.body2,
                    color = AyzalColors.white,
                    modifier = Modifier.fillMaxWidth().padding(vertical = AyzalSpacing.xs)
                )
                Divider(color = AyzalColors.divider, thickness = 1.dp, height = 1.dp)
            }
        }
    }
}

/**
 * Extension list for sync.
 */
@Composable
fun ExtensionList(
    extensions: List<String>,
    onExtensionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (extensions.isEmpty()) {
            Text(
                text = "No extensions configured",
                style = AyzalTypography.body2,
                color = AyzalColors.mutedText,
                modifier = Modifier.fillMaxWidth().padding(vertical = AyzalSpacing.md)
            )
        } else {
            extensions.forEach { ext ->
                Text(
                    text = ext,
                    style = AyzalTypography.body2,
                    color = AyzalColors.white,
                    modifier = Modifier.fillMaxWidth().padding(vertical = AyzalSpacing.xs)
                )
                Divider(color = AyzalColors.divider, thickness = 1.dp, height = 1.dp)
            }
        }
    }
}

/**
 * Sync status row.
 */
@Composable
fun SyncStatusRow(
    title: String,
    subtitle: String?,
    status: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AyzalSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = AyzalTypography.body1,
            color = AyzalColors.white
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = status,
            style = AyzalTypography.caption,
            color = AyzalColors.secondaryText
        )
    }
}

/**
 * Section title for sync screen.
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