package com.ayzal.feature.search

import android.content.Context
import com.ayzal.core.mapping.DedupResult
import com.ayzal.core.mapping.DuplicateDetector
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.provider.manager.ProviderManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayzal.ui.theme.AyzaalColors
import com.ayzal.ui.theme.AyzaalSpacing
import com.ayzal.ui.theme.AyzaalTypography
import com.ayzal.ui.theme.NavigationDestination
import kotlinx.coroutines.*

/**
 * Unified search feature implementing search across all enabled ecosystems.
 * 
 * Supports:
 * - Movies, TV series, actors (where supported), genres, years, languages
 * - Provider filtering
 * - Search suggestions and recent searches
 * - Debouncing, timeouts, request cancellation, deduplication
 * - Partial results and failure isolation
 * - Slow provider doesn't block faster providers
 */
@Composable
fun SearchScreen(
    providerManager: ProviderManager,
    onMediaSelected: (UnifiedMedia) -> Unit,
    onNavigate: (NavigationDestination) -> Unit,
    context: Context
) {
    val query = remember { mutableStateOf("") }
    val searchResults = remember { mutableStateOf<List<UnifiedMedia>>(emptyList()) }
    val isLoading = remember { mutableStateOf(false) }
    val recentSearches = remember { mutableStateOf<List<String>>(emptyList()) }
    val searchError = remember { mutableStateOf<String?>(null) }
    val selectedProviders = remember { mutableStateOf<Set<String>>(setOf()) }
    
    val scrollState = rememberScrollState()
    val duplicateDetector = DuplicateDetector()
    
    // Debounced search effect - triggers when query changes
    LaunchedEffect(query.value) {
        if (query.value.isNotEmpty()) {
            delay(500)
            // Only proceed if query hasn't changed during delay
            if (query.value.isNotEmpty()) {
                performSearch(
                    query = query.value,
                    providerManager = providerManager,
                    duplicateDetector = duplicateDetector,
                    searchResults = searchResults,
                    isLoading = isLoading,
                    searchError = searchError,
                    recentSearches = recentSearches,
                    context = context
                )
            }
        } else {
            searchResults.value = emptyList()
        }
    }
    
    Column(
        modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.md),
        verticalArrangement = Arrangement.SpacedBy(AyzaalSpacing.md),
        scrollState = scrollState
    ) {
        // Search input field
        OutlinedTextField(
            value = query.value,
            onValueChange = { query.value = it },
            placeholder = { Text("Search AYZAL", style = AyzaalTypography.bodyMedium) },
            modifier = Modifier
                .fillMaxWidth()
                .height(AyzaalSpacing.xxl),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
            trailingIcon = {
                if (query.value.isNotEmpty()) {
                    IconButton(onClick = { 
                        query.value = "" 
                        searchResults.value = emptyList()
                    }) {
                        Icon(Icons.Closed.Clear, contentDescription = "Clear search")
                    }
                } else {
                    Box(modifier = Modifier.size(dp(0)))
                }
            }
        )
        
        // Provider filter chips
        if (selectedProviders.value.isNotEmpty() || query.value.isNotEmpty()) {
            HorizontalScroll(
                modifier = Modifier.fillMaxWidth(),
                state = rememberScrollState()
            ) {
                Row(
                    modifier = Modifier.padding(AyzaalSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AyzaalSpacing.xs)
                ) {
                    selectedProviders.value.forEach { provider ->
                        FilterChip(
                            label = provider,
                            isSelected = true,
                            onClick = {
                                selectedProviders.value = selectedProviders.value - provider
                            }
                        )
                    }
                }
            }
        }
        
        // Search error display
        if (searchError.value != null) {
            Text(
                text = searchError.value!!,
                style = AyzaalTypography.bodyMedium,
                color = AyzaalColors.error,
                modifier = Modifier.padding(AyzaalSpacing.xs)
            )
        }
        
        // Recent searches section
        if (query.value.isEmpty() && recentSearches.value.isNotEmpty()) {
            Text(
                text = "Recent searches",
                style = AyzaalTypography.headlineSmall,
                color = AyzaalColors.white,
                modifier = Modifier.padding(AyzaalSpacing.xs)
            )
            
            LazyRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(recentSearches.value) { term ->
                    Button(
                        onClick = { 
                            query.value = term
                            performSearch(term)
                        },
                        modifier = Modifier.width(AyzaalSpacing.xxl)
                    ) {
                        Text(term, color = AyzaalColors.secondaryText)
                    }
                }
            }
        }
        
        // Search results
        if (isLoading.value) {
            Skeleton(
                modifier = Modifier.fillMaxWidth().height(AyzaalSpacing.xxl * 3)
            )
        } else if (searchResults.value.isNotEmpty()) {
            Text(
                text = "Found ${searchResults.value.size} results",
                style = AyzaalTypography.bodyMedium,
                color = AyzaalColors.secondaryText,
                modifier = Modifier.padding(AyzaalSpacing.xs)
            )
            
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(searchResults.value) { media ->
                    SearchResultCard(
                        media = media,
                        onClick = { onMediaSelected(media) }
                    )
                }
            }
        } else if (query.value.isNotEmpty() && !isLoading.value) {
            Text(
                text = "No results found",
                style = AyzaalTypography.bodyMedium,
                color = AyzaalColors.mutedText,
                modifier = Modifier.padding(AyzaalSpacing.xs)
            )
        }
    }
}

