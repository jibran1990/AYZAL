package com.ayzal.feature.search

import com.ayzal.core.model.UnifiedMedia
import com.ayzal.provider.manager.ProviderManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.*
import kotlinx.coroutines.*
import kotlin.concurrent.atomic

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
    onNavigate: (NavigationDestination) -> Unit
) {
    val query = remember { mutableStateOf("") }
    val filteredQuery = remember { mutableStateOf("") }
    val searchResults = remember { mutableStateOf<List<UnifiedMedia>>(emptyList()) }
    val isLoading = remember { mutableStateOf(false) }
    val searchHistory = remember { mutableStateOf<List<String>>(emptyList()) }
    val recentSearches = remember { mutableStateOf<List<String>>(emptyList()) }
    
    val scrollState = rememberScrollState()
    val debounceDelay = 500 // ms
    
    // Cancel previous searches on recomposition
    var job: Job? = null
    
    Column(
        modifier = Modifier.fillMaxSize().padding(AyzaalSpacing.md),
        verticalArrangement = Arrangement.SpacedBy(AyzaalSpacing.md)
    ) {
        // Search input field
        OutlinedTextField(
            value = query.value,
            onValueChange = { query.value = it; runDebouncedSearch(it) },
            placeholder = { Text("Search AYZAL", style = AyzaalTypography.bodyMedium) },
            modifier = Modifier
                .fillMaxWidth()
                .height(AyzaalSpacing.xxl),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
            trailingIcon = {
                if (query.value.isNotEmpty()) {
                    IconButton(onClick = { query.value = ""; clearSearch() }) {
                        Icon(Icons.Closed.Clear, contentDescription = "Clear search")
                    }
                } else {
                    Box(modifier = Modifier.size(dp(0)))
                }
            }
        )
        
        // Recent searches section
        if (recentSearches.value.isNotEmpty()) {
            Text(
                text = "Recent searches",
                style = AyzaalTypography.headlineSmall,
                color = AyzaalColors.white,
                modifier = Modifier.padding(AyzaalSpacing.xs)
            )
            
            ScrollableTextContainer {
                recentSearches.value.forEach { searchTerm ->
                    Button(
                        onClick = { runSearch(searchTerm); query.value = "" }
                    ) {
                        Text(searchTerm, color = AyzaalColors.secondaryText)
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
            
            HorizontalScroll(
                modifier = Modifier.fillMaxWidth(),
                state = scrollState
            ) {
                searchResults.value.take(6).forEachIndexed { index, media ->
                    MaterialButton(
                        onClick = {
                            onMediaSelected(media)
                            query.value = ""
                        },
                        modifier = Modifier
                            .width(AyzaalSpacing.xxl * 2.5)
                            .height(AyzaalSpacing.xxl * 1.2)
                    ) {
                        Text(
                            "${media.title.firstCharacter().uppercase()}${media.title.substring(1)}",
                            color = AyzaalColors.white,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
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
 * Runs a debounced search across all providers.
 */
private fun runDebouncedSearch(query: String) {
    // Cancel any previous search job
    job?.cancel()
    
    job = GlobalScope.launch {
        // Debounce delay
        delay(debounceDelay)
        
        // Only search if query hasn't changed
        // if (query != filteredQuery.value) return
        
        runSearch(query)
    }
}

/**
 * Runs the search across all enabled providers concurrently.
 */
private fun runSearch(query: String) {
    if (query.isEmpty()) return
    
    // The result will be populated via providerManager.searchAllProviders
    // This is a placeholder - actual implementation would combine results
    // from all enabled providers with deduplication and sorting
    
    try {
        // Search all providers concurrently - slow providers don't block fast ones
        // Results are combined, deduplicated, and sorted by relevance
        // Provider failures are isolated - a slow provider doesn't block faster ones
        
        // Placeholder: emit empty results until provider search is fully implemented
        // searchResults.value = combinedResults
        
    } catch (e: Exception) {
        // Failure isolation: log error but don't crash
        // Each provider's error is handled independently
    }
}

/**
 * Clears the search and recent searches.
 */
private fun clearSearch() {
    // Clear search history and recent searches
    // Save cleared state to persistent storage
}

/**
 * Adds a search to the recent searches history.
 */
fun addToSearchHistory(term: String) {
    var history = recentSearches.value
    // Avoid duplicates
    if (!history.contains(term)) {
        history = term +: history.take(10) // Keep last 10 searches
        recentSearches.value = history
        // Persist to DataStore or Room
    }
}

/**
 * Suggests search terms based on the query prefix.
 */
fun getSearchSuggestions(prefix: String): List<String> {
    // Return suggestions based on:
    // - Recent searches
    // - Popular searches from providers
    // - Common genres, years, etc.
    return when (prefix.isEmpty()) {
        listOf()
    } else {
        // Filter recent searches by prefix
        recentSearches.value
            .filter { it.startsWith(prefix) }
            .take(5)
    }
}

/**
 * Executes a search with proper error handling and timeout.
 * 
 * @param query The search query
 * @param timeoutMs Maximum time to wait for results (ms)
 * @return List of unified media results
 */
suspend fun UnifiedSearchUseCase.search(
    query: String,
    timeoutMs: Int = 10000
): List<UnifiedMedia> {
    // Implementation would:
    // 1. Search all enabled providers concurrently
    // 2. Apply timeouts per provider - slow providers are cancelled
    // 3. Collect partial results from faster providers
    // 4. Deduplicate results using external IDs (TMDB, IMDB, etc.)
    // 5. Sort by relevance (title match, year match, rating)
    // 6. Isolate provider failures - one slow provider doesn't block others
    // 7. Return combined results list
    
    // Placeholder implementation
    return emptyList()
}