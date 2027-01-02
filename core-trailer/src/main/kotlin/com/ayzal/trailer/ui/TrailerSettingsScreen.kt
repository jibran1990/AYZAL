package com.ayzal.trailer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayzal.trailer.model.TrailerPreferences
import com.ayzal.trailer.model.TrailerQuality

/**
 * Trailer settings UI component.
 * 
 * Provides settings for:
 * - Auto Trailer Preview: ON/OFF
 * - Auto Trailer Sound: ON/OFF
 * - Preview Start Delay: 2, 3, 5, or 8 seconds
 * - Preferred Quality: Auto / 1080p / 720p
 * - Trailer Language: Auto / Original / Preferred Language
 * - Preview Data Saver: ON/OFF
 */
@Composable
fun TrailerSettingsScreen(
    preferences: TrailerPreferences,
    onPreferencesChange: (TrailerPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewEnabled by remember { mutableStateOf(preferences.isEnabled) }
    var soundEnabled by remember { mutableStateOf(preferences.autoSound) }
    var delaySeconds by remember { mutableStateOf(preferences.previewStartDelaySeconds) }
    var quality by remember { mutableStateOf(preferences.preferredQuality) }
    var dataSaver by remember { mutableStateOf(preferences.dataSaver) }
    var trailerLanguage by remember { mutableStateOf(preferences.trailerLanguage) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Trailer Preview Settings",
            style = MaterialTheme.typography.h2,
            color = androidx.compose.ui.graphics.Color.White
        )
        Spacer(modifier = Modifier.height(24.dp))

        // Auto Trailer Preview toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Auto Trailer Preview",
                style = MaterialTheme.typography.body1,
                color = androidx.compose.ui.graphics.Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Switch(
                checked = previewEnabled,
                onCheckedChange = { previewEnabled = it; onPreferencesChange(preferences.copy(isEnabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedColor = androidx.compose.ui.graphics.Color(0xFFE50914),
                    uncheckedColor = androidx.compose.ui.graphics.Color(0xFFB3B3B3)
                )
            )
        }

        Divider(color = androidx.compose.ui.graphics.Color(0xFF333333), thickness = 1.dp)

        // Auto Trailer Sound toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Auto Trailer Sound",
                style = MaterialTheme.typography.body1,
                color = androidx.compose.ui.graphics.Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Switch(
                checked = soundEnabled,
                onCheckedChange = { soundEnabled = it; onPreferencesChange(preferences.copy(autoSound = it)) },
                colors = SwitchDefaults.colors(
                    checkedColor = androidx.compose.ui.graphics.Color(0xFFE50914),
                    uncheckedColor = androidx.compose.ui.graphics.Color(0xFFB3B3B3)
                )
            )
        }

        Divider(color = androidx.compose.ui.graphics.Color(0xFF333333), thickness = 1.dp)

        // Preview Start Delay selection
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Preview Start Delay",
                style = MaterialTheme.typography.body2,
                color = androidx.compose.ui.graphics.Color(0xFFB3B3B3)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalArrangement(androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp))
            ) {
                listOf(2, 3, 5, 8).forEach { seconds ->
                    val isSelected = delaySeconds == seconds
                    Button(
                        onClick = { delaySeconds = seconds; onPreferencesChange(preferences.copy(previewStartDelaySeconds = seconds)) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) androidx.compose.ui.graphics.Color(0xFFE50914) else androidx.compose.ui.graphics.Color(0xFF181818),
                            contentColor = if (isSelected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${seconds}s",
                            style = MaterialTheme.typography.body2,
                            color = if (isSelected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }
        }

        Divider(color = androidx.compose.ui.graphics.Color(0xFF333333), thickness = 1.dp)

        // Preferred Quality selection
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Preferred Quality",
                style = MaterialTheme.typography.body2,
                color = androidx.compose.ui.graphics.Color(0xFFB3B3B3)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalArrangement(androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp))
            ) {
                listOf(
                    TrailerQuality.FULL_HD_1080P to "1080p",
                    TrailerQuality.HD_720P to "720p",
                    TrailerQuality.UNKNOWN to "Auto"
                ).forEach { (quality, label) ->
                    val isSelected = quality == quality
                    Button(
                        onClick = { quality = quality; onPreferencesChange(preferences.copy(preferredQuality = quality)) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) androidx.compose.ui.graphics.Color(0xFFE50914) else androidx.compose.ui.graphics.Color(0xFF181818),
                            contentColor = if (isSelected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.body2,
                            color = if (isSelected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }
        }

        Divider(color = androidx.compose.ui.graphics.Color(0xFF333333), thickness = 1.dp)

        // Trailer Language selection
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Trailer Language",
                style = MaterialTheme.typography.body2,
                color = androidx.compose.ui.graphics.Color(0xFFB3B3B3)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalArrangement(androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp))
            ) {
                listOf("auto" to "Auto", "original" to "Original", "en" to "English", "hi" to "Hindi").forEach { (lang, label) ->
                    val isSelected = trailerLanguage == lang
                    Button(
                        onClick = { trailerLanguage = lang; onPreferencesChange(preferences.copy(trailerLanguage = lang)) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) androidx.compose.ui.graphics.Color(0xFFE50914) else androidx.compose.ui.graphics.Color(0xFF181818),
                            contentColor = if (isSelected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.body2,
                            color = if (isSelected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }
        }

        Divider(color = androidx.compose.ui.graphics.Color(0xFF333333), thickness = 1.dp)

        // Preview Data Saver toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Preview Data Saver",
                style = MaterialTheme.typography.body1,
                color = androidx.compose.ui.graphics.Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Switch(
                checked = dataSaver,
                onCheckedChange = { dataSaver = it; onPreferencesChange(preferences.copy(dataSaver = it)) },
                colors = SwitchDefaults.colors(
                    checkedColor = androidx.compose.ui.graphics.Color(0xFFE50914),
                    uncheckedColor = androidx.compose.ui.graphics.Color(0xFFB3B3B3)
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Info text
        Text(
            text = "Trailer previews play automatically when you highlight a title on the home screen or detail page. Previews stop when you select a different title or start playback.",
            style = MaterialTheme.typography.body2,
            color = androidx.compose.ui.graphics.Color(0xFF808080),
            maxLines = 3
        )
    }
}