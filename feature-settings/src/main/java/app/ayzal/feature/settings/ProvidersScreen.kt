package app.ayzal.feature.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ayzal.core.model.Ecosystem
import app.ayzal.database.HomeRowConfig
import app.ayzal.provider.api.ProviderHealth
import app.ayzal.provider.api.ProviderStatus
import app.ayzal.provider.cloudstream.CsRemotePlugin
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.provider.manager.ProviderLogEntry
import app.ayzal.ui.components.AyzalChip
import app.ayzal.ui.components.AyzalTextField
import app.ayzal.ui.components.AyzalTopBar
import app.ayzal.ui.components.EmptyView
import app.ayzal.ui.components.EcosystemChip
import app.ayzal.ui.components.FocusableScale
import app.ayzal.ui.components.PrimaryButton
import app.ayzal.ui.components.SecondaryButton
import app.ayzal.ui.theme.AyzalColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProviderTab(val label: String) {
    PROVIDERS("Installed"),
    ADDONS("Add-ons"),
    CLOUDSTREAM("CloudStream"),
    HOME("Home layout"),
    LOGS("Logs"),
}

/**
 * Unified Provider Manager UI. One screen manages all three ecosystems:
 *  - Installed providers: enable/disable, refresh, update, remove, health and compatibility info.
 *  - Add-ons: install a Nuvio or Stremio add-on from its manifest URL.
 *  - CloudStream: manage repositories and install/update `.cs3` extensions.
 *  - Home layout: choose and reorder Home rows.
 *  - Logs: per-request provider log and CloudStream loader log for diagnostics.
 */
@Composable
fun ProvidersScreen(
    container: AyzalContainer,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(ProviderTab.PROVIDERS) }
    val statuses by container.providerManager.providers.collectAsState(initial = emptyList())
    val providerLogs by container.logger.entries.collectAsState(initial = emptyList())
    var cloudstreamLogs by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        runCatching { container.bootstrap() }
        cloudstreamLogs = container.providerManager.cloudstreamLogs()
    }

    Column(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        AyzalTopBar(
            title = "Provider Manager",
            subtitle = "Nuvio add-ons · Stremio add-ons · CloudStream extensions",
            onBack = onBack,
            modifier = Modifier.statusBarsPadding(),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ProviderTab.entries.toList(), key = { it.name }) { t ->
                AyzalChip(text = t.label, selected = tab == t, onClick = { tab = t })
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            when (tab) {
                ProviderTab.PROVIDERS -> InstalledTab(
                    container = container,
                    statuses = statuses,
                    onConfigure = { url ->
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                )
                ProviderTab.ADDONS -> AddonsTab(container = container, statuses = statuses)
                ProviderTab.CLOUDSTREAM -> CloudstreamTab(container = container, statuses = statuses)
                ProviderTab.HOME -> HomeLayoutTab(container = container)
                ProviderTab.LOGS -> LogsTab(
                    providerLogs = providerLogs,
                    cloudstreamLogs = cloudstreamLogs,
                    onRefresh = { cloudstreamLogs = container.providerManager.cloudstreamLogs() },
                    onClear = {
                        container.logger.clear()
                    },
                )
            }
        }
    }
}

/* ------------------------------------ installed ------------------------------------ */

