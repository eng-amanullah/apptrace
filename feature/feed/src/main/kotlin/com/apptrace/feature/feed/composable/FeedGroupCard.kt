package com.apptrace.feature.feed.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonExpandableGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.feed.util.FeedGroup
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.feature.inspector.utils.PreviewSampleData

/**
 * Expandable card representing a group of matching feed entries (API calls by endpoint,
 * events, crashes, or ANRs) when Feed grouping is enabled in Settings.
 * Fast, paginated expansion rendering for instant 60fps responsiveness.
 */
@Composable
internal fun FeedGroupCard(
    group: FeedGroup,
    isExpanded: Boolean,
    seenItemIds: Set<String>,
    selectedFeedIds: Set<String>,
    compact: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onNetworkClick: (UnifiedFeedItem.Network) -> Unit,
    onEventClick: (UnifiedFeedItem.Event) -> Unit,
    onItemLongClick: (UnifiedFeedItem) -> Unit,
) {
    var maxVisibleCount by remember(key1 = group.key, key2 = isExpanded) {
        mutableIntStateOf(value = 10)
    }
    val visibleItems = remember(key1 = group.items, key2 = maxVisibleCount) {
        group.items.take(n = maxVisibleCount)
    }
    val remainingCount = group.items.size - visibleItems.size
    val accentColor = if (group.isError) palette.error else palette.primary

    CommonExpandableGroupCard(
        title = group.title,
        badgeLabel = group.badge,
        subtitle = group.subtitle,
        countLabel = "×${group.items.size}",
        isExpanded = isExpanded,
        highlighted = group.isError,
        accentColor = accentColor,
        palette = palette,
        onToggleExpanded = onToggleExpanded,
    ) {
        visibleItems.forEachIndexed { index, item ->
            when (item) {
                is UnifiedFeedItem.Network -> NetworkFeedCard(
                    log = item.log,
                    palette = palette,
                    isSeen = item.id in seenItemIds,
                    compact = compact,
                    isSelected = item.id in selectedFeedIds,
                    onClick = { onNetworkClick(item) },
                    onLongClick = { onItemLongClick(item) },
                )

                is UnifiedFeedItem.Event -> EventFeedCard(
                    event = item.event,
                    palette = palette,
                    isSeen = item.id in seenItemIds,
                    compact = compact,
                    isSelected = item.id in selectedFeedIds,
                    onClick = { onEventClick(item) },
                    onLongClick = { onItemLongClick(item) },
                )
            }
            if (index < visibleItems.lastIndex || remainingCount > 0) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }

        if (remainingCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { maxVisibleCount += group.items.size }
                    .padding(vertical = 10.dp),
            ) {
                Text(
                    text = "Show remaining $remainingCount items…",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                )
            }
        }
    }
}

@Preview(name = "FeedGroupCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun FeedGroupCardCollapsedPreview() {
    val sample = PreviewSampleData.state(themeMode = AppTraceThemeMode.LIGHT).unifiedItems.take(2)
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeedGroupCard(
            group = FeedGroup(
                key = "NET:GET:/v1/products",
                badge = "GET",
                title = "/v1/products",
                subtitle = "Latest: 200 • 128 ms",
                items = sample,
                isError = false,
            ),
            isExpanded = false,
            seenItemIds = emptySet(),
            selectedFeedIds = emptySet(),
            compact = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onNetworkClick = {},
            onEventClick = {},
            onItemLongClick = {},
        )
    }
}

@Preview(name = "FeedGroupCard — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun FeedGroupCardExpandedPreview() {
    val sample = PreviewSampleData.state(themeMode = AppTraceThemeMode.DARK).unifiedItems.take(2)
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FeedGroupCard(
            group = FeedGroup(
                key = "NET:GET:/v1/products",
                badge = "GET",
                title = "/v1/products",
                subtitle = "Latest: 200 • 128 ms",
                items = sample,
                isError = false,
            ),
            isExpanded = true,
            seenItemIds = emptySet(),
            selectedFeedIds = emptySet(),
            compact = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onNetworkClick = {},
            onEventClick = {},
            onItemLongClick = {},
        )
    }
}
