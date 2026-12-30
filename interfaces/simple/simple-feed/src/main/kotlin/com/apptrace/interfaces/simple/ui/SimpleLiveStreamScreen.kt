package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleEmptySearchCard
import com.apptrace.interfaces.simple.composable.SimpleEndpointGroupCard
import com.apptrace.interfaces.simple.composable.SimpleFeedCard
import com.apptrace.interfaces.simple.model.SimpleStreamFilter
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleFormatters
import com.apptrace.interfaces.simple.util.SimplePreviewData

/**
 * Screen 1 of AppTrace Simple — Live Stream with tap-to-filter pills,
 * calm issue summary strip, inline expandable cards, Grouped Feed mode,
 * and Stitch-exact empty search state.
 */
@Composable
fun SimpleLiveStreamScreen(
    logs: List<NetworkLog>,
    events: List<TraceEvent>,
    palette: AppTracePalette,
    onInspectNetwork: (NetworkLog) -> Unit,
    onMock200: (NetworkLog) -> Unit,
    onCopyCurl: (NetworkLog) -> Unit,
    onOpenEvent: (TraceEvent) -> Unit,
    onRunCurl: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    topBarContent: (@Composable () -> Unit)? = null,
) {
    var searchVisible by rememberSaveable { mutableStateOf(value = false) }
    var searchQuery by rememberSaveable { mutableStateOf(value = "") }
    var activeFilter by rememberSaveable { mutableStateOf(value = SimpleStreamFilter.ALL) }
    var activeSubFilter by rememberSaveable { mutableStateOf(value = SimpleFormatters.SUB_FILTER_ALL) }
    var groupedMode by rememberSaveable { mutableStateOf(value = false) }
    var allExpanded by rememberSaveable { mutableStateOf(value = false) }
    val expandedCards = rememberSaveable(saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }
    val expandedGroups = rememberSaveable(saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }

    val allItems = remember(key1 = logs, key2 = events) {
        (logs.map(UnifiedFeedItem::Network) + events.map(UnifiedFeedItem::Event))
            .sortedByDescending { it.sortTimeMillis }
    }
    val filteredItems = remember(
        key1 = allItems,
        key2 = activeFilter,
        key3 = activeSubFilter to searchQuery,
    ) {
        SimpleFormatters.filterStream(
            items = allItems,
            filter = activeFilter,
            subFilter = activeSubFilter,
            query = searchQuery,
        )
    }
    val groupedItems = remember(key1 = filteredItems, key2 = groupedMode) {
        if (groupedMode) SimpleFormatters.groupByEndpoint(items = filteredItems) else emptyList()
    }
    val issueCounts = remember(key1 = logs, key2 = events) {
        SimpleFormatters.countIssues(logs = logs, events = events)
    }
    val eventSources = remember(key1 = events) {
        SimpleFormatters.eventSources(events = events)
    }
    val nowMillis = remember(key1 = allItems.size) { System.currentTimeMillis() }
    val hasActiveQueryOrFilter = searchQuery.isNotBlank() ||
        activeFilter != SimpleStreamFilter.ALL ||
        activeSubFilter != SimpleFormatters.SUB_FILTER_ALL

    val summaryParts = buildList {
        if (issueCounts.slowApiCount > 0) {
            add(stringResource(id = R.string.apptrace_simple_summary_slow_api, issueCounts.slowApiCount))
        }
        if (issueCounts.failedApiCount > 0) {
            add(stringResource(id = R.string.apptrace_simple_summary_failed_api, issueCounts.failedApiCount))
        }
        if (issueCounts.crashCount > 0) {
            add(stringResource(id = R.string.apptrace_simple_summary_crash, issueCounts.crashCount))
        }
        if (issueCounts.anrCount > 0) {
            add(stringResource(id = R.string.apptrace_simple_summary_anr, issueCounts.anrCount))
        }
    }
    val summaryMessage = if (groupedMode) {
        stringResource(id = R.string.apptrace_simple_grouped_label)
    } else if (summaryParts.isEmpty()) {
        stringResource(id = R.string.apptrace_simple_summary_normal)
    } else {
        stringResource(
            id = R.string.apptrace_simple_summary_issues,
            summaryParts.joinToString(separator = " & "),
        )
    }
    val summaryCountText = if (groupedMode) {
        stringResource(
            id = R.string.apptrace_simple_grouped_counts,
            filteredItems.size,
            groupedItems.size,
        )
    } else {
        stringResource(id = R.string.apptrace_simple_items_count, filteredItems.size)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding(),
    ) {
        // Minimal Top Header (or hidden when Top Navigation View renders brand header)
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(size = 10.dp)
                            .clip(shape = CircleShape)
                            .background(color = palette.success),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_live_title),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    SimpleCircularIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = stringResource(id = R.string.apptrace_simple_search_cd),
                        palette = palette,
                        containerColor = if (searchVisible) palette.primaryTint else palette.surfaceContainerLowest,
                        contentColor = if (searchVisible) palette.onPrimaryTint else palette.onSurface,
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                    )
                    SimpleCircularIconButton(
                        icon = Icons.Rounded.Workspaces,
                        contentDescription = stringResource(id = R.string.apptrace_simple_group_toggle_cd),
                        palette = palette,
                        containerColor = if (groupedMode) palette.primaryTint else palette.surfaceContainerLowest,
                        contentColor = if (groupedMode) palette.onPrimaryTint else palette.onSurface,
                        onClick = { groupedMode = !groupedMode },
                    )
                    SimpleCircularIconButton(
                        icon = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                        contentDescription = stringResource(id = R.string.apptrace_simple_expand_all_cd),
                        palette = palette,
                        onClick = {
                            val next = !allExpanded
                            allExpanded = next
                            if (groupedMode) {
                                groupedItems.forEach { group -> expandedGroups[group.key] = next }
                            } else {
                                filteredItems.forEach { item -> expandedCards[item.id] = next }
                            }
                        },
                    )
                    SimpleCircularIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(id = R.string.apptrace_simple_clear_cd),
                        palette = palette,
                        onClick = onClearClick,
                    )
                }
            }
        }

        if (topBarContent != null) {
            topBarContent()
            Spacer(modifier = Modifier.height(height = 10.dp))
        }

        // Collapsible Search Bar
        if (searchVisible || (!showHeader && searchQuery.isNotEmpty())) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
                    .clip(shape = CircleShape)
                    .background(color = palette.surfaceContainerLowest)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 18.dp),
                )
                Box(modifier = Modifier.weight(weight = 1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.apptrace_simple_search_hint),
                            fontSize = 14.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = palette.onSurface,
                        ),
                        cursorBrush = SolidColor(value = palette.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.apptrace_simple_clear_search_cd),
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier
                            .size(size = 18.dp)
                            .clickable { searchQuery = "" },
                    )
                }
            }
        }

        // Primary Filter Pills
        val filterPills = listOf(
            SimpleStreamFilter.ALL to R.string.apptrace_simple_filter_all,
            SimpleStreamFilter.HTTP to R.string.apptrace_simple_filter_http,
            SimpleStreamFilter.ISSUES to R.string.apptrace_simple_filter_issues,
            SimpleStreamFilter.EVENTS to R.string.apptrace_simple_filter_events,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
        ) {
            filterPills.forEach { (filter, labelRes) ->
                val selected = activeFilter == filter
                Surface(
                    onClick = {
                        activeFilter = filter
                        activeSubFilter = SimpleFormatters.SUB_FILTER_ALL
                    },
                    shape = CircleShape,
                    color = if (selected) palette.primary else palette.surfaceContainerLowest,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        if (filter == SimpleStreamFilter.ISSUES) {
                            Box(
                                modifier = Modifier
                                    .size(size = 8.dp)
                                    .clip(shape = CircleShape)
                                    .background(
                                        color = if (selected) palette.onPrimary else palette.error,
                                    ),
                            )
                        }
                        Text(
                            text = stringResource(id = labelRes),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Contextual Sub-Filter Strip
        val subOptions = when (activeFilter) {
            SimpleStreamFilter.HTTP -> AppTraceConstants.HTTP_METHODS
            SimpleStreamFilter.EVENTS -> if (eventSources.isNotEmpty()) {
                listOf(SimpleFormatters.SUB_FILTER_ALL) + eventSources
            } else {
                emptyList()
            }

            else -> emptyList()
        }
        if (subOptions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(state = rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
            ) {
                subOptions.forEach { option ->
                    val selected = activeSubFilter == option
                    val label = if (option == SimpleFormatters.SUB_FILTER_ALL) {
                        stringResource(id = R.string.apptrace_simple_filter_all)
                    } else {
                        option
                    }
                    Box(
                        modifier = Modifier
                            .clip(shape = CircleShape)
                            .background(
                                color = if (selected) palette.primaryTint else palette.surfaceContainerLow,
                            )
                            .clickable { activeSubFilter = option }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) palette.onPrimaryTint else palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Feed List
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = if (topBarContent != null) 32.dp else 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            item(key = "simple_summary_strip") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape = RoundedCornerShape(size = 20.dp))
                        .background(color = palette.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = summaryMessage,
                        fontSize = 14.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(end = 12.dp),
                    )
                    Text(
                        text = summaryCountText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "simple_empty_state") {
                    Spacer(modifier = Modifier.height(height = 20.dp))
                    if (allItems.isNotEmpty() && hasActiveQueryOrFilter) {
                        SimpleEmptySearchCard(
                            palette = palette,
                            onResetFilters = {
                                searchQuery = ""
                                activeFilter = SimpleStreamFilter.ALL
                                activeSubFilter = SimpleFormatters.SUB_FILTER_ALL
                            },
                            onRunCurl = onRunCurl,
                        )
                    } else {
                        CommonEmptyState(
                            icon = Icons.Rounded.Sensors,
                            title = stringResource(id = R.string.apptrace_simple_empty_title),
                            subtitle = stringResource(id = R.string.apptrace_simple_empty_subtitle),
                            palette = palette,
                        )
                    }
                }
            } else if (groupedMode) {
                itemsIndexed(
                    items = groupedItems,
                    key = { index, group -> "${group.key}_${group.items.firstOrNull()?.id ?: index}" },
                ) { _, group ->
                    val isExpanded = expandedGroups[group.key] == true
                    SimpleEndpointGroupCard(
                        group = group,
                        expanded = isExpanded,
                        palette = palette,
                        onToggleExpand = { expandedGroups[group.key] = !isExpanded },
                        onInspectNetwork = onInspectNetwork,
                        onOpenEvent = onOpenEvent,
                    )
                }
            } else {
                itemsIndexed(
                    items = filteredItems,
                    key = { index, item -> "${item.id}_$index" },
                ) { _, item ->
                    val isExpanded = expandedCards[item.id] == true
                    SimpleFeedCard(
                        item = item,
                        expanded = isExpanded,
                        nowMillis = nowMillis,
                        palette = palette,
                        onToggleExpand = { expandedCards[item.id] = !isExpanded },
                        onInspectNetwork = onInspectNetwork,
                        onMock200 = onMock200,
                        onCopyCurl = onCopyCurl,
                        onOpenEvent = onOpenEvent,
                    )
                }
            }
        }
    }
}

@Preview(name = "SimpleLiveStreamScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleLiveStreamScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLiveStreamScreen(
            logs = SimplePreviewData.logs,
            events = SimplePreviewData.events,
            palette = LocalAppTracePalette.current,
            onInspectNetwork = {},
            onMock200 = {},
            onCopyCurl = {},
            onOpenEvent = {},
            onRunCurl = {},
            onClearClick = {},
        )
    }
}

@Preview(name = "SimpleLiveStreamScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleLiveStreamScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleLiveStreamScreen(
            logs = SimplePreviewData.logs,
            events = SimplePreviewData.events,
            palette = LocalAppTracePalette.current,
            onInspectNetwork = {},
            onMock200 = {},
            onCopyCurl = {},
            onOpenEvent = {},
            onRunCurl = {},
            onClearClick = {},
        )
    }
}