@Composable
private fun InstalledTab(
    container: AyzalContainer,
    statuses: List<ProviderStatus>,
    onConfigure: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<ProviderStatus?>(null) }
    var actionTarget by remember { mutableStateOf<String?>(null) }

    val enabled = statuses.count { it.descriptor.enabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "summary") {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "${statuses.size} installed · $enabled enabled",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.labelMedium,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = "Check for updates",
                        onClick = {
                            if (busy) return@SecondaryButton
                            busy = true
                            message = null
                            scope.launch {
                                try {
                                    val summary = container.providerManager.checkUpdates()
                                    message = "Checked ${summary.checked} provider(s): ${summary.updatesAvailable} update(s) available."
                                } catch (t: Throwable) {
                                    message = "Update check failed: ${t.message}"
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        compact = true,
                        enabled = !busy,
                    )
                    SecondaryButton(
                        text = "Update all",
                        onClick = {
                            if (busy) return@SecondaryButton
                            busy = true
                            message = null
                            scope.launch {
                                try {
                                    val summary = container.providerManager.updateAll()
                                    container.catalogEngine.invalidateCache()
                                    message = "Updated ${summary.updated} provider(s)" +
                                        (if (summary.failed > 0) ", ${summary.failed} failed" else "") + "."
                                } catch (t: Throwable) {
                                    message = "Update failed: ${t.message}"
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        compact = true,
                        enabled = !busy && statuses.isNotEmpty(),
                    )
                }
                if (busy) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Contacting providers…", color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (!message.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = message.orEmpty(),
                        color = AyzalColors.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AyzalColors.Surface)
                            .padding(10.dp),
                    )
                }
            }
        }
        if (statuses.isEmpty()) {
            item(key = "empty") {
                EmptyView(
                    title = "No providers installed yet",
                    message = "Install a Nuvio add-on, Stremio add-on or CloudStream extension in the Add-ons or CloudStream tab.",
                )
            }
        }
        items(statuses, key = { it.descriptor.id }) { status ->
            ProviderCard(
                status = status,
                working = actionTarget == status.descriptor.id,
                onToggle = { checked ->
                    scope.launch {
                        runCatching { container.providerManager.setEnabled(status.descriptor.id, checked) }
                            .onSuccess { container.catalogEngine.invalidateCache() }
                            .onFailure { message = "Could not change state: ${it.message}" }
                    }
                },
                onRefresh = {
                    actionTarget = status.descriptor.id
                    scope.launch {
                        val res = container.providerManager.refreshProvider(status.descriptor.id)
                        container.catalogEngine.invalidateCache()
                        message = res.fold(
                            onSuccess = { "${it.name} refreshed (v${it.version})." },
                            onFailure = { "Refresh failed: ${it.message}" },
                        )
                        actionTarget = null
                    }
                },
                onUpdate = {
                    actionTarget = status.descriptor.id
                    scope.launch {
                        val res = container.providerManager.installUpdate(status.descriptor.id)
                        container.catalogEngine.invalidateCache()
                        message = res.fold(
                            onSuccess = { "${it.name} updated to v${it.version}." },
                            onFailure = { "Update failed: ${it.message}" },
                        )
                        actionTarget = null
                    }
                },
                onConfigure = {
                    val base = status.descriptor.sourceUrl?.substringBefore("/manifest.json")?.trimEnd('/')
                    if (!base.isNullOrBlank()) onConfigure("$base/configure")
                },
                onRemove = { removeTarget = status },
            )
        }
    }

    val target = removeTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            containerColor = AyzalColors.Surface,
            title = { Text("Remove ${target.descriptor.name}?", color = AyzalColors.White) },
            text = {
                Text(
                    if (target.descriptor.ecosystem == Ecosystem.CLOUDSTREAM) {
                        "The extension will be uninstalled from AYZAL. Extensions you installed may also be used by CloudStream apps."
                    } else {
                        "The add-on and its stored manifest will be removed from AYZAL. Your Home layout for other providers is kept."
                    },
                    color = AyzalColors.Muted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.descriptor.id
                    removeTarget = null
                    scope.launch {
                        runCatching {
                            container.providerManager.removeProvider(id)
                            container.catalogEngine.invalidateCache()
                        }.onSuccess { message = "Removed ${target.descriptor.name}." }
                            .onFailure { message = "Could not remove: ${it.message}" }
                    }
                }) { Text("Remove", color = AyzalColors.Red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { removeTarget = null }) { Text("Cancel", color = AyzalColors.Muted) }
            },
        )
    }
}