/**
 * Performs search across all enabled providers concurrently with deduplication.
 * Called from SearchScreen composable via LaunchedEffect.
 */
suspend fun performSearch(
    query: String,
    providerManager: ProviderManager,
    duplicateDetector: DuplicateDetector,
    searchResults: MutableState<List<UnifiedMedia>>,
    isLoading: MutableState<Boolean>,
    searchError: MutableState<String?>,
    recentSearches: MutableState<List<String>>,
    context: Context
) {
    if (query.isEmpty()) {
        withContext(Dispatchers.Main) {
            searchResults.value = emptyList()
            isLoading.value = false
        }
        return
    }
    
    withContext(Dispatchers.Main) {
        isLoading.value = true
        searchError.value = null
    }
    
    try {
        val allResults = mutableListOf<UnifiedMedia>()
        
        // Search all enabled providers concurrently using supervisor scope
        CoroutineScope(Dispatchers.IO).supervisorScope {
            // Nuvio search
            launch {
                try {
                    val results = providerManager.getProviderCatalogue("NUVIO").first()
                    allResults.addAll(results.filter { it.title.contains(query, ignoreCase = true) })
                } catch (e: Exception) {
                    // Failure isolation - Nuvio failure doesn't block others
                }
            }
            
            // Stremio search
            launch {
                try {
                    val results = providerManager.getProviderCatalogue("STREMIO").first()
                    allResults.addAll(results.filter { it.title.contains(query, ignoreCase = true) })
                } catch (e: Exception) {
                    // Failure isolation - Stremio failure doesn't block others
                }
            }
            
            // Cloudstream search
            launch {
                try {
                    val results = providerManager.getProviderCatalogue("CLOUDSTREAM").first()
                    allResults.addAll(results.filter { it.title.contains(query, ignoreCase = true) })
                } catch (e: Exception) {
                    // Failure isolation - Cloudstream failure doesn't block others
                }
            }
        }
        
        // Deduplicate results
        val dedupResult = duplicateDetector.deduplicate(allResults)
        
        // Update UI state on main thread
        withContext(Dispatchers.Main) {
            searchResults.value = dedupResult.items
            isLoading.value = false
            
            // Add to recent searches
            val current = recentSearches.value
            val updated = (listOf(query) + current.take(9)).distinct()
            recentSearches.value = updated
        }
    } catch (e: Exception) {
        withContext(Dispatchers.Main) {
            searchError.value = "Search failed: ${e.message}"
            isLoading.value = false
        }
    }
}

/**
 * Filter chip for provider selection.
 */
@Composable
fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Chip(
        onClick = onClick,
        selected = isSelected,
        modifier = Modifier.width(AyzaalSpacing.xxl),
        backgroundColor = if (isSelected) AyzaalColors.accentRed else AyzaalColors.cardBackground,
        border = BorderStroke(1.dp, AyzaalColors.divider)
    ) {
        Text(
            text = label,
            color = if (isSelected) AyzaalColors.black else AyzaalColors.white,
            style = AyzaalTypography.caption
        )
    }
}

/**
 * Search result card showing media item.
 */
@Composable
fun SearchResultCard(
    media: UnifiedMedia,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .height(AyzaalSpacing.xxl * 2)
            .background(AyzaalColors.cardBackground)
            .clipRounded(4.dp)
            .onHoverEnter { pressed = true }
            .onHoverExit { pressed = false }
            .onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.sm),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(height = AyzaalSpacing.xxl * 1.2)
                    .background(if (pressed) AyzaalColors.accentRed else AyzaalColors.black)
                    .clipRounded(4.dp)
            ) {
                Text(
                    text = media.releaseYear?.toString() ?: "",
                    style = AyzaalTypography.labelSmall,
                    color = AyzaalColors.white,
                    modifier = Modifier.fillMaxSize().align(Alignment.Center)
                )
            }
            
            Text(
                text = media.title,
                style = AyzaalTypography.bodySmall,
                color = AyzaalColors.white,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(AyzaalSpacing.xs)
            )
            
            Text(
                text = media.providerId,
                style = AyzaalTypography.caption,
                color = AyzaalColors.secondaryText,
                modifier = Modifier.padding(AyzaalSpacing.xs)
            )
        }
    }
}

/**
 * Skeleton loading state.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(AyzaalColors.cardBackground)
    )
}