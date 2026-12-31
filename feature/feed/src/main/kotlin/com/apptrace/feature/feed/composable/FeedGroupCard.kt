package com.apptrace.feature.feed.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.feed.util.FeedGroup
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.feature.inspector.utils.PreviewSampleData

/**
 * Full-width expandable section representing a group of matching feed entries
 * (API calls by endpoint, events, crashes, or ANRs) when Feed grouping is enabled.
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
    modifier: Modifier = Modifier,
    expandedRowIds: Map<String, Boolean> = emptyMap(),
    onToggleRowExpand: ((String) -> Unit)? = null,
) {
    var maxVisibleCount by remember(key1 = group.key, key2 = isExpanded) {
        mutableIntStateOf(value = 10)
    }
    val visibleItems = remember(key1 = group.items, key2 = maxVisibleCount) {
        group.items.take(n = maxVisibleCount)
    }
    val remainingCount = group.items.size - visibleItems.size
    val unseenCount = remember(key1 = group.items, key2 = seenItemIds) {
        group.items.count { it.id !in seenItemIds }
    }

    val accentColor = when {
        group.isError -> palette.error
        group.isWarning -> palette.warning
        group.isInfo -> palette.info
        else -> palette.primary
    }
    val borderColor = when {
        group.isError -> palette.error.copy(alpha = 0.4f)
        group.isWarning -> palette.warning.copy(alpha = 0.4f)
        else -> palette.outlineVariant
    }
    val headerBg = when {
        group.isError -> palette.errorSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        group.isWarning -> palette.warningSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        group.isInfo -> palette.infoSoft.copy(alpha = if (palette.isDark) 0.45f else 0.6f)
        else -> palette.surfaceContainerLow
    }
    val pillBg = when {
        group.isError -> palette.error.copy(alpha = if (palette.isDark) 0.22f else 0.12f)
        group.isWarning -> palette.warning.copy(alpha = if (palette.isDark) 0.22f else 0.12f)
        group.isInfo -> palette.info.copy(alpha = if (palette.isDark) 0.22f else 0.12f)
        else -> palette.primary.copy(alpha = if (palette.isDark) 0.20f else 0.10f)
    }
    val latestTimestamp = when (val first = group.items.firstOrNull()) {
        is UnifiedFeedItem.Network -> first.log.requestTimeMillis
        is UnifiedFeedItem.Event -> first.event.timestampMillis
        null -> null
    }
    val countText = when (val first = group.items.firstOrNull()) {
        is UnifiedFeedItem.Network -> if (unseenCount > 0) {
            stringResource(
                id = R.string.apptrace_feed_group_calls_unseen,
                group.items.size,
                unseenCount,
            )
        } else {
            stringResource(id = R.string.apptrace_feed_group_calls, group.items.size)
        }

        is UnifiedFeedItem.Event -> when (first.event.type) {
            TraceEventType.EVENT -> if (unseenCount > 0) {
                stringResource(
                    id = R.string.apptrace_feed_group_events_unseen,
                    group.items.size,
                    unseenCount,
                )
            } else {
                stringResource(id = R.string.apptrace_feed_group_events, group.items.size)
            }

            TraceEventType.CRASH, TraceEventType.ANR -> if (unseenCount > 0) {
                stringResource(
                    id = R.string.apptrace_feed_group_crashes_unseen,
                    group.items.size,
                    unseenCount,
                )
            } else {
                stringResource(id = R.string.apptrace_feed_group_crashes, group.items.size)
            }
        }

        null -> "×${group.items.size}"
    }
    val statsBoxes = buildList {
        group.statsLabel?.takeIf { it.isNotBlank() }?.let { add(it) }
        latestTimestamp?.let {
            add(stringResource(id = R.string.apptrace_feed_group_latest, AppTraceFormat.time(it)))
        }
    }

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = borderColor.copy(alpha = 0.7f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(intrinsicSize = IntrinsicSize.Min)
                    .background(color = headerBg)
                    .clickable(onClick = onToggleExpanded),
            ) {
                Box(
                    modifier = Modifier
                        .width(width = 3.dp)
                        .fillMaxHeight()
                        .background(color = accentColor),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(start = 13.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = group.title,
                            color = when {
                                group.isError -> palette.error
                                group.isWarning -> palette.warning
                                else -> palette.onSurface
                            },
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(weight = 1f),
                        )

                        Icon(
                            imageVector = if (isExpanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = stringResource(id = R.string.apptrace_feed_toggle_details),
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }

                    if (group.host != null || !group.subtitle.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            when {
                                group.host != null -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                        modifier = Modifier.weight(weight = 1f),
                                    ) {
                                        Icon(
                                            imageVector = if (group.isHttps) {
                                                Icons.Rounded.Lock
                                            } else {
                                                Icons.Rounded.LockOpen
                                            },
                                            contentDescription = null,
                                            tint = if (group.isHttps) palette.info else palette.warning,
                                            modifier = Modifier.size(size = 12.dp),
                                        )
                                        Text(
                                            text = group.host,
                                            color = palette.onSurfaceVariant,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                !group.subtitle.isNullOrBlank() -> {
                                    Text(
                                        text = group.subtitle,
                                        color = palette.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(weight = 1f),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(size = 4.dp),
                            color = pillBg,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                if (unseenCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(size = 6.dp)
                                            .clip(shape = CircleShape)
                                            .background(color = palette.primary),
                                    )
                                }
                                Text(
                                    text = countText,
                                    color = accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }

                        group.secondaryLabel?.let { secondary ->
                            Surface(
                                shape = RoundedCornerShape(size = 4.dp),
                                color = palette.surface.copy(alpha = if (palette.isDark) 0.55f else 0.85f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = borderColor.copy(alpha = 0.6f),
                                ),
                            ) {
                                Text(
                                    text = secondary,
                                    color = accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (statsBoxes.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            statsBoxes.forEach { statText ->
                                Surface(
                                    shape = RoundedCornerShape(size = 4.dp),
                                    color = palette.surface.copy(alpha = if (palette.isDark) 0.55f else 0.85f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = borderColor.copy(alpha = 0.6f),
                                    ),
                                ) {
                                    Text(
                                        text = statText,
                                        color = palette.onSurfaceVariant,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isExpanded) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = borderColor.copy(alpha = 0.7f),
                )
                visibleItems.forEach { item ->
                    when (item) {
                        is UnifiedFeedItem.Network -> NetworkFeedCard(
                            log = item.log,
                            palette = palette,
                            isSeen = item.id in seenItemIds,
                            compact = compact,
                            isSelected = item.id in selectedFeedIds,
                            isExpanded = expandedRowIds[item.id] ?: false,
                            onClick = { onNetworkClick(item) },
                            onLongClick = { onItemLongClick(item) },
                            onToggleExpand = onToggleRowExpand?.let { toggle -> { toggle(item.id) } },
                        )

                        is UnifiedFeedItem.Event -> EventFeedCard(
                            event = item.event,
                            palette = palette,
                            isSeen = item.id in seenItemIds,
                            compact = compact,
                            isSelected = item.id in selectedFeedIds,
                            isExpanded = expandedRowIds[item.id] ?: false,
                            onClick = { onEventClick(item) },
                            onLongClick = { onItemLongClick(item) },
                            onToggleExpand = onToggleRowExpand?.let { toggle -> { toggle(item.id) } },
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
            HorizontalDivider(
                thickness = 1.dp,
                color = borderColor.copy(alpha = 0.7f),
            )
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
                title = "GET /v1/products",
                subtitle = "Latest: 200 • 128 ms",
                items = sample,
                isError = false,
                secondaryLabel = "200 OK",
                statsLabel = "Average: 128 ms",
                host = "api.example.com",
                isHttps = true,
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
                key = "NET:POST:/v2/auth/token",
                badge = "POST",
                title = "POST /v2/auth/token",
                subtitle = "Latest: 406 • 321 ms",
                items = sample,
                isError = true,
                secondaryLabel = "406 / 200",
                statsLabel = "Average: 240 ms",
                host = "api.example.com",
                isHttps = true,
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
