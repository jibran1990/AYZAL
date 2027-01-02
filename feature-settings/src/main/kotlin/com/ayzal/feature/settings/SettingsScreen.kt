package com.ayzal.feature.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalTypography
import com.ayzal.ui.theme.AyzaalSpacing

/**
 * Settings feature implementing all settings sections as specified in the AYZAL requirements.
 * 
 * Sections:
 * - GENERAL: Appearance, Language, Home screen, Animation settings
 * - PROVIDERS: Nuvio add-ons, Stremio add-ons, Cloudstream repositories, Updates, Diagnostics
 * - PLAYBACK: Player settings, Default subtitles, Default audio language, Playback quality, Auto-play, Skip intro/outro
 * - STORAGE: Cache management, Clear cache, Storage usage
 * - SYSTEM: Memory usage, App version, Database size, Provider stats, Error logs, Config import/export
 */
@Composable
fun SettingsScreen(
    onNavigate: (NavigationDestination) -> Unit
) {
    val currentSection = remember { mutableStateOf("general") }
    
    // Navigation tabs for settings sections
    TabRow(
        modifier = Modifier.fillMaxWidth(),
        selectionIndex = when (currentSection.value) {
            "general" -> 0
            "providers" -> 1
            "playback" -> 2
            "storage" -> 3
            "system" -> 4
            else -> 0
        }
    ) {
        SettingsTabItem(
            icon = Icons.Filled.Settings,
            label = "General",
            selected = currentSection.value == "general",
            onClick = { currentSection.value = "general" }
        )
        SettingsTabItem(
            icon = Icons.Filled.Group,
            label = "Providers",
            selected = currentSection.value == "providers",
            onClick = { currentSection.value = "providers" }
        )
        SettingsTabItem(
            icon = Icons.Filled.Audio,
            label = "Playback",
            selected = currentSection.value == "playback",
            onClick = { currentSection.value = "playback" }
        )
        SettingsTabItem(
            icon = Icons.Filled.Storage,
            label = "Storage",
            selected = currentSection.value == "storage",
            onClick = { currentSection.value = "storage" }
        )
        SettingsTabItem(
            icon = Icons.Filled.Computer,
            label = "System",
            selected = currentSection.value == "system",
            onClick = { currentSection.value = "system" }
        )
    }
    
    // Content area based on selected section
    MaterialTheme {
        when (currentSection.value) {
            "general" -> GeneralSettingsSection(onNavigate)
            "providers" -> ProviderSettingsSection(onNavigate)
            "playback" -> PlaybackSettingsSection(onNavigate)
            "storage" -> StorageSettingsSection(onNavigate)
            "system" -> SystemSettingsSection(onNavigate)
            else -> GeneralSettingsSection(onNavigate)
        }
    }
}

/**
 * Settings tab item for the tab row.
 */
