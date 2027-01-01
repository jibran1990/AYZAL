package app.ayzal.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.provider.api.ProviderStatus
import app.ayzal.provider.manager.AyzalContainer
import app.ayzal.provider.manager.SearchOutcome
import app.ayzal.ui.components.AyzalChip
import app.ayzal.ui.components.AyzalTextField
import app.ayzal.ui.components.EmptyView
import app.ayzal.ui.components.LoadingView
import app.ayzal.ui.components.MediaRail
import app.ayzal.ui.components.SectionHeader
import app.ayzal.ui.theme.AyzalColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Unified search: one query fans out to every enabled Nuvio add-on, Stremio add-on and
 * CloudStream extension concurrently. Results are grouped by provider so it is always clear
 * where a result came from; failing providers are reported inline without hiding other results.
 */
@Composable
fun SearchScreen(
    container: AyzalContainer,
    profileId: Long,
    initialQuery: String = "",
    onOpenMedia: (UnifiedMedia) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var typeFilter by remember { mutableStateOf<MediaType?>(null) }
    var providerFilter by remember { mutableStateOf<String?>(null) }
    var providers by remember { mutableStateOf<List<ProviderStatus>>(emptyList()) }
    var recent by remember { mutableStateOf<List<String>>(emptyList()) }
    var outcome by remember { mutableStateOf<SearchOutcome?>(null) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { container.bootstrap() }
        providers = runCatching { container.providerManager.providers.first() }.getOrDefault(emptyList())
            .filter { it.descriptor.enabled }
    }
    LaunchedEffect(profileId) {
        if (profileId > 0) {
            container.searchHistoryRepository.observe(profileId).collect { recent = it }
        }
    }

    LaunchedEffect(query, typeFilter, providerFilter) {
        val q = query.trim()
        searchError = null
        if (q.length < 2) {
            outcome = null
            searching = false
            return@LaunchedEffect
        }
        delay(350)
        searching = true
        try {
            val res = container.searchEngine.search(
                query = q,
                typeFilter = typeFilter,
                providerFilter = providerFilter,
            )
            outcome = res
        } catch (t: Throwable) {
            searchError = t.message ?: "Search failed"
        } finally {
            searching = false
        }
    }

    fun submitSearch() {
        val q = query.trim()
        if (q.length >= 2) {
            scope.launch { container.searchHistoryRepository.add(profileId, q) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AyzalColors.Black)) {
        Text(
            text = "Search",
            color = AyzalColors.White,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        AyzalTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            placeholder = "Search movies, series, live…",
            leadingIcon = Icons.Filled.Search,
            trailingIcon = if (query.isNotEmpty()) Icons.Filled.Close else null,
            onTrailingClick = if (query.isNotEmpty()) ({ query = "" }) else null,
            onSubmit = { submitSearch() },
        )

        // Type filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "type-all") {
                AyzalChip(text = "All types", selected = typeFilter == null, onClick = { typeFilter = null })
            }
            item(key = "type-movie") {
                AyzalChip(text = "Movies", selected = typeFilter == MediaType.MOVIE, onClick = { typeFilter = MediaType.MOVIE })
            }
            item(key = "type-series") {
                AyzalChip(text = "Series", selected = typeFilter == MediaType.SERIES, onClick = { typeFilter = MediaType.SERIES })
            }
        }

        // Provider filters (only shown when more than one provider is enabled)
        if (providers.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "provider-all") {
                    AyzalChip(text = "All providers", selected = providerFilter == null, onClick = { providerFilter = null })
                }
                items(providers, key = { it.descriptor.id }) { status ->
                    val d = status.descriptor
                    AyzalChip(
                        text = d.name,
                        leading = d.ecosystem.badge,
                        selected = providerFilter == d.id,
                        onClick = {
                            providerFilter = if (providerFilter == d.id) null else d.id
                        },
                    )
                }
            }
        }

        val current = outcome
        val trimmed = query.trim()
        when {
            trimmed.length < 2 -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    if (recent.isNotEmpty()) {
                        SectionHeader(title = "Recent searches", modifier = Modifier.padding(horizontal = 0.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recent, key = { it }) { term ->
                                AyzalChip(text = term, selected = false, onClick = { query = term })
                            }
                        }
                    }
                    EmptyView(
                        title = "Search everything at once",
                        message = "AYZAL searches your Nuvio add-ons, Stremio add-ons and CloudStream extensions in parallel.",
                    )
                }
            }
            searching && current == null -> LoadingView(message = "Searching every provider…")
            searchError != null && current == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    EmptyView(title = "Search failed", message = searchError.orEmpty(), actionLabel = "Retry", onAction = { query = query + " " })
                }
            }
            current != null && current.isEmpty && !searching -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    EmptyView(
                        title = "No results for \"$trimmed\"",
                        message = if (providerFilter != null) "Try searching across all providers." else "Check the spelling or add more providers.",
                        actionLabel = if (providerFilter != null) "Search all providers" else null,
                        onAction = if (providerFilter != null) ({ providerFilter = null }) else null,
                    )
                    current.errors.distinct().take(5).forEach { err ->
                        Text("• $err", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "summary") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = buildString {
                                append("${current?.combined?.size ?: 0} title(s)")
                                current?.let { if (it.groups.isNotEmpty()) append(" from ${it.groups.size} provider(s)") }
                                current?.let { append(" · ${it.tookMs} ms") }
                            },
                            color = AyzalColors.Dim,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (searching) {
                            Text("Updating…", color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                val errors = current?.errors.orEmpty().distinct()
                if (errors.isNotEmpty()) {
                    item(key = "errors") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .background(AyzalColors.Card, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                .padding(10.dp),
                        ) {
                            errors.take(6).forEach { err ->
                                Text("• $err", color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 1.dp))
                            }
                        }
                    }
                }
                items(current?.groups.orEmpty(), key = { it.providerId + "|" + it.items.size + "|" + it.items.firstOrNull()?.id }) { group ->
                    MediaRail(
                        title = group.providerName,
                        subtitle = "${group.ecosystem.label} · ${group.items.size} result(s)",
                        items = group.items,
                        onItemClick = { media ->
                            submitSearch()
                            onOpenMedia(media)
                        },
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (current != null && current.groups.isEmpty() && searching) {
                    item(key = "loading-more") {
                        LoadingView(message = "Still searching…")
                    }
                }
            }
        }
    }
}
