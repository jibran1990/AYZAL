package app.ayzal.feature.profiles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ayzal.database.ProfileEntity
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.ui.components.AvatarBadge
import app.ayzal.ui.components.Avatars
import app.ayzal.ui.components.AyzalTextField
import app.ayzal.ui.components.AyzalTopBar
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.components.LoadingView
import app.ayzal.ui.components.PrimaryButton
import app.ayzal.ui.theme.AyzalColors
import kotlinx.coroutines.launch

/**
 * Profile chooser and manager: multiple profiles per device, kids flag, optional PIN lock,
 * PIN-protected switching, avatar selection. Library, progress, history and searches are
 * stored per profile.
 */
@Composable
fun ProfilesScreen(
    container: AyzalContainer,
    activeProfileId: Long,
    onProfileSelected: (Long) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf<List<ProfileEntity>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var addDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    var pinTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        launch { container.profileRepository.observeAll().collect { profiles = it } }
    }

    fun choose(profile: ProfileEntity) {
        if (profile.pinHash != null) {
            pinInput = ""
            pinError = null
            pinTarget = profile
            return
        }
        scope.launch {
            container.settingsStore.update { it.copy(activeProfileId = profile.id) }
            onProfileSelected(profile.id)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        AyzalTopBar(
            title = "Who's watching?",
            subtitle = "Profiles keep lists, progress and history separate",
            onBack = onBack,
            modifier = Modifier.statusBarsPadding(),
        )
        if (!message.isNullOrBlank()) {
            Text(
                text = message.orEmpty(),
                color = AyzalColors.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AyzalColors.Card)
                    .padding(10.dp),
            )
        }
        val list = profiles
        if (list == null) {
            LoadingView(message = "Loading profiles…")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list, key = { it.id }) { profile ->
                    ProfileCard(
                        profile = profile,
                        active = profile.id == activeProfileId,
                        canDelete = list.size > 1,
                        onChoose = { choose(profile) },
                        onEdit = { editTarget = profile },
                        onDelete = { deleteTarget = profile },
                    )
                }
                item(key = "add") {
                    Spacer(Modifier.height(4.dp))
                    PrimaryButton(text = "＋ Add profile", onClick = { addDialog = true })
                }
            }
        }
    }

    if (addDialog) {
        ProfileEditDialog(
            title = "New profile",
            initial = null,
            onDismiss = { addDialog = false },
            onSave = { name, avatar, isKids, pin ->
                scope.launch {
                    if (profiles.orEmpty().size >= 8) {
                        message = "AYZAL supports up to 8 profiles."
                    } else {
                        runCatching { container.profileRepository.add(name, avatar, isKids, pin) }
                            .onFailure { message = it.message ?: "Could not create profile" }
                    }
                }
                addDialog = false
            },
        )
    }

    val editing = editTarget
    if (editing != null) {
        ProfileEditDialog(
            title = "Edit ${editing.name}",
            initial = editing,
            onDismiss = { editTarget = null },
            onRemovePin = if (editing.pinHash != null) {
                {
                    scope.launch { container.profileRepository.setPin(editing.id, null) }
                    editTarget = null
                }
            } else null,
            onSave = { name, avatar, isKids, pin ->
                scope.launch {
                    runCatching {
                        container.profileRepository.update(editing.copy(name = name, avatar = avatar, isKids = isKids))
                        if (!pin.isNullOrBlank()) container.profileRepository.setPin(editing.id, pin)
                    }.onFailure { message = it.message ?: "Could not save profile" }
                }
                editTarget = null
            },
        )
    }

    val deleting = deleteTarget
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = AyzalColors.Surface,
            title = { Text("Delete profile?", color = AyzalColors.White) },
            text = {
                Text(
                    "\"${deleting.name}\" and its My List, progress and history will be removed from this device. This cannot be undone.",
                    color = AyzalColors.Muted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { container.profileRepository.delete(deleting.id) }
                            .onFailure { message = it.message ?: "Could not delete profile" }
                        if (activeProfileId == deleting.id) {
                            val next = profiles.orEmpty().firstOrNull { it.id != deleting.id }
                            if (next != null) {
                                container.settingsStore.update { it.copy(activeProfileId = next.id) }
                                onProfileSelected(next.id)
                            }
                        }
                    }
                    deleteTarget = null
                }) { Text("Delete", color = AyzalColors.Red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = AyzalColors.Muted) }
            },
        )
    }

    val pin = pinTarget
    if (pin != null) {
        AlertDialog(
            onDismissRequest = { pinTarget = null; pinInput = ""; pinError = null },
            containerColor = AyzalColors.Surface,
            title = { Text("Enter PIN for ${pin.name}", color = AyzalColors.White) },
            text = {
                Column {
                    AyzalTextField(
                        value = pinInput,
                        onValueChange = { v -> pinInput = v.filter { it.isDigit() }.take(8); pinError = null },
                        placeholder = "PIN",
                        label = "PIN",
                        modifier = Modifier.fillMaxWidth(),
                        onSubmit = {
                            if (container.profileRepository.verifyPin(pin, pinInput)) {
                                val chosen = pin
                                pinTarget = null
                                pinInput = ""
                                pinError = null
                                scope.launch {
                                    container.settingsStore.update { it.copy(activeProfileId = chosen.id) }
                                    onProfileSelected(chosen.id)
                                }
                            } else {
                                pinError = "Incorrect PIN"
                            }
                        },
                    )
                    if (pinError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(pinError.orEmpty(), color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (container.profileRepository.verifyPin(pin, pinInput)) {
                        val chosen = pin
                        pinTarget = null
                        pinInput = ""
                        pinError = null
                        scope.launch {
                            container.settingsStore.update { it.copy(activeProfileId = chosen.id) }
                            onProfileSelected(chosen.id)
                        }
                    } else {
                        pinError = "Incorrect PIN"
                    }
                }) { Text("Unlock", color = AyzalColors.Red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pinTarget = null; pinInput = ""; pinError = null }) { Text("Cancel", color = AyzalColors.Muted) }
            },
        )
    }
}