@Composable
fun SettingsTabItem(
    icon: androidx.compose.ui.graphics.VectorIcon,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(1f / 5),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            tint = if (selected) AyzaalColors.accentRed else AyzaalColors.mutedText,
            modifier = Modifier.size(AyzaalSpacing.xl)
        )
        Text(
            text = label,
            style = AyzaalTypography.caption,
            color = if (selected) AyzaalColors.white else AyzaalColors.secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * General settings section with appearance, language, home screen, animation options.
 */
@Composable
fun GeneralSettingsSection(onNavigate: (NavigationDestination) -> Unit) {
    val currentTheme = remember { mutableStateOf("ayzaal") }
    val language = remember { mutableStateOf("en") }
    
    ScrollableContent {
        SectionTitle(title = "Appearance")
        
        // Theme selector
        ThemeSelector(
            currentTheme = currentTheme,
            onSelect = { currentTheme.value = it }
        )
        
        SectionTitle(title = "Language")
        
        // Language selector
        LanguageSelector(
            currentLanguage = language,
            onSelect = { language.value = it }
        )
        
        SectionTitle(title = "Home Screen")
        
        // Home screen customization
        HomeScreenCustomization()
        
        SectionTitle(title = "Animation Settings")
        
        // Animation toggles
        AnimationToggle(
            title = "Transition animations",
            isOn = true,
            onToggle = { /* TODO */ }
        )
        
        AnimationToggle(
            title = "Card hover effects",
            isOn = true,
            onToggle = { /* TODO */ }
        )
        
        AnimationToggle(
            title = "Skeleton loading animations",
            isOn = true,
            onToggle = { /* TODO */ }
        )
    }
}

/**
 * Provider settings section with Nuvio, Stremio, Cloudstream options.
 */
@Composable
fun ProviderSettingsSection(onNavigate: (NavigationDestination) -> Unit) {
    ScrollableContent {
        SectionTitle(title = "Nuvio Add-ons")
        
        // Nuvio add-on management
        NuvioAddonManagement()
        
        SectionTitle(title = "Stremio Add-ons")
        
        // Stremio add-on management
        StremioAddonManagement()
        
        SectionTitle(title = "Cloudstream Repositories")
        
        // Cloudstream extension management
        CloudstreamRepositoryManagement()
        
        SectionTitle(title = "Updates")
        
        // Provider update checks
        ProviderUpdateChecks()
        
        SectionTitle(title = "Provider Diagnostics")
        
        // Provider health checks
        ProviderDiagnostics()
    }
}

/**
 * Playback settings section with player settings, subtitle/audio preferences, quality options.
 */
@Composable
fun PlaybackSettingsSection(onNavigate: (NavigationDestination) -> Unit) {
    val defaultSubtitleLang = remember { mutableStateOf("en") }
    val defaultAudioLang = remember { mutableStateOf("en") }
    val playbackQuality = remember { mutableStateOf("HD") }
    val autoPlayNext = remember { mutableStateOf(true) }
    val skipIntro = remember { mutableStateOf(true) }
    val skipOutro = remember { mutableStateOf(true) }
    
    ScrollableContent {
        SectionTitle(title = "Player Settings")
        
        // Default subtitle language
        LanguagePreference(
            label = "Default subtitles",
            currentLanguage = defaultSubtitleLang,
            onSelect = { defaultSubtitleLang.value = it }
        )
        
        // Default audio language
        LanguagePreference(
            label = "Default audio language",
            currentLanguage = defaultAudioLang,
            onSelect = { defaultAudioLang.value = it }
        )
        
        // Playback quality selector
        QualitySelector(
            currentQuality = playbackQuality,
            onSelect = { playbackQuality.value = it }
        )
        
        // Auto-play next episode
        ToggleSwitch(
            title = "Auto-play next episode",
            isOn = autoPlayNext.value,
            onToggle = { autoPlayNext.value = !autoPlayNext.value }
        )
        
        // Skip intro
        ToggleSwitch(
            title = "Skip intro",
            isOn = skipIntro.value,
            onToggle = { skipIntro.value = !skipIntro.value }
        )
        
        // Skip outro
        ToggleSwitch(
            title = "Skip outro",
            isOn = skipOutro.value,
            onToggle = { skipOutro.value = !skipOutro.value }
        )
        
        SectionTitle(title = "Trailer Preview")
        
        TrailerSettingsScreen(
            preferences = trailerPreferences.value,
            onPreferencesChange = { trailerPreferences.value = it }
        )
    }
}

/**
 * Trailer settings state.
 */
var trailerPreferences by remember {
    mutableStateOf(
        com.ayzal.trailer.model.TrailerPreferences(
            isEnabled = true,
            autoSound = true,
            previewStartDelaySeconds = 3,
            preferredQuality = com.ayzal.trailer.model.TrailerQuality.FULL_HD_1080P,
            trailerLanguage = "auto",
            dataSaver = false
        )
    )
}

/**
 * Storage settings section with cache management and storage usage.
 */
@Composable
fun StorageSettingsSection(onNavigate: (NavigationDestination) -> Unit) {
    val cacheSize = remember { mutableStateOf("120 MB") }
    val storageUsed = remember { mutableStateOf("450 MB") }
    
    ScrollableContent {
        SectionTitle(title = "Cache Management")
        
        // Cache size display
        CacheInfo(
            cacheSize = cacheSize,
            storageUsed = storageUsed
        )
        
        // Clear cache button
        Button(
            onClick = { /* TODO: Clear cache */ },
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = AyzaalColors.error
        ) {
            Text("Clear cache", color = AyzaalColors.white)
        }
        
        SectionTitle(title = "Storage Usage")
        
        // Storage used display
        CacheInfo(
            cacheSize = "200 MB",
            storageUsed = "1.2 GB"
        )
    }
}

/**
 * System settings section with memory usage, app version, database stats, and logs.
 */
@Composable
fun SystemSettingsSection(onNavigate: (NavigationDestination) -> Unit) {
    val appVersion = remember { mutableStateOf("1.0.0") }
    val memoryUsage = remember { mutableStateOf("45%") }
    val databaseSize = remember { mutableStateOf("250 MB") }
    
    ScrollableContent {
        SectionTitle(title = "Memory Usage")
        
        // Memory usage display
        SettingRow(
            title = "Memory usage",
            subtitle = memoryUsage.value,
            onClick = { /* TODO: Show detailed memory info */ }
        )
        
        // App version
        SettingRow(
            title = "App version",
            subtitle = appVersion.value,
            onClick = { /* TODO: Show version details */ }
        )
        
        // Database size
        SettingRow(
            title = "Database size",
            subtitle = databaseSize.value,
            onClick = { /* TODO: Show database details */ }
        )
        
        SectionTitle(title = "Playback Statistics")
        
        // Playback startup statistics
        SettingRow(
            title = "Playback startup time",
            subtitle = "2.3s",
            onClick = { /* TODO: Show detailed stats */ }
        )
        
        // Error logs summary
        SettingRow(
            title = "Error logs",
            subtitle = "0 errors last 24h",
            onClick = { /* TODO: Show error logs */ }
        )
        
        SectionTitle(title = "Configuration")
        
        // Export configuration
        Button(
            onClick = { /* TODO: Export configuration */ },
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = AyzaalColors.cardBackground
        ) {
            Text("Export configuration", color = AyzaalColors.secondaryText)
        }
        
        // Import configuration
        Button(
            onClick = { /* TODO: Import configuration */ },
            modifier = Modifier.fillMaxWidth(),
            contentDescription = "Import configuration"
        ) {
            Text("Import configuration", color = AyzaalColors.secondaryText)
        }
    }
}

/**
 * Scrollable content wrapper with consistent padding.
 */
@Composable
fun ScrollableContent(content: @Composable () -> Unit) {
    ScrollableColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AyzaalSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(AyzaalSpacing.md)
    ) {
        content()
    }
}

