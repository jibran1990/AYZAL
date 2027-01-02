package com.ayzal.ui.netflix.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Netflix-Style Bottom Navigation (Phone)
 * Matches Netflix phone app navigation exactly
 */
@Composable
fun NetflixBottomNavigation(
    selectedIndex: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        BottomNavItem("Home", androidx.compose.ui.graphics.vector.ImageVector.Default),
        BottomNavItem("Search", androidx.compose.ui.graphics.vector.ImageVector.Default),
        BottomNavItem("Downloads", androidx.compose.ui.graphics.vector.ImageVector.Default),
        BottomNavItem("More", androidx.compose.ui.graphics.vector.ImageVector.Default)
    )
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Black),
        horizontalArrangement = Arrangement.spacedBy(SpacingXL),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            BottomNavItem(
                item = item,
                isSelected = index == selectedIndex,
                onClick = { onTabClick(index) }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    item: BottomNavItemData,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .horizontalAlignment = Alignment.CenterHorizontally
            .clickable { onClick() },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.material3.Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (isSelected) Red else TextGray,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.caption,
            color = if (isSelected) Red else TextDarkGray
        )
    }
}

private data class BottomNavItemData(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

/**
 * Netflix-Style Side Navigation (TV)
 * Left side navigation for TV/10-foot interface
 */
@Composable
fun NetflixTvNavigation(
    selectedItem: String,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(240.dp)
            .background(DarkGray),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // AYZAL Logo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(SpacingL)
                .horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AYZAL",
                style = MaterialTheme.typography.h1,
                color = TextWhite,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        
        Divider(color = Divider, thickness = 1.dp)
        
        // Navigation items
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpacingS)
        ) {
            TvNavItem(
                label = "Home",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Home",
                onClick = { onItemClick("Home") }
            )
            TvNavItem(
                label = "TV Shows",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "TV Shows",
                onClick = { onItemClick("TV Shows") }
            )
            TvNavItem(
                label = "Movies",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Movies",
                onClick = { onItemClick("Movies") }
            )
            TvNavItem(
                label = "My List",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "My List",
                onClick = { onItemClick("My List") }
            )
            TvNavItem(
                label = "Continue Watching",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Continue Watching",
                onClick = { onItemClick("Continue Watching") }
            )
            TvNavItem(
                label = "Search",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Search",
                onClick = { onItemClick("Search") }
            )
            TvNavItem(
                label = "New & Popular",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "New & Popular",
                onClick = { onItemClick("New & Popular") }
            )
            TvNavItem(
                label = "Browse by Languages",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Browse by Languages",
                onClick = { onItemClick("Browse by Languages") }
            )
            TvNavItem(
                label = "Account",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Account",
                onClick = { onItemClick("Account") }
            )
            TvNavItem(
                label = "Help Center",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = selectedItem == "Help Center",
                onClick = { onItemClick("Help Center") }
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            TvNavItem(
                label = "Get the App",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = false,
                onClick = { }
            )
            TvNavItem(
                label = "Sign Out",
                icon = androidx.compose.ui.graphics.vector.ImageVector.Default,
                isSelected = false,
                onClick = { }
            )
        }
    }
}

@Composable
private fun TvNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SpacingM, vertical = 4.dp)
            .clickable { onClick() }
            .background(
                if (isSelected) Red.copy(alpha = 0.1f) else Color.Transparent
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) Red else TextGray,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(SpacingM))
        Text(
            text = label,
            style = MaterialTheme.typography.body1,
            color = if (isSelected) Red else TextWhite
        )
    }
}

/**
 * Netflix-Style Top Bar (TV)
 * Top navigation for TV interface
 */
@Composable
fun NetflixTvTopBar(
    title: String,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Black),
        horizontalArrangement = Arrangement.spacedBy(SpacingL),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // AYZAL Logo
        Text(
            text = "AYZAL",
            style = MaterialTheme.typography.h2,
            color = TextWhite
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Search
        TextButton(
            onClick = onSearchClick,
            colors = ButtonDefaults.textButtonColors(
                containerColor = Color.Transparent,
                contentColor = TextWhite
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                    contentDescription = "Search",
                    tint = TextWhite,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.body1,
                    color = TextWhite
                )
            }
        }
    }
}

/**
 * Netflix-Style Content Grid
 * Grid layout for movies/shows browsing
 */
@Composable
fun NetflixContentGrid(
    items: List<UnifiedMedia>,
    onItemClick: (UnifiedMedia) -> Unit,
    columns: Int = 5,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.GridCells.Fixed(columns),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SpacingS),
        verticalArrangement = Arrangement.spacedBy(SpacingL),
        horizontalArrangement = Arrangement.spacedBy(SpacingM)
    ) {
        items(items) { media ->
            NetflixContentCard(
                media = media,
                onClick = { onItemClick(media) },
                isLarge = false
            )
        }
    }
}

/**
 * Netflix-Style Search Bar
 * Prominent search input like Netflix
 */
@Composable
fun NetflixSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(text = "Search", style = MaterialTheme.typography.body1, color = TextGray) },
        leadingIcon = {
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                contentDescription = "Search",
                tint = TextGray
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                androidx.compose.material3.IconButton(
                    onClick = { onQueryChange("") },
                    colors = ButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = TextGray
                    )
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.ui.graphics.vector.ImageVector.Default,
                        contentDescription = "Clear",
                        tint = TextGray
                    )
                }
            }
        },
        colors = TextFieldDefaults.textFieldColors(
            backgroundColor = CardDark,
            focusedContainerColor = CardLighter,
            unfocusedContainerColor = CardDark
        ),
        textStyle = MaterialTheme.typography.body1.copy(color = TextWhite),
        labelStyle = MaterialTheme.typography.body2.copy(color = TextGray),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(CardDark)
            .clipShape(ShapePill)
    )
}

/**
 * Netflix-Style Profile Card
 * Profile selection card like Netflix profile selection screen
 */
@Composable
fun NetflixProfileCard(
    profileName: String,
    isKids: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(180.dp)
            .height(220.dp)
            .background(if (isSelected) Red.copy(alpha = 0.1f) else CardDark)
            .clipShape(ShapeLarge)
            .border(
                if (isSelected) 2.dp else 0.dp,
                Red,
                ShapeLarge
            )
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SpacingM)
    ) {
        // Profile avatar
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(CardLighter)
                .clipShape(ShapeCircle)
        ) {
            Text(
                text = profileName.first().uppercase(),
                style = MaterialTheme.typography.h1,
                color = TextWhite,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        
        // Profile name
        Text(
            text = profileName,
            style = MaterialTheme.typography.body1,
            color = TextWhite,
            textAlign = androidx.compose.ui.text.TextAlign.Center
        )
        
        // Kids badge
        if (isKids) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .background(Red)
                    .clipShape(ShapePill)
            ) {
                Text(
                    text = "KIDS",
                    style = MaterialTheme.typography.caption.copy(
                        color = TextWhite,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}