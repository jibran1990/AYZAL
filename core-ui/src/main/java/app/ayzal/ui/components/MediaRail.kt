package app.ayzal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ayzal.core.model.UnifiedMedia
import app.ayzal.ui.theme.AyzalColors

/**
 * Shared rail chrome: section header, inline loading / error / stale-cache notices, and content.
 * Errors stay inside the rail so one failing provider never breaks the Home screen.
 */
@Composable
fun RailContainer(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    loading: Boolean = false,
    error: String? = null,
    fromStaleCache: Boolean = false,
    onRetry: (() -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            actionLabel = actionLabel,
            onAction = onAction,
        )
        when {
            loading -> RailSkeleton()
            error != null && fromStaleCache -> {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Showing cached results — refresh failed", color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
                    if (onRetry != null) {
                        Spacer(Modifier.width(8.dp))
                        FocusableScale(onClick = onRetry) {
                            Text("Retry", color = AyzalColors.Red, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(4.dp))
                        }
                    }
                }
                content()
            }
            error != null -> {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ErrorView(message = error, onRetry = onRetry)
                }
            }
            else -> content()
        }
    }
}

/** Horizontal row of standard poster cards. */
@Composable
fun MediaRail(
    title: String,
    items: List<UnifiedMedia>,
    onItemClick: (UnifiedMedia) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    loading: Boolean = false,
    error: String? = null,
    fromStaleCache: Boolean = false,
    onRetry: (() -> Unit)? = null,
    hasMore: Boolean = false,
    loadingMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
    itemSubtitle: ((UnifiedMedia) -> String?)? = null,
) {
    RailContainer(
        title = title,
        subtitle = subtitle,
        loading = loading,
        error = error,
        fromStaleCache = fromStaleCache,
        onRetry = onRetry,
        modifier = modifier,
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { "${it.providerId}|${it.id}" }) { media ->
                MediaCard(
                    media = media,
                    onClick = { onItemClick(media) },
                    subtitleText = itemSubtitle?.invoke(media),
                )
            }
            if (hasMore && onLoadMore != null) {
                item(key = "load-more") {
                    LoadMoreCard(loading = loadingMore, onClick = onLoadMore)
                }
            }
            if (items.isEmpty() && !hasMore) {
                item(key = "empty") {
                    Text(
                        text = "Nothing here yet",
                        color = AyzalColors.Dim,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 4.dp, top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun LoadMoreCard(loading: Boolean, onClick: () -> Unit) {
    FocusableScale(onClick = onClick, enabled = !loading, shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
        Column(
            modifier = Modifier
                .width(110.dp)
                .height(160.dp)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                androidx.compose.material3.CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 2.dp, modifier = Modifier.width(24.dp).height(24.dp))
            } else {
                Text("＋", color = AyzalColors.White, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text("Load more", color = AyzalColors.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Placeholder rail shown while a page is loading. */
@Composable
fun RailSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(4) {
            Column(modifier = Modifier.width(128.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .background(AyzalColors.Card, androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(12.dp)
                        .background(AyzalColors.Card, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}
