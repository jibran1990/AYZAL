package com.ayzal.ui.netflix

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.ui.netflix.components.*
import com.ayzal.ui.netflix.player.NetflixPlayer

/**
 * Netflix-Style Main Activity (Phone & TV)
 * Complete AYZAL application with Netflix-level UI
 */
@Composable
fun AyzalNetflixApp(
    isTablet: Boolean = false,
    currentRoute: String = "home",
    onRouteChange: (String) -> Unit = { },
    featuredMedia: UnifiedMedia? = null,
    catalogues: Map<String, List<UnifiedMedia>> = emptyMap(),
    onMediaClick: (UnifiedMedia) -> Unit = { },
    onPlay: () -> Unit = { },
    onMyList: (UnifiedMedia) -> Unit = { },
    modifier: Modifier = Modifier
) {
    val selectedTab by remember { mutableStateOf(0) }
    val selectedTvItem by remember { mutableStateOf("Home") }
    
    Column(
        modifier = modifier.fillMaxSize().background(Color.Black)
    ) {
        if (isTablet) {
            // TV Layout - Side Navigation
            NetflixTvHome(
                selectedItem = selectedTvItem,
                onItemClick = { selectedTvItem = it },
                featuredMedia = featuredMedia,
                catalogues = catalogues,
                onMediaClick = onMediaClick,
                onPlay = onPlay,
                onMyList = onMyList,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Phone Layout - Bottom Navigation
            NetflixPhoneHome(
                selectedTab = selectedTab,
                onTabClick = { selectedTab = it },
                featuredMedia = featuredMedia,
                catalogues = catalogues,
                onMediaClick = onMediaClick,
                onPlay = onPlay,
                onMyList = onMyList,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Netflix-Style Login Screen
 * Google Sign-In + Email/Password + Guest mode
 */
@Composable
fun NetflixLoginScreen(
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onGuestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(SpacingXL)
            .verticalArrangement(Arrangement.Center)
            .horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // AYZAL Logo
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(Red)
                .clipShape(ShapeCircle)
                .padding(bottom = SpacingXXL)
        ) {
            Text(
                text = "A",
                style = MaterialTheme.typography.h1.copy(
                    fontSize = 48.sp
                ),
                color = TextWhite,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        
        Text(
            text = "AYZAL",
            style = MaterialTheme.typography.h1.copy(
                fontSize = 48.sp
            ),
            color = TextWhite
        )
        
        Spacer(modifier = Modifier.height(SpacingXXL))
        
        // Google Sign-In Button
        Button(
            onClick = onGoogleSignIn,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black
            ),
            shape = ShapePill,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sign in with Google",
                    style = MaterialTheme.typography.button,
                    color = Color.Black
                )
            }
        }
        
        Spacer(modifier = Modifier.height(SpacingM))
        
        // Divider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Divider(color = Divider, thickness = 1.dp)
                .weight(1f)
            Text(
                text = "or",
                style = MaterialTheme.typography.caption,
                color = TextGray
            )
            Divider(color = Divider, thickness = 1.dp)
                .weight(1f)
        }
        
        Spacer(modifier = Modifier.height(SpacingM))
        
        // Email Sign-In Fields
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        
        TextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email", style = MaterialTheme.typography.body2, color = TextGray) },
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = CardDark,
                focusedContainerColor = CardLighter,
                unfocusedContainerColor = CardDark
            ),
            textStyle = MaterialTheme.typography.body1.copy(color = TextWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(CardDark)
                .clipShape(ShapePill)
        )
        
        Spacer(modifier = Modifier.height(SpacingM))
        
        TextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password", style = MaterialTheme.typography.body2, color = TextGray) },
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = CardDark,
                focusedContainerColor = CardLighter,
                unfocusedContainerColor = CardDark
            ),
            textStyle = MaterialTheme.typography.body1.copy(color = TextWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(CardDark)
                .clipShape(ShapePill)
        )
        
        Spacer(modifier = Modifier.height(SpacingM))
        
        // Sign In Button
        Button(
            onClick = { onEmailSignIn(email, password) },
            colors = ButtonDefaults.buttonColors(
                containerColor = Red,
                contentColor = TextWhite
            ),
            shape = ShapePill,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Text(
                text = "Sign In",
                style = MaterialTheme.typography.button,
                color = TextWhite
            )
        }
        
        Spacer(modifier = Modifier.height(SpacingL))
        
        // Guest Mode
        TextButton(
            onClick = onGuestSignIn,
            colors = ButtonDefaults.textButtonColors(
                containerColor = Color.Transparent,
                contentColor = TextGray
            )
        ) {
            Text(
                text = "Continue as Guest",
                style = MaterialTheme.typography.body2,
                color = TextGray
            )
        }
    }
}

/**
 * Netflix-Style Video Player Screen
 * Full-screen player with all Netflix controls
 */
@Composable
fun NetflixPlayerScreen(
    isPlaying: Boolean = true,
    currentPosition: Long = 0,
    totalDuration: Long = 3600000,
    onPlayPause: () -> Unit = { },
    onSeek: (Long) -> Unit = { },
    onNext: () -> Unit = { },
    onPrevious: () -> Unit = { },
    onBack: () -> Unit = { },
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().background(Color.Black)
    ) {
        NetflixVideoPlayer(
            isPlaying = isPlaying,
            currentPosition = currentPosition,
            totalDuration = totalDuration,
            onPlayPause = onPlayPause,
            onSeek = onSeek,
            onNext = onNext,
            onPrevious = onPrevious,
            onSubtitleClick = { },
            onAudioClick = { },
            onSettingsClick = { },
            onSourceClick = { },
            onSkipIntro = { },
            onSkipOutro = { },
            selectedSubtitle = "English",
            selectedAudio = "English (Original)",
            showSkipIntro = true,
            showSkipOutro = false,
            modifier = Modifier.fillMaxSize()
        )
    }
}