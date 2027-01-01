package com.ayzal.feature.profiles

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalTypography
import com.ayzal.ui.theme.AyzaalSpacing

/**
 * Profiles feature implementing profile selection and management.
 * 
 * Features:
 * - Profile selection screen with avatars
 * - Profile creation and editing
 * - Kids profile with restricted content
 * - Profile-specific watch history
 * - Profile-specific My List
 * - Original AYZAL profile artwork
 */
@Composable
fun ProfilesScreen(
    onMediaSelected: (UnifiedMedia) -> Unit,
    onNavigate: (NavigationDestination) -> Unit
) {
    val currentProfile = remember { mutableStateOf<Profile?>(null) }
    val profiles = remember {
        mutableStateOf<List<Profile>>(listOf(
            Profile(
                id = "default",
                name = "Default",
                avatar = "AV01",
                isKidsProfile = false,
                watchHistory = emptyList(),
                myList = emptyList()
            ),
            Profile(
                id = "kids",
                name = "Kids",
                avatar = "AV02",
                isKidsProfile = true,
                watchHistory = emptyList(),
                myList = emptyList()
            )
        ))
    }
    
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.md),
        verticalArrangement = Arrangement.SpacedBy(AyzaalSpacing.md),
        scrollState = scrollState
    ) {
        // Profile selection header
        ProfileSelectionHeader(
            currentProfile = currentProfile,
            profiles = profiles.value
        )
        
        // Divider
        Divider(
            thickness = AyzaalSpacing.xs,
            color = AyzaalColors.divider
        )
        
        // Profile management options
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
        ) {
            // Create new profile button
            OutlinedButton(
                onClick = { /* TODO: Create new profile */ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create new profile", color = AyzaalColors.accentRed)
            }
            
            // Manage profiles button
            Button(
                onClick = { /* TODO: Open profile management */ },
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = AyzaalColors.cardBackground
            ) {
                Text("Manage profiles", color = AyzaalColors.white)
            }
        }
        
        // Currently selected profile details
        if (currentProfile.value != null) {
            ProfileDetails(
                profile = currentProfile.value,
                onMediaSelected = onMediaSelected
            )
        }
    }
}

/**
 * Profile selection header showing avatar cards.
 */
@Composable
fun ProfileSelectionHeader(
    currentProfile: mutableStateOf<Profile?>,
    profiles: List<Profile>
) {
    Text(
        text = "Select Profile",
        style = AyzaalTypography.headlineLarge,
        color = AyzaalColors.white,
        modifier = Modifier.padding(AyzaalSpacing.md)
    )
    
    // Avatar selection grid
    FlowLayout(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = FlowLayout.SpaceEvenly
    ) {
        profiles.forEach { profile ->
            ProfileAvatarCard(
                profile = profile,
                isSelected = currentProfile.value?.id == profile.id,
                onSelect = { currentProfile.value = profile }
            )
        }
    }
}

/**
 * Profile avatar card showing avatar image and name.
 */
@Composable
fun ProfileAvatarCard(
    profile: Profile,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .width(AyzaalSpacing.xxl)
            .height(AyzaalSpacing.xxl)
            .background(if (isSelected) AyzaalColors.accentRed else AyzaalColors.cardBackground)
            .clipRounded(AyzaalSpacing.xl)
            .onHoverEnter { pressed = true }
            .onHoverExit { pressed = false }
            .onClick = onSelect
    ) {
        Text(
            profile.avatar,
            color = if (isSelected) AyzaalColors.black else AyzaalColors.white,
            style = AyzaalTypography.displayLarge,
            modifier = Modifier.fillMaxSize().align(Alignment.Center)
        )
    }
    
    // Profile name below avatar (on focus/click)
    Text(
        text = profile.name,
        style = AyzaalTypography.bodySmall,
        color = AyzaalColors.white,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .wrapContentWidth()
            .padding(AyzaalSpacing.xs)
    )
}

/**
 * Profile details showing watch history and My List for the selected profile.
 */
@Composable
fun ProfileDetails(
    profile: Profile,
    onMediaSelected: (UnifiedMedia) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalSpacing(AyzaalSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
    ) {
        // Watch history section
        LibrarySection(
            title = "Watch History",
            icon = Icons.Filled.History,
            items = profile.watchHistory,
            onMediaSelected = onMediaSelected,
            showRemove = false
        )
        
        // My List section
        LibrarySection(
            title = "My List",
            icon = Icons.Filled.Bookmark,
            items = profile.myList,
            onMediaSelected = onMediaSelected,
            showRemove = true
        )
        
        // Kids profile note (if applicable)
        if (profile.isKidsProfile) {
            Text(
                text = "Kids profile: Restricted content only",
                style = AyzaalTypography.bodySmall,
                color = AyzaalColors.accentRed,
                modifier = Modifier.padding(AyzaalSpacing.md)
            )
        }
    }
}

/** Profile data model. */
data class Profile(
    val id: String,
    val name: String,
    val avatar: String,
    val isKidsProfile: Boolean,
    val watchHistory: List<UnifiedMedia>,
    val myList: List<UnifiedMedia>
)