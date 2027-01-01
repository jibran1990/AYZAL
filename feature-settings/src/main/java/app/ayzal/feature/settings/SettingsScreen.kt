package app.ayzal.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.database.AppSettings
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.ui.components.AyzalChip
import app.ayzal.ui.components.AyzalLogo
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.theme.AyzalColors
import kotlinx.coroutines.launch

/** Display names for the BCP-47 language codes supported by the subtitle/audio pickers. */
object LanguageOptions {
    val all: List<Pair<String, String>> = listOf(
        "en" to "English",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "it" to "Italian",
        "pt" to "Portuguese",
        "ar" to "Arabic",
        "hi" to "Hindi",
        "ur" to "Urdu",
        "tr" to "Turkish",
        "ru" to "Russian",
        "id" to "Indonesian",
        "ja" to "Japanese",
        "ko" to "Korean",
        "zh" to "Chinese",
    )

    fun label(code: String): String {
        if (code.isBlank()) return "Auto"
        return all.firstOrNull { it.first.equals(code, true) }?.second ?: code
    }
}

internal val QualityOptions = listOf(
    "auto" to "Auto",
    "2160p" to "4K",
    "1080p" to "1080p",
    "720p" to "720p",
    "480p" to "480p",
)

/** Creates the shared settings UI. Every control maps to a real behaviour in the app. */
@Composable
fun SettingsScreen(
    container: AyzalContainer,
    profileId: Long,
    onOpenProviders: () -> Unit,
    onOpenProfiles: () -> Unit,
    appVersion: String = "0.1.0",
) {
    val scope = rememberCoroutineScope()
    val settings by container.settingsStore.settings.collectAsState(initial = AppSettings())
    var message by remember { mutableStateOf<String?>(null) }

    fun update(transform: (AppSettings) -> AppSettings) {
        scope.launch { container.settingsStore.update(transform) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(AyzalColors.Black),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        item(key = "title") {
            Text(
                text = "Settings",
                color = AyzalColors.White,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            )
        }
        item(key = "providers") {
            SettingsActionCard(
                title = "Providers",
                subtitle = "Nuvio add-ons, Stremio add-ons and CloudStream extensions",
                onClick = onOpenProviders,
            )
        }
        item(key = "profiles") {
            SettingsActionCard(
                title = "Profiles & parental controls",
                subtitle = "Switch profiles, add a kids profile or set a PIN",
                onClick = onOpenProfiles,
            )
        }

        item(key = "playback-header") { SettingsHeader("Playback") }
        item(key = "autoplay-next") {
            SettingsSwitchRow(
                title = "Auto-play next episode",
                subtitle = "Start the next episode when one finishes",
                checked = settings.autoPlayNext,
                onCheckedChange = { value -> update { it.copy(autoPlayNext = value) } },
            )
        }
        item(key = "quality") {
            SettingsChipSection(
                title = "Preferred quality",
                subtitle = "Used when ranking sources from every provider",
                options = QualityOptions,
                selected = settings.preferredQuality,
                onSelect = { value -> update { it.copy(preferredQuality = value) } },
            )
        }
        item(key = "subs") {
            SettingsChipSection(
                title = "Subtitle language",
                subtitle = "Tracks in this language are preferred automatically",
                options = listOf("off" to "Off") + LanguageOptions.all,
                selected = settings.defaultSubtitleLang,
                onSelect = { value -> update { it.copy(defaultSubtitleLang = value) } },
            )
        }
        item(key = "audio") {
            SettingsChipSection(
                title = "Audio language",
                subtitle = "Preferred audio track when a source has several",
                options = listOf("" to "Auto") + LanguageOptions.all,
                selected = settings.defaultAudioLang,
                onSelect = { value -> update { it.copy(defaultAudioLang = value) } },
            )
        }

        item(key = "home-header") { SettingsHeader("Home screen") }
        item(key = "hero-rotation") {
            SettingsSwitchRow(
                title = "Rotate featured titles",
                subtitle = "Automatically cycle the hero banner on Home",
                checked = settings.heroRotation,
                onCheckedChange = { value -> update { it.copy(heroRotation = value) } },
            )
        }

        item(key = "data-header") { SettingsHeader("Data on this device") }
        item(key = "clear-history") {
            SettingsActionRow(
                title = "Clear watch history",
                subtitle = "Removes history for the active profile. My List and Continue Watching are kept.",
                actionLabel = "Clear",
                onClick = {
                    scope.launch {
                        runCatching {
                            container.progressRepository.clearHistory(profileId)
                            container.searchHistoryRepository.clear(profileId)
                        }.onSuccess { message = "Watch history and recent searches cleared for this profile." }
                            .onFailure { message = "Could not clear history: ${it.message}" }
                    }
                },
            )
        }
        item(key = "data-message") {
            if (!message.isNullOrBlank()) {
                Text(
                    text = message.orEmpty(),
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }

        item(key = "about-header") { SettingsHeader("About") }
        item(key = "about") {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AyzalColors.Surface)
                    .border(1.dp, AyzalColors.Line, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AyzalLogo(markSize = 30.dp, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("AYZAL v$appVersion", color = AyzalColors.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("One player. Every source.", color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "AYZAL unifies Nuvio add-ons, Stremio add-ons and CloudStream extensions in a single " +
                        "provider manager, catalogue and Media3 player. AYZAL does not host, bundle or provide any " +
                        "media itself: everything you watch comes from providers and sources you choose to install.",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "License: GNU General Public License v3.0 (GPL-3.0). AYZAL links the CloudStream " +
                        "library, which is also GPL-3.0. Source code is available in the public AYZAL repository; " +
                        "third-party components are credited in NOTICE.md.",
                    color = AyzalColors.Dim,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
internal fun SettingsHeader(text: String) {
    Text(
        text = text,
        color = AyzalColors.White,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsActionCard(title: String, subtitle: String, onClick: () -> Unit) {
    FocusableScale(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(12.dp),
    ) { _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AyzalColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, AyzalColors.Line, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = AyzalColors.Muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AyzalColors.Muted)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AyzalColors.Surface)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AyzalColors.White,
                checkedTrackColor = AyzalColors.Red,
                uncheckedThumbColor = AyzalColors.Muted,
                uncheckedTrackColor = AyzalColors.Line,
            ),
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AyzalColors.Surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.width(10.dp))
        TextButton(onClick = onClick) {
            Text(actionLabel, color = AyzalColors.Red, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingsChipSection(
    title: String,
    subtitle: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(options, key = { it.first.ifBlank { "__auto" } }) { (value, label) ->
                AyzalChip(
                    text = label,
                    selected = selected.equals(value, ignoreCase = true) || (value.isBlank() && selected.isBlank()),
                    onClick = { onSelect(value) },
                )
            }
        }
    }
}
