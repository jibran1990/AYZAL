package app.ayzal

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.database.ProfileEntity
import app.ayzal.feature.details.DetailsScreen
import app.ayzal.feature.home.HomeScreen
import app.ayzal.feature.library.LibraryScreen
import app.ayzal.feature.player.PlayerScreen
import app.ayzal.feature.profiles.ProfilesScreen
import app.ayzal.feature.search.SearchScreen
import app.ayzal.feature.settings.ProvidersScreen
import app.ayzal.feature.settings.SettingsScreen
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.ui.components.AvatarBadge
import app.ayzal.ui.components.AyzalLogo
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.theme.AyzalColors

private object Routes {
    const val HOME = "home"
    const val SEARCH_PATTERN = "search?query={query}"
    const val SEARCH = "search"
    const val DETAILS_PATTERN = "details?providerId={providerId}&mediaId={mediaId}&type={type}&title={title}&poster={poster}&year={year}&autoplay={autoplay}"
    const val PLAYER = "player"
    const val LIBRARY = "library"
    const val PROFILES = "profiles"
    const val SETTINGS = "settings"
    const val PROVIDERS = "providers"
}

private data class NavItem(
    val route: String,
    val routePattern: String,
    val label: String,
    val icon: ImageVector,
)

private val NAV_ITEMS = listOf(
    NavItem(Routes.HOME, Routes.HOME, "Home", Icons.Filled.Home),
    NavItem(Routes.SEARCH, Routes.SEARCH_PATTERN, "Search", Icons.Filled.Search),
    NavItem(Routes.LIBRARY, Routes.LIBRARY, "My List", Icons.Filled.Bookmark),
    NavItem(Routes.SETTINGS, Routes.SETTINGS, "Settings", Icons.Filled.Settings),
)

/** Builds the details route for any unified media item. */
private fun detailsRoute(media: UnifiedMedia, autoPlay: Boolean = false): String = buildString {
    append("details?providerId=").append(Uri.encode(media.providerId))
    append("&mediaId=").append(Uri.encode(media.id))
    append("&type=").append(Uri.encode(media.mediaType.key))
    append("&title=").append(Uri.encode(media.title))
    append("&poster=").append(Uri.encode(media.poster.orEmpty()))
    append("&year=").append(media.releaseYear ?: 0)
    append("&autoplay=").append(autoPlay)
}

@Composable
fun AyzalApp(container: AyzalContainer, isTv: Boolean = false) {
    val navController = rememberNavController()
    var profileId by remember { mutableStateOf(0L) }
    var profile by remember { mutableStateOf<ProfileEntity?>(null) }

    LaunchedEffect(Unit) {
        container.bootstrap()
        val stored = runCatching { container.settingsStore.current().activeProfileId }.getOrDefault(0L)
        val existing = if (stored > 0) runCatching { container.profileRepository.get(stored) }.getOrNull() else null
        val active = existing ?: container.profileRepository.ensureDefault()
        if (active.id != stored) {
            runCatching { container.settingsStore.update { it.copy(activeProfileId = active.id) } }
        }
        profileId = active.id
        profile = active
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = NAV_ITEMS.any { it.routePattern == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDetails(media: UnifiedMedia, autoPlay: Boolean = false) {
        navController.navigate(detailsRoute(media, autoPlay))
    }

    Scaffold(
        containerColor = AyzalColors.Black,
        contentWindowInsets = if (isTopLevel) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isTv && isTopLevel) {
                PhoneBottomBar(currentRoute = currentRoute, onSelect = { navigateTopLevel(it) })
            }
        },
        topBar = {
            if (isTv && isTopLevel) {
                TvTopBar(
                    currentRoute = currentRoute,
                    profile = profile,
                    onSelect = { navigateTopLevel(it) },
                    onProfiles = { navController.navigate(Routes.PROFILES) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    container = container,
                    profileId = profileId,
                    onOpenMedia = { openDetails(it) },
                    onPlay = { openDetails(it, autoPlay = true) },
                    onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                    onOpenProviders = { navController.navigate(Routes.PROVIDERS) },
                    onOpenProfiles = { navController.navigate(Routes.PROFILES) },
                )
            }
            composable(
                route = Routes.SEARCH_PATTERN,
                arguments = listOf(navArgument("query") { type = NavType.StringType; defaultValue = "" }),
            ) { entry ->
                val initialQuery = entry.arguments?.getString("query").orEmpty()
                SearchScreen(
                    container = container,
                    profileId = profileId,
                    initialQuery = initialQuery,
                    onOpenMedia = { openDetails(it) },
                )
            }
            composable(
                route = Routes.DETAILS_PATTERN,
                arguments = listOf(
                    navArgument("providerId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("mediaId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("type") { type = NavType.StringType; defaultValue = "movie" },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    navArgument("poster") { type = NavType.StringType; defaultValue = "" },
                    navArgument("year") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("autoplay") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                val args = entry.arguments
                DetailsScreen(
                    container = container,
                    profileId = profileId,
                    providerId = args?.getString("providerId").orEmpty(),
                    mediaId = args?.getString("mediaId").orEmpty(),
                    typeKey = args?.getString("type").orEmpty(),
                    title = args?.getString("title").orEmpty(),
                    poster = args?.getString("poster")?.takeIf { it.isNotBlank() },
                    year = args?.getInt("year")?.takeIf { it > 0 },
                    autoPlay = args?.getBoolean("autoplay") ?: false,
                    onBack = { navController.popBackStack() },
                    onPlayRequest = { navController.navigate(Routes.PLAYER) },
                    onOpenMedia = { openDetails(it) },
                )
            }
            composable(Routes.PLAYER) {
                PlayerScreen(
                    container = container,
                    profileId = profileId,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        }
                    },
                    onOpenDetails = { media -> openDetails(media) },
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    container = container,
                    profileId = profileId,
                    onOpenMedia = { openDetails(it) },
                    onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                    onOpenSearch = { navigateTopLevel(Routes.SEARCH) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    container = container,
                    profileId = profileId,
                    onOpenProviders = { navController.navigate(Routes.PROVIDERS) },
                    onOpenProfiles = { navController.navigate(Routes.PROFILES) },
                    appVersion = BuildConfig.VERSION_NAME,
                )
            }
            composable(Routes.PROVIDERS) {
                ProvidersScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.PROFILES) {
                ProfilesScreen(
                    container = container,
                    activeProfileId = profileId,
                    onProfileSelected = { selected ->
                        profileId = selected
                        profile = null
                        // Reload the profile header and return to Home when a profile is switched.
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                        }
                    },
                    onBack = { if (!navController.popBackStack()) navigateTopLevel(Routes.HOME) },
                )
            }
        }
    }

    // Keep the header avatar in sync when the active profile is edited.
    LaunchedEffect(profileId, currentRoute) {
        if (profileId > 0) {
            profile = runCatching { container.profileRepository.get(profileId) }.getOrNull()
        }
    }
}

@Composable
private fun PhoneBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    NavigationBar(containerColor = AyzalColors.Surface, tonalElevation = 0.dp) {
        NAV_ITEMS.forEach { item ->
            val selected = currentRoute == item.routePattern
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AyzalColors.White,
                    selectedTextColor = AyzalColors.White,
                    indicatorColor = AyzalColors.Red,
                    unselectedIconColor = AyzalColors.Dim,
                    unselectedTextColor = AyzalColors.Dim,
                ),
            )
        }
    }
}

@Composable
private fun TvTopBar(
    currentRoute: String?,
    profile: ProfileEntity?,
    onSelect: (String) -> Unit,
    onProfiles: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AyzalColors.Surface)
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AyzalLogo(markSize = 30.dp, fontSize = 20.sp)
        Spacer(Modifier.width(18.dp))
        NAV_ITEMS.forEach { item ->
            val selected = currentRoute == item.routePattern
            FocusableScale(
                onClick = { onSelect(item.route) },
                shape = RoundedCornerShape(8.dp),
            ) { focused ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                selected -> AyzalColors.Red
                                focused -> AyzalColors.Card
                                else -> Color.Transparent
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) AyzalColors.White else AyzalColors.Muted,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        color = if (selected) AyzalColors.White else AyzalColors.Muted,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        FocusableScale(onClick = onProfiles, shape = CircleShape) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = profile?.name ?: "Profile",
                    color = AyzalColors.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(end = 8.dp),
                )
                AvatarBadge(
                    name = profile?.name ?: "?",
                    avatar = profile?.avatar ?: "ayzal",
                    size = 34.dp,
                )
            }
        }
    }
}