@Composable
private fun ProfileCard(
    profile: ProfileEntity,
    active: Boolean,
    canDelete: Boolean,
    onChoose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) AyzalColors.Card else AyzalColors.Surface)
            .border(1.dp, if (active) AyzalColors.Red.copy(alpha = 0.6f) else AyzalColors.Line, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusableScale(onClick = onChoose, shape = CircleShape) {
            AvatarBadge(
                name = profile.name,
                avatar = profile.avatar,
                size = 58.dp,
                ring = active,
                modifier = Modifier.padding(3.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = profile.name,
                    color = AyzalColors.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (active) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ACTIVE",
                        color = AyzalColors.Red,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AyzalColors.Red.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            val labels = buildList {
                if (profile.isKids) add("Kids profile")
                if (profile.pinHash != null) add("PIN protected")
                if (isEmpty()) add("Tap the avatar to switch")
            }
            Text(labels.joinToString(" · "), color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusableScale(onClick = onChoose, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = if (active) "Continue" else "Switch",
                        color = AyzalColors.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AyzalColors.Red)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                FocusableScale(onClick = onEdit, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "Edit",
                        color = AyzalColors.Muted,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AyzalColors.Card)
                            .border(1.dp, AyzalColors.Line, RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (canDelete) {
                    FocusableScale(onClick = onDelete, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "Delete",
                            color = AyzalColors.Muted,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AyzalColors.Card)
                                .border(1.dp, AyzalColors.Line, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEditDialog(
    title: String,
    initial: ProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, avatar: String, isKids: Boolean, pin: String?) -> Unit,
    onRemovePin: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var avatar by remember { mutableStateOf(initial?.avatar ?: Avatars.keys.first()) }
    var isKids by remember { mutableStateOf(initial?.isKids ?: false) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyzalColors.Surface,
        title = { Text(title, color = AyzalColors.White) },
        text = {
            Column {
                AyzalTextField(
                    value = name,
                    onValueChange = { name = it.take(24); error = null },
                    placeholder = "Profile name",
                    label = "Name",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("Avatar", color = AyzalColors.Muted, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Avatars.keys) { key ->
                        FocusableScale(onClick = { avatar = key }, shape = CircleShape) {
                            AvatarBadge(
                                name = name.ifBlank { "?" },
                                avatar = key,
                                size = 44.dp,
                                ring = avatar == key,
                                modifier = Modifier.padding(2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kids profile", color = AyzalColors.White, style = MaterialTheme.typography.titleSmall)
                        Text("Marks this profile as a kids profile", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(
                        checked = isKids,
                        onCheckedChange = { isKids = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AyzalColors.White,
                            checkedTrackColor = AyzalColors.Red,
                            uncheckedThumbColor = AyzalColors.Muted,
                            uncheckedTrackColor = AyzalColors.Line,
                        ),
                    )
                }
                Spacer(Modifier.height(8.dp))
                AyzalTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8); error = null },
                    placeholder = if (initial?.pinHash != null) "Leave blank to keep current PIN" else "Optional 4+ digit PIN",
                    label = if (initial?.pinHash != null) "New PIN (optional)" else "PIN (optional)",
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(error.orEmpty(), color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall)
                }
                if (onRemovePin != null) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onRemovePin) {
                        Text("Remove PIN", color = AyzalColors.Red, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmed = name.trim()
                when {
                    trimmed.isEmpty() -> error = "Enter a profile name"
                    pin.isNotBlank() && pin.length < 4 -> error = "PIN must be at least 4 digits"
                    else -> onSave(trimmed, avatar, isKids, pin.takeIf { it.isNotBlank() })
                }
            }) { Text("Save", color = AyzalColors.Red, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AyzalColors.Muted) }
        },
    )
}
