package com.ayzal.feature.catalogue

import android.content.Context
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.catalogue.engine.CatalogueEngine
import com.ayzal.catalogue.model.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayzal.ui.netflix.components.*
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Netflix-style home catalogue screen with 21 automatically populated sections.
 * 
 * Sections:
 * 1. Featured for You
 * 2. Trending in India
 * 3. Trending Worldwide
 * 4. Popular Indian Movies
 * 5. Popular Indian Series
 * 6. Latest Indian Releases
 * 7. Hindi Movies & Series
 * 8. Telugu Movies & Series
 * 9. Tamil Movies & Series
 * 10. Malayalam Movies & Series
 * 11. Kannada Movies & Series
 * 12. International Movies
 * 13. International Series
 * 14. Hollywood Hits
 * 15. Korean Dramas
 * 16. Anime & Animation
 * 17. Top Rated Movies
 * 18. Top Rated Series
 * 19. Recently Added
 * 20. Continue Watching
 * 21. Recommended for You
 */
@Composable
fun CatalogueHomeScreen(
    catalogueEngine: CatalogueEngine,
    onMediaClick: (UnifiedMedia) -> Unit,
    onPlayTrailer: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    val sections by catalogueEngine.homeSections.collectAsState()
    val isLoading by catalogueEngine.isLoading.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AyzalColors.Black)
            .verticalScroll(rememberScrollState())
    ) {
        // Hero Banner Section
        item {
            NetflixHeroBanner(
                media = null, // Will be populated from Featured for You section
                onPlay = onPlayTrailer,
                onMyList = { },
                onInfo = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AyzalSpacing.xxl * 8)
            )
        }

        Spacer(modifier = Modifier.height(AyzalSpacing.md))

        // Content Sections
        sections.forEach { section ->
            if (section.isEnabled) {
                SectionHeader(
                    title = section.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AyzalSpacing.md)
                )

                Spacer(modifier = Modifier.height(AyzalSpacing.sm))

                // Content rail for this section
                CatalogueContentRail(
                    section = section,
                    catalogueEngine = catalogueEngine,
                    onMediaClick = onMediaClick,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(AyzalSpacing.md))
            }
        }

        // Bottom padding for navigation
        Spacer(modifier = Modifier.height(AyzalSpacing.xxl * 2))
    }
}

/**
 * Catalogue content rail showing items from a specific section.
 */
@Composable
fun CatalogueContentRail(
    section: HomeCatalogueSection,
    catalogueEngine: CatalogueEngine,
    onMediaClick: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    val items by remember {
        mutableStateOf<List<UnifiedMedia>>(emptyList())
    }
    val isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(section) {
        isLoading = true
        val catalogueItems = catalogueEngine.getSectionItems(section, page = 1, pageSize = section.maxItems)
        val unifiedMedia = catalogueItems.map { ci ->
            UnifiedMedia(
                id = ci.id,
                title = ci.title,
                poster = ci.posterUrl,
                background = ci.backdropUrl,
                description = ci.synopsis,
                releaseYear = ci.releaseYear,
                genres = ci.genres,
                rating = ci.rating,
                mediaType = ci.mediaType,
                providerId = ci.providerId,
                externalIds = ci.externalIds
            )
        }
        items.value = unifiedMedia
        isLoading = false
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (isLoading) {
            NetflixSkeletonCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AyzalSpacing.xxl * 2)
            )
        } else if (items.isEmpty()) {
            Text(
                text = "No content available",
                style = AyzalTypography.body2,
                color = AyzalColors.mutedText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AyzalSpacing.md)
            )
        } else {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AyzalSpacing.s),
                horizontalArrangement = Arrangement.spacedBy(AyzalSpacing.s)
            ) {
                items(items) { media ->
                    NetflixContentCard(
                        media = media,
                        onClick = { onMediaClick(media) },
                        modifier = Modifier
                            .width(AyzalSpacing.xxl * 2)
                            .height(AyzalSpacing.xxl * 3)
                    )
                }
            }
        }
    }
}

/**
 * Catalogue search screen with filters.
 */
@Composable
fun CatalogueSearchScreen(
    catalogueEngine: CatalogueEngine,
    onMediaClick: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var minRating by remember { mutableStateOf<Float?>(null) }
    var results by remember { mutableStateOf<List<UnifiedMedia>>(emptyList()) }
    val isLoading by catalogueEngine.isLoading.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AyzalColors.Black)
            .padding(AyzalSpacing.md)
    ) {
        // Search bar
        NetflixSearchBar(
            query = query,
            onQueryChange = { query = it },
            onSearchClick = { },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AyzalSpacing.md)
        )

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = AyzalSpacing.md)
        ) {
            val genres = listOf("Action", "Drama", "Comedy", "Horror", "Romance", "Sci-Fi", "Thriller")
            genres.forEach { genre ->
                val isSelected = selectedGenre == genre
                Button(
                    onClick = { selectedGenre = if (isSelected) null else genre },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) AyzalColors.accentRed else AyzalColors.cardBackground,
                        contentColor = if (isSelected) AyzalColors.black else AyzalColors.white
                    ),
                    shape = RoundedCornerShape(AyzalSpacing.xs)
                ) {
                    Text(
                        text = genre,
                        style = AyzalTypography.caption,
                        color = if (isSelected) AyzalColors.black else AyzalColors.white
                    )
                }
            }
        }

        // Results
        if (isLoading) {
            Spacer(modifier = Modifier.height(AyzalSpacing.xxl * 3))
            NetflixSkeletonCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AyzalSpacing.xxl * 3)
            )
        } else if (results.isNotEmpty()) {
            Text(
                text = "${results.size} results",
                style = AyzalTypography.body2,
                color = AyzalColors.secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AyzalSpacing.sm)
            )

            NetflixContentGrid(
                items = results,
                onItemClick = onMediaClick,
                columns = 3,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (query.isNotEmpty()) {
            NetflixEmptyState(
                title = "No results found",
                subtitle = "Try searching for something else"
            )
        }
    }
}

/**
 * Catalogue grid layout for search results.
 */
@Composable
fun CatalogueContentGrid(
    items: List<UnifiedMedia>,
    onItemClick: (UnifiedMedia) -> Unit,
    columns: Int = 3,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.GridCells.Fixed(columns),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AyzalSpacing.s),
        verticalArrangement = Arrangement.spacedBy(AyzalSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(AyzalSpacing.s)
    ) {
        items(items) { media ->
            NetflixContentCard(
                media = media,
                onClick = { onMediaClick(media) },
                modifier = Modifier
                    .width(AyzalSpacing.xxl * 2)
                    .height(AyzalSpacing.xxl * 3)
            )
        }
    }
}