@Composable
private fun ProviderCard(
    status: ProviderStatus,
    working: Boolean,
    onToggle: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onUpdate: () -> Unit,
    onConfigure: () -> Unit,
    onRemove: () -> Unit,
) {
    val d = status.descriptor
    val h = status.health
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AyzalColors.Surface)
            .border(1.dp, AyzalColors.Line, RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = d.name,
                        color = AyzalColors.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (d.updateAvailable) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "UPDATE${d.remoteVersion?.let { " v$it" }.orEmpty()}",
                            color = AyzalColors.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AyzalColors.Red)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EcosystemChip(d.ecosystem)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "v${d.version}" + formatChecked(h.lastCheckedAt)?.let { " · $it" }.orEmpty(),
                        color = AyzalColors.Dim,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = d.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AyzalColors.White,
                    checkedTrackColor = AyzalColors.Red,
                    uncheckedThumbColor = AyzalColors.Muted,
                    uncheckedTrackColor = AyzalColors.Line,
                ),
            )
        }
        if (!d.description.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(d.description.orEmpty(), color = AyzalColors.Muted, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HealthDot(status.state)
            Spacer(Modifier.width(6.dp))
            Text(
                text = buildString {
                    append(
                        when (status.state) {
                            ProviderHealth.State.HEALTHY -> "Healthy"
                            ProviderHealth.State.DEGRADED -> "Degraded"
                            ProviderHealth.State.FAILING -> "Failing"
                            ProviderHealth.State.DISABLED -> "Disabled"
                            ProviderHealth.State.UNKNOWN -> "Not checked yet"
                        },
                    )
                    if (h.lastLatencyMs != null) append(" · ${h.lastLatencyMs} ms")
                    if (status.state == ProviderHealth.State.HEALTHY) append(" · all requests succeed")
                },
                color = AyzalColors.Muted,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (!h.lastError.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(h.lastError.orEmpty(), color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (d.capabilities.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = d.capabilities.joinToString(" · ") { it.label },
                color = AyzalColors.Dim,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (!d.compatibility.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = d.compatibility.orEmpty(),
                color = AyzalColors.Dim,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                SecondaryButton(text = "Refresh", onClick = onRefresh, compact = true, enabled = !working)
            }
            if (d.updateAvailable || d.ecosystem == Ecosystem.CLOUDSTREAM) {
                item {
                    SecondaryButton(
                        text = if (d.updateAvailable) "Update" else "Check",
                        onClick = if (d.updateAvailable) onUpdate else onRefresh,
                        compact = true,
                        enabled = !working,
                    )
                }
            }
            if (d.configurable && d.ecosystem != Ecosystem.CLOUDSTREAM) {
                item {
                    SecondaryButton(text = "Configure", onClick = onConfigure, compact = true)
                }
            }
            item {
                SecondaryButton(text = "Remove", onClick = onRemove, compact = true, enabled = !working, contentColor = AyzalColors.Red)
            }
        }
    }
}

@Composable
private fun HealthDot(state: ProviderHealth.State) {
    val color = when (state) {
        ProviderHealth.State.HEALTHY -> AyzalColors.Success
        ProviderHealth.State.DEGRADED -> androidx.compose.ui.graphics.Color(0xFFE0A800)
        ProviderHealth.State.FAILING -> AyzalColors.Red
        ProviderHealth.State.DISABLED, ProviderHealth.State.UNKNOWN -> AyzalColors.Dim
    }
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(RoundedCornerShape(50))
            .background(color),
    )
}

private fun formatChecked(at: Long?): String? {
    if (at == null || at <= 0L) return null
    val days = (System.currentTimeMillis() - at) / 86_400_000L
    return when {
        days <= 0 -> "checked today"
        days == 1L -> "checked yesterday"
        else -> "checked ${days}d ago"
    }
}

/* ------------------------------------- add-ons ------------------------------------- */

@Composable
private fun AddonsTab(container: AyzalContainer, statuses: List<ProviderStatus>) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var ecosystem by remember { mutableStateOf(Ecosystem.NUVIO) }
    var adding by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<ProviderStatus?>(null) }
    val addons = statuses.filter { it.descriptor.ecosystem != Ecosystem.CLOUDSTREAM }

    fun submit() {
        val raw = url.trim()
        if (raw.isBlank() || adding) return
        adding = true
        message = null
        scope.launch {
            val res = container.providerManager.addAddon(raw, ecosystem)
            res.fold(
                onSuccess = {
                    success = true
                    message = "Installed ${it.name} v${it.version} as a ${ecosystem.label} add-on."
                    url = ""
                    container.catalogEngine.invalidateCache()
                },
                onFailure = {
                    success = false
                    message = "Could not install add-on: ${it.message}"
                },
            )
            adding = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "intro") {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Install an add-on from its manifest URL. Nuvio add-ons use the same protocol as Stremio plus optional Nuvio extensions; choose the ecosystem that matches how you installed it.",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item(key = "ecosystem") {
            Column {
                Text("Ecosystem", color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AyzalChip(text = "Nuvio add-on", selected = ecosystem == Ecosystem.NUVIO, onClick = { ecosystem = Ecosystem.NUVIO })
                    AyzalChip(text = "Stremio add-on", selected = ecosystem == Ecosystem.STREMIO, onClick = { ecosystem = Ecosystem.STREMIO })
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when (ecosystem) {
                        Ecosystem.NUVIO -> "Nuvio: enables Nuvio manifest extensions (landscape art, app extras, per-episode streams)."
                        else -> "Stremio: standard Stremio add-on protocol (manifest.json, catalog/meta/stream/subtitles)."
                    },
                    color = AyzalColors.Dim,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        item(key = "url") {
            AyzalTextField(
                value = url,
                onValueChange = { url = it; message = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "https://example.com/manifest.json",
                label = "Manifest URL",
                onSubmit = { submit() },
            )
        }
        item(key = "add") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(
                    text = if (adding) "Installing…" else "Add add-on",
                    onClick = { submit() },
                    enabled = !adding && url.isNotBlank(),
                    compact = true,
                )
                if (adding) {
                    Spacer(Modifier.width(10.dp))
                    CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
            }
            if (!message.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message.orEmpty(),
                    color = if (success) AyzalColors.White else AyzalColors.Red,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (success) AyzalColors.Surface else androidx.compose.ui.graphics.Color(0xFF2A0A0C))
                        .padding(10.dp),
                )
            }
        }
        item(key = "installed-header") {
            SectionTitle("Installed add-ons", "${addons.size}")
        }
        if (addons.isEmpty()) {
            item(key = "none") {
                Text(
                    text = "No add-ons installed yet. Paste a manifest URL above — for example from a Stremio or Nuvio add-on you already use.",
                    color = AyzalColors.Dim,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        items(addons, key = { it.descriptor.id }) { status ->
            val d = status.descriptor
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AyzalColors.Surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.name, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(8.dp))
                        EcosystemChip(d.ecosystem)
                    }
                    Text(
                        text = d.sourceUrl ?: "",
                        color = AyzalColors.Dim,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!status.health.lastError.isNullOrBlank()) {
                        Text(status.health.lastError.orEmpty(), color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
                SecondaryButton(text = "Remove", onClick = { removeTarget = status }, compact = true, contentColor = AyzalColors.Red)
            }
        }
    }

    val target = removeTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            containerColor = AyzalColors.Surface,
            title = { Text("Remove ${target.descriptor.name}?", color = AyzalColors.White) },
            text = { Text("The add-on will be removed from AYZAL.", color = AyzalColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    val s = target
                    removeTarget = null
                    scope.launch {
                        runCatching {
                            container.providerManager.removeProvider(s.descriptor.id)
                            container.catalogEngine.invalidateCache()
                        }
                        success = true
                        message = "Removed ${s.descriptor.name}."
                    }
                }) { Text("Remove", color = AyzalColors.Red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text("Cancel", color = AyzalColors.Muted) } },
        )
    }
}

@Composable
private fun SectionTitle(title: String, badge: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (!badge.isNullOrBlank()) {
            Text(badge, color = AyzalColors.Dim, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/* ----------------------------------- cloudstream ----------------------------------- */

@Composable
private fun CloudstreamTab(container: AyzalContainer, statuses: List<ProviderStatus>) {
    val scope = rememberCoroutineScope()
    var repos by remember { mutableStateOf(container.providerManager.cloudstreamRepos()) }
    var remote by remember { mutableStateOf(container.providerManager.cloudstreamRemote()) }
    var repoUrl by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf(false) }
    var reloadToken by remember { mutableIntStateOf(0) }

    fun refreshLists() {
        repos = container.providerManager.cloudstreamRepos()
        remote = container.providerManager.cloudstreamRemote()
    }

    LaunchedEffect(reloadToken) { refreshLists() }

    fun report(text: String, ok: Boolean) {
        message = text
        errorMessage = !ok
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "intro") {
            Text(
                text = "CloudStream extensions (.cs3) run inside AYZAL through the GPL-3.0 CloudStream library. Add a repository to discover extensions, then install the ones you want. Extensions you already installed in CloudStream are picked up automatically at startup.",
                color = AyzalColors.Muted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        item(key = "repo-url") {
            AyzalTextField(
                value = repoUrl,
                onValueChange = { repoUrl = it; message = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "https://example.com/repo.json",
                label = "Repository URL",
                onSubmit = {
                    val raw = repoUrl.trim()
                    if (raw.isBlank() || busy) return@AyzalTextField
                    busy = true
                    scope.launch {
                        container.providerManager.addCloudstreamRepo(raw).fold(
                            onSuccess = { repoUrl = ""; report("Repository added.", true) },
                            onFailure = { report("Could not add repository: ${it.message}", false) },
                        )
                        refreshLists()
                        busy = false
                    }
                },
            )
        }
        item(key = "repo-actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(
                    text = if (busy) "Working…" else "Add repository",
                    onClick = {
                        val raw = repoUrl.trim()
                        if (raw.isBlank() || busy) return@PrimaryButton
                        busy = true
                        scope.launch {
                            container.providerManager.addCloudstreamRepo(raw).fold(
                                onSuccess = { repoUrl = ""; report("Repository added.", true) },
                                onFailure = { report("Could not add repository: ${it.message}", false) },
                            )
                            refreshLists()
                            busy = false
                        }
                    },
                    enabled = !busy && repoUrl.isNotBlank(),
                    compact = true,
                )
                SecondaryButton(
                    text = "Refresh all",
                    onClick = {
                        if (busy) return@SecondaryButton
                        busy = true
                        scope.launch {
                            runCatching { container.providerManager.refreshCloudstreamRepos() }
                                .onSuccess { report("Refreshed repositories: ${it} available.", true) }
                                .onFailure { report("Refresh failed: ${it.message}", false) }
                            refreshLists()
                            busy = false
                        }
                    },
                    enabled = !busy && repos.isNotEmpty(),
                    compact = true,
                )
            }
            if (!message.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message.orEmpty(),
                    color = if (errorMessage) AyzalColors.Red else AyzalColors.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (errorMessage) androidx.compose.ui.graphics.Color(0xFF2A0A0C) else AyzalColors.Surface)
                        .padding(10.dp),
                )
            }
        }
        item(key = "repos-header") { SectionTitle("Repositories", repos.size.toString()) }
        if (repos.isEmpty()) {
            item(key = "repos-none") {
                Text("No CloudStream repositories yet. Add one above to list extensions.", color = AyzalColors.Dim, style = MaterialTheme.typography.bodySmall)
            }
        }
        items(repos, key = { "repo:" + it.url }) { repo ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AyzalColors.Surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(repo.name.ifBlank { repo.url }, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${repo.pluginCount} extension(s) · ${repo.url}", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (repo.lastError.isNotBlank()) {
                        Text(repo.lastError, color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
                SecondaryButton(
                    text = "Remove",
                    onClick = {
                        scope.launch {
                            runCatching { container.providerManager.removeCloudstreamRepo(repo.url) }
                            refreshLists()
                        }
                    },
                    compact = true,
                    contentColor = AyzalColors.Red,
                )
            }
        }
        item(key = "ext-header") { SectionTitle("Available extensions", remote.size.toString()) }
        if (remote.isEmpty()) {
            item(key = "ext-none") {
                Text(
                    text = if (repos.isEmpty()) "Add a repository to browse its extensions." else "No extensions were found in the configured repositories.",
                    color = AyzalColors.Dim,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        items(remote, key = { "remote:" + it.repoUrl + ":" + it.internalName }) { plugin ->
            val installedStatus = statuses.firstOrNull { it.descriptor.id == "cloudstream:${plugin.internalName}" }
            val installedVersion = installedStatus?.descriptor?.version?.toIntOrNull()
            val isInstalled = installedStatus != null
            val hasUpdate = installedVersion != null && plugin.version > installedVersion
            val isBusy = installing == plugin.internalName
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AyzalColors.Surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(plugin.name, color = AyzalColors.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "v${plugin.version}",
                            color = AyzalColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AyzalColors.Card)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                    val meta = buildString {
                        append(plugin.repoName.ifBlank { "repository" })
                        if (plugin.authors.isNotEmpty()) append(" · ${plugin.authors.take(3).joinToString(", ")}")
                        if (plugin.language.isNotBlank()) append(" · ${plugin.language}")
                        append(" · ${remoteStatusLabel(plugin.status)}")
                    }
                    Text(meta, color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (plugin.description.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(plugin.description, color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (installedStatus != null) {
                        val loadNote = when {
                            installedStatus.descriptor.enabled.not() -> "Disabled"
                            !installedStatus.health.lastError.isNullOrBlank() -> "Load problem: ${installedStatus.health.lastError}"
                            else -> "Installed v${installedStatus.descriptor.version}"
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(loadNote, color = if (!installedStatus.health.lastError.isNullOrBlank()) AyzalColors.Red else AyzalColors.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
                when {
                    isBusy -> CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    hasUpdate -> PrimaryButton(
                        text = "Update",
                        onClick = {
                            installing = plugin.internalName
                            report("Downloading ${plugin.name} v${plugin.version}…", true)
                            scope.launch {
                                container.providerManager.installCloudstreamExtension(plugin).fold(
                                    onSuccess = { report("${it.name} updated to v${it.version}.", true) },
                                    onFailure = { report("Could not update ${plugin.name}: ${it.message}", false) },
                                )
                                installing = null
                                container.catalogEngine.invalidateCache()
                                refreshLists()
                            }
                        },
                        compact = true,
                    )
                    isInstalled -> Text("Installed", color = AyzalColors.Success, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    else -> PrimaryButton(
                        text = "Install",
                        onClick = {
                            installing = plugin.internalName
                            report("Downloading ${plugin.name}…", true)
                            scope.launch {
                                container.providerManager.installCloudstreamExtension(plugin).fold(
                                    onSuccess = { report("${it.name} v${it.version} installed.", true) },
                                    onFailure = { report("Could not install ${plugin.name}: ${it.message}", false) },
                                )
                                installing = null
                                container.catalogEngine.invalidateCache()
                                refreshLists()
                            }
                        },
                        compact = true,
                    )
                }
            }
        }
    }
}

private fun remoteStatusLabel(status: Int): String = when (status) {
    0 -> "Down"
    1 -> "OK"
    2 -> "Slow"
    3 -> "Beta"
    else -> "Unknown"
}

/* ------------------------------------ home layout ---------------------------------- */

@Composable
private fun HomeLayoutTab(container: AyzalContainer) {
    val scope = rememberCoroutineScope()
    val rows by container.catalogConfigStore.rows.collectAsState(initial = emptyList())
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        busy = true
        runCatching {
            container.bootstrap()
            container.catalogEngine.reconcile(force = true)
        }.onFailure { message = "Could not load Home rows: ${it.message}" }
        busy = false
        loaded = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "intro") {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Choose which provider catalogues appear on Home and in what order. Changes are saved immediately. Provider failures only affect their own row.",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = if (busy) "Reloading…" else "Reload from providers",
                    onClick = {
                        if (busy) return@SecondaryButton
                        busy = true
                        scope.launch {
                            runCatching {
                                container.catalogEngine.invalidateCache()
                                container.catalogEngine.reconcile(force = true)
                            }.onFailure { message = "Reload failed: ${it.message}" }
                                .onSuccess { message = null }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    compact = true,
                )
                if (!message.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(message.orEmpty(), color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (!loaded || busy && rows.isEmpty()) {
            item(key = "loading") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
                    CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Building your Home rows…", color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (loaded && rows.isEmpty()) {
            item(key = "empty") {
                EmptyView(
                    title = "No Home rows available",
                    message = "Install an add-on or CloudStream extension that provides catalogues, then reload.",
                )
            }
        }
        val list = rows
        items(list, key = { it.key }) { row ->
            val index = list.indexOfFirst { it.key == row.key }
            HomeRowItem(
                row = row,
                isFirst = index <= 0,
                isLast = index == list.lastIndex,
                onToggle = { enabled ->
                    scope.launch { container.catalogConfigStore.setEnabled(row.key, enabled) }
                },
                onUp = { scope.launch { container.catalogConfigStore.move(row.key, up = true) } },
                onDown = { scope.launch { container.catalogConfigStore.move(row.key, up = false) } },
            )
        }
    }
}

@Composable
private fun HomeRowItem(
    row: HomeRowConfig,
    isFirst: Boolean,
    isLast: Boolean,
    onToggle: (Boolean) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AyzalColors.Surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.title,
                color = if (row.enabled) AyzalColors.White else AyzalColors.Dim,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(row.providerName)
                    append(" · ")
                    append(
                        when (row.mediaType) {
                            "movie" -> "Movies"
                            "series" -> "Series"
                            "anime" -> "Anime"
                            "channel" -> "Live TV"
                            "tv" -> "TV"
                            else -> row.mediaType.replaceFirstChar { it.uppercase() }
                        },
                    )
                    if (row.kind == HomeRowConfig.KIND_CLOUDSTREAM) append(" · CloudStream")
                },
                color = AyzalColors.Dim,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        MoveButton("↑", enabled = !isFirst, description = "Move ${row.title} up", onClick = onUp)
        MoveButton("↓", enabled = !isLast, description = "Move ${row.title} down", onClick = onDown)
        Spacer(Modifier.width(4.dp))
        Switch(
            checked = row.enabled,
            onCheckedChange = onToggle,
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
private fun MoveButton(symbol: String, enabled: Boolean, description: String, onClick: () -> Unit) {
    FocusableScale(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.padding(2.dp),
        onClickLabel = description,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(AyzalColors.Card)
                .border(1.dp, AyzalColors.Line, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(symbol, color = if (enabled) AyzalColors.White else AyzalColors.Dim, fontWeight = FontWeight.Bold)
        }
    }
}

/* ---------------------------------------- logs -------------------------------------- */

@Composable
private fun LogsTab(
    providerLogs: List<ProviderLogEntry>,
    cloudstreamLogs: List<String>,
    onRefresh: () -> Unit,
    onClear: () -> Unit,
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "actions") {
            Column(modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) {
                Text(
                    text = "Recent provider requests (newest first). API keys and full URLs with tokens are never logged.",
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(text = "Refresh", onClick = onRefresh, compact = true)
                    SecondaryButton(text = "Clear", onClick = onClear, compact = true)
                }
            }
        }
        item(key = "provider-header") { SectionTitle("Provider requests", providerLogs.size.toString()) }
        if (providerLogs.isEmpty()) {
            item(key = "no-provider-logs") {
                Text("No provider requests recorded in this session yet.", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
            }
        }
        items(providerLogs, key = { "log:${it.at}:${it.providerId}:${it.action}:${it.hashCode()}" }) { entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(AyzalColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "${timeFormat.format(Date(entry.at))}  ${if (entry.success) "OK" else "FAIL"}  ${entry.providerName}",
                    color = if (entry.success) AyzalColors.White else AyzalColors.Red,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${entry.action} · ${entry.durationMs} ms" + (entry.message?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()),
                    color = AyzalColors.Muted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        item(key = "cs-header") { SectionTitle("CloudStream engine log", cloudstreamLogs.size.toString()) }
        if (cloudstreamLogs.isEmpty()) {
            item(key = "no-cs-logs") {
                Text("No CloudStream loader messages yet.", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
            }
        }
        items(cloudstreamLogs.reversed(), key = { "cs:${it.hashCode()}:${it.length}" }) { line ->
            Text(
                text = line,
                color = AyzalColors.Muted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(AyzalColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}
