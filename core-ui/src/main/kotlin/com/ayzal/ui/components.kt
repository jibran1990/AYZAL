package com.ayzal.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*

/**
 * AYZAL wordmark component - original cinematic branding.
 * Displays the AYZAL name with distinctive red accent styling.
 */
@Composable
fun AyzaalWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Sp(24),
    accentColor: Color = AyzaalColors.accentRed
) {
    Text(
        text = "AYZAL",
        modifier = modifier,
        style = TextStyle(
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = AyzaalColors.white
        )
    )
}

/**
 * AYZAL emblem component - original brand emblem.
 * A stylized cinematic symbol representing the AYZAL brand.
 */
@Composable
fun AyzaalEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    accentColor: Color = AyzaalColors.accentRed
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Abstract cinematic emblem - stylized play button with cinematic curves
        Box(
            modifier = Modifier
                .size(size * 0.6f)
                .background(accentColor)
                .clipRounded((size * 0.1f).toDp())
        )
        Box(
            modifier = Modifier
                .size(size * 0.4f)
                .background(AyzaalColors.black)
                .clipRounded((size * 0.05f).toDp())
                .offset(0.dp, size * 0.1f)
        )
    }
}

/**
 * Navigation rail for TV - side navigation with focus indicators.
 */
@Composable
fun AyzaalNavigationRail(
    selectedDestination: NavigationDestination,
    onDestinationSelected: (NavigationDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight().width(AyzaalSpacing.xxl * 5),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // AYZAL Logo at top
        AyzaalWordmark(
            modifier = Modifier.padding(top = AyzaalSpacing.xl, bottom = AyzaalSpacing.xxl),
            fontSize = TextUnit.Sp(20)
        )
        
        NavigationDestination.values().forEach { destination ->
            val isSelected = selectedDestination == destination
            NavigationRailItem(
                destination = destination,
                isSelected = isSelected,
                onClick = { onDestinationSelected(destination) }
            )
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Settings at bottom
        NavigationRailItem(
            destination = NavigationDestination.SETTINGS,
            isSelected = selectedDestination == NavigationDestination.SETTINGS,
            onClick = { onDestinationSelected(NavigationDestination.SETTINGS) },
            icon = Icons.Filled.Settings
        )
    }
}

/**
 * Individual navigation rail item.
 */
@Composable
fun NavigationRailItem(
    destination: NavigationDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.VectorIcon = Icons.Filled.Home
) {
    val label = when (destination) {
        NavigationDestination.HOME -> R.string.navigation_home
        NavigationDestination.MOVIES -> R.string.navigation_movies
        NavigationDestination.TV_SHOWS -> R.string.navigation_tv_shows
        NavigationDestination.SEARCH -> R.string.navigation_search
        NavigationDestination.MY_LIST -> R.string.navigation_my_list
        NavigationDestination.CONTINUE_WATCHING -> R.string.navigation_continue_watching
        NavigationDestination.PROFILES -> R.string.navigation_profiles
        NavigationDestination.SETTINGS -> R.string.navigation_settings
    }
    
    Surface(
        color = if (isSelected) AyzaalColors.accentRed else Color.Transparent,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .padding(vertical = AyzaalSpacing.xs)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AyzaalSpacing.md, vertical = AyzaalSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                tint = if (isSelected) AyzaalColors.black else AyzaalColors.white,
                contentDescription = null,
                modifier = Modifier.size(AyzaalSpacing.xl)
            )
            Text(
                text = label,
                style = AyzaalTypography.labelSmall,
                color = if (isSelected) AyzaalColors.black else AyzaalColors.white,
                modifier = Modifier.padding(start = AyzaalSpacing.md)
            )
        }
    }
}

/**
 * Content skeleton for loading states.
 */
@Composable
fun AyzaalSkeleton(
    modifier: Modifier = Modifier,
    shape: androidx.compose.foundation.shape.Shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
) {
    Box(
        modifier = modifier.background(AyzaalColors.cardBackground).clip(shape)
    )
}

/**
 * Content rail skeleton for loading states.
 */
@Composable
fun AyzaalRailSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 6
) {
    LazyRow(
        modifier = modifier.fillMaxWidth()
    ) {
        items(itemCount) { _ ->
            AyzaalSkeleton(
                modifier = Modifier
                    .width(AyzaalSpacing.xxl * 2.5)
                    .height(AyzaalSpacing.xxl * 1.5)
                    .padding(AyzaalSpacing.xs)
            )
        }
    }
}