/**
 * Section title decorator.
 */
@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = AyzaalTypography.headlineSmall,
        color = AyzaalColors.white,
        modifier = Modifier
            .fillMaxWidth()
            .padding(AyzaalSpacing.md, AyzaalSpacing.xs, AyzaalSpacing.xs, AyzaalSpacing.xs)
    )
}

/**
 * Setting row with title and subtitle.
 */
@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit = { }
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(AyzaalSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = AyzaalTypography.bodySmall,
            color = AyzaalColors.white,
            maxLines = 1
        )
        
        Spacer(modifier = Modifier.width(AyzaalSpacing.xxl))
        
        Text(
            text = subtitle,
            style = AyzaalTypography.bodySmall,
            color = AyzaalColors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        
        Icon(
            Icons.Filled.ArrowRight,
            tint = AyzaalColors.mutedText,
            contentDescription = "Navigate",
            modifier = Modifier.size(AyzaalSpacing.xs)
        )
    }
}

/**
 * Theme selector component.
 */
@Composable
fun ThemeSelector(
    currentTheme: mutableStateOf<String>,
    onSelect: (String) -> Unit
) {
    // Available themes
    val themes = listOf(
        ("AYZAL", "ayzaal"),
        ("Dark", "dark"),
        ("Cinematic", "cinematic")
    )
    
    FlowLayout(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = FlowLayout.SpaceEvenly
    ) {
        themes.forEach { (displayName, themeKey) ->
            Button(
                onClick = { onSelect(themeKey) },
                modifier = Modifier.width(AyzaalSpacing.xxl),
                backgroundColor = if (currentTheme.value == themeKey) {
                    AyzaalColors.accentRed
                } else {
                    AyzaalColors.cardBackground
                },
                contentDescription = displayName
            ) {
                Text(
                    displayName,
                    color = if (currentTheme.value == themeKey) AyzaalColors.black else AyzaalColors.white,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Language preference selector.
 */
@Composable
fun LanguagePreference(
    label: String,
    currentLanguage: mutableStateOf<String>,
    onSelect: (String) -> Unit
) {
    val languages = listOf("English", "Español", "Français", "Deutsch", "한국어", "中文")
    
    FlowLayout(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = FlowLayout.SpaceEvenly
    ) {
        languages.forEach { language ->
            Button(
                onClick = { onSelect(language) },
                modifier = Modifier.width(AyzaalSpacing.xl),
                backgroundColor = AyzaalColors.cardBackground,
                contentDescription = language
            ) {
                Text(
                    language,
                    color = if (currentLanguage.value == language) AyzaalColors.accentRed else AyzaalColors.white,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Quality selector component.
 */
@Composable
fun QualitySelector(
    currentQuality: mutableStateOf<String>,
    onSelect: (String) -> Unit
) {
    val qualities = listOf("Poor", "Fair", "Good", "HD", "FULL_HD", "UHD")
    
    FlowLayout(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = FlowLayout.SpaceEvenly
    ) {
        qualities.forEach { quality ->
            Button(
                onClick = { onSelect(quality) },
                modifier = Modifier.width(AyzaalSpacing.xl),
                backgroundColor = if (currentQuality.value == quality) {
                    AyzaalColors.accentRed
                } else {
                    AyzaalColors.cardBackground
                },
                contentDescription = quality
            ) {
                Text(
                    quality,
                    color = if (currentQuality.value == quality) AyzaalColors.black else AyzaalColors.white,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Toggle switch component.
 */
@Composable
fun ToggleSwitch(
    title: String,
    isOn: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = AyzaalTypography.bodySmall,
            color = AyzaalColors.white,
            modifier = Modifier.weight(1f)
        )
        
        Box(
            modifier = Modifier
                .size(AyzaalSpacing.xl, AyzaalSpacing.sm)
                .background(if (isOn) AyzaalColors.accentRed else AyzaalColors.secondaryBlack)
                .clipRounded(AyzaalSpacing.xs)
        )
    }
}

/**
 * Cache info display.
 */
@Composable
fun CacheInfo(cacheSize: String, storageUsed: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = cacheSize,
            style = AyzaalTypography.bodySmall,
            color = AyzaalColors.white
        )
        Text(
            text = storageUsed,
            style = AyzaalTypography.caption,
            color = AyzaalColors.secondaryText
        )
    }
}