package com.apptrace.feature.feed.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonFeedListShimmer
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSelectionBar
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.feed.composable.EventFeedCard
import com.apptrace.feature.feed.composable.EventSourceFilterRow
import com.apptrace.feature.feed.composable.FeedGroupCard
import com.apptrace.feature.feed.composable.FeedMethodFilterRow
import com.apptrace.feature.feed.composable.FeedStatusStrip
import com.apptrace.feature.feed.composable.NetworkFeedCard
import com.apptrace.feature.feed.contract.FeedEvent
import com.apptrace.feature.feed.contract.FeedState
import com.apptrace.feature.feed.util.EVENT_SOURCE_ALL
import com.apptrace.feature.feed.util.buildCacheSummaryLines
import com.apptrace.feature.feed.util.buildEventSources
import com.apptrace.feature.feed.util.eventMatchesSource
import com.apptrace.feature.feed.util.eventSourceCounts
import com.apptrace.feature.feed.util.groupFeedItems
import com.apptrace.feature.inspector.mvi.FeedFilter
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Feed tab.
 * Receives [FeedState] and emits [FeedEvent] / [InspectorIntent].
 */
@Composable
fun FeedContent(
    state: InspectorState,
    uiState: FeedState,
    palette: AppTracePalette,
    methodCount: (String) -> Int,
    onEvent: (event: FeedEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pages = InspectorState.FEED_PAGES
    val pagerState = rememberPagerState(
        initialPage = state.activeFeedPageIndex,
        pageCount = { pages.size },
    )
    val methodChipRowState = rememberLazyListState()
    val eventSourceChipRowState = rememberLazyListState()
    val listStates = listOf(
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
    )
    val expandedGroups = rememberSaveable(saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }
    val expandedRowIds = rememberSaveable(saver = SaveableBooleanMap.saver) {
        mutableStateMapOf()
    }
    var activeEventSource by rememberSaveable { mutableStateOf(value = EVENT_SOURCE_ALL) }
    var onlyUnseen by rememberSaveable { mutableStateOf(value = false) }
    var selectedFeedIds by rememberSaveable { mutableStateOf(value = emptySet<String>()) }
    val eventTabEvents = remember(key1 = state.events) {
        state.events.filter { it.type == TraceEventType.EVENT }
    }
    val sourceCounts = remember(key1 = eventTabEvents) {
        eventSourceCounts(events = eventTabEvents)
    }
    val eventSources = remember(key1 = sourceCounts) {
        buildEventSources(counts = sourceCounts)
    }
    LaunchedEffect(key1 = eventSources) {
        if (activeEventSource != EVENT_SOURCE_ALL && activeEventSource !in eventSources) {
            activeEventSource = EVENT_SOURCE_ALL
        }
    }
    var showDeleteConfirm by remember { mutableStateOf(value = false) }
    val validFeedIds = remember(key1 = state.logs, key2 = state.events) {
        state.unifiedItems.map { it.id }.toSet()
    }
    LaunchedEffect(key1 = validFeedIds) {
        if (selectedFeedIds.isNotEmpty()) {
            val pruned = selectedFeedIds.intersect(other = validFeedIds)
            if (pruned.size != selectedFeedIds.size) {
                selectedFeedIds = pruned
                if (pruned.isEmpty()) {
                    showDeleteConfirm = false
                }
            }
        }
    }
    val inSelectionMode = selectedFeedIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedFeedIds = emptySet()
    }
    val currentPageSpec = pages[pagerState.currentPage]
    val currentPageBaseItems = state.filteredItemsFor(spec = currentPageSpec)
    val currentPageSourceItems = remember(
        currentPageBaseItems,
        currentPageSpec.filter,
        activeEventSource,
    ) {
        if (currentPageSpec.filter == FeedFilter.EVENT && activeEventSource != "ALL") {
            currentPageBaseItems.filter { item ->
                item is UnifiedFeedItem.Event && eventMatchesSource(event = item.event, source = activeEventSource)
            }
        } else {
            currentPageBaseItems
        }
    }
    val currentPageUnseenIds = remember(key1 = currentPageSourceItems, key2 = state.seenItemIds) {
        currentPageSourceItems.map { it.id }.filter { it !in state.seenItemIds }.toSet()
    }
    val currentPageFilteredItems = remember(
        currentPageSourceItems,
        onlyUnseen,
        state.seenItemIds,
    ) {
        currentPageSourceItems.filter { item ->
            !onlyUnseen || item.id !in state.seenItemIds
        }
    }
    val feedSettings = state.settings
    val anyGroupingEnabled = feedSettings.groupHttpItemsEnabled ||
        feedSettings.groupEventItemsEnabled ||
        feedSettings.groupCrashItemsEnabled ||
        feedSettings.groupAnrItemsEnabled
    val currentExpandableRowIds = remember(key1 = currentPageFilteredItems) {
        currentPageFilteredItems.filter { hasInlinePreview(item = it) }.map { it.id }
    }
    val currentGroupKeys = remember(
        currentPageFilteredItems,
        anyGroupingEnabled,
        feedSettings.groupHttpItemsEnabled,
        feedSettings.groupEventItemsEnabled,
        feedSettings.groupCrashItemsEnabled,
        feedSettings.groupAnrItemsEnabled,
    ) {
        if (anyGroupingEnabled) {
            groupFeedItems(
                items = currentPageFilteredItems,
                groupHttp = feedSettings.groupHttpItemsEnabled,
                groupEvents = feedSettings.groupEventItemsEnabled,
                groupCrashes = feedSettings.groupCrashItemsEnabled,
                groupAnrs = feedSettings.groupAnrItemsEnabled,
            ).filter { it.isGrouped }.map { it.key }
        } else {
            emptyList()
        }
    }
    val showExpandAll = if (anyGroupingEnabled) {
        currentGroupKeys.isNotEmpty()
    } else {
        currentExpandableRowIds.isNotEmpty()
    }
    val anyExpanded = if (anyGroupingEnabled) {
        currentGroupKeys.any { expandedGroups[it] == true }
    } else {
        currentExpandableRowIds.any { expandedRowIds[it] == true }
    }

    LaunchedEffect(key1 = pagerState.settledPage) {
        onIntent(InspectorIntent.SelectFeedPage(pageIndex = pagerState.settledPage))
    }

    LaunchedEffect(key1 = pagerState.currentPage) {
        if (selectedFeedIds.isNotEmpty() || showDeleteConfirm) {
            selectedFeedIds = emptySet()
            showDeleteConfirm = false
        }
    }

    LaunchedEffect(key1 = state.activeFeedPageIndex) {
        if (pagerState.settledPage != state.activeFeedPageIndex && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(page = state.activeFeedPageIndex)
        }
    }

    val totalCount = state.logs.size + state.events.size

    val chips = listOf(
        Triple(
            first = FeedFilter.ALL,
            second = stringResource(id = R.string.apptrace_filter_all),
            third = totalCount,
        ),
        Triple(
            first = FeedFilter.HTTP,
            second = stringResource(id = R.string.apptrace_filter_http),
            third = state.logs.size,
        ),
        Triple(
            first = FeedFilter.CRASH,
            second = stringResource(id = R.string.apptrace_filter_crashes),
            third = state.crashCount,
        ),
        Triple(
            first = FeedFilter.ANR,
            second = stringResource(id = R.string.apptrace_filter_anr),
            third = state.anrCount,
        ),
        Triple(
            first = FeedFilter.EVENT,
            second = stringResource(id = R.string.apptrace_filter_events),
            third = state.eventCount,
        ),
    )

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_feed_title),
        palette = palette,
        showTopBar = false,
        showScrollbar = false,
        showScrollJumpControls = true,
        listState = listStates[pagerState.currentPage.coerceIn(0, 4)],
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.background)
            ) {
                if (!inSelectionMode) {
                    CommonTabBar(
                        tabs = chips.map { (_, label, count) ->
                            CommonTabItem(label = label, count = count)
                        },
                        selectedIndex = state.activeFilter.ordinal,
                        palette = palette,
                        onTabSelected = { ordinal ->
                            val filter = chips[ordinal].first
                            val idx = InspectorState.pageIndexFor(filter = filter)
                            onIntent(InspectorIntent.SelectFeedPage(pageIndex = idx))
                            scope.launch { pagerState.scrollToPage(page = idx) }
                        },
                    )
                }

                if (inSelectionMode) {
                    val allIds = currentPageFilteredItems.map { it.id }.toSet()
                    val allSelected =
                        allIds.isNotEmpty() && selectedFeedIds.containsAll(elements = allIds)
                    CommonSelectionBar(
                        selectedCount = selectedFeedIds.size,
                        allSelected = allSelected,
                        palette = palette,
                        onToggleSelectAll = {
                            selectedFeedIds = if (allSelected) emptySet() else allIds
                        },
                        onDeleteClick = { showDeleteConfirm = true },
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                } else if (state.activeFilter == FeedFilter.HTTP) {
                    FeedMethodFilterRow(
                        methods = InspectorState.HTTP_METHODS,
                        activeMethod = state.activeHttpMethod,
                        listState = methodChipRowState,
                        palette = palette,
                        methodCount = methodCount,
                        onSelectMethod = { method ->
                            onIntent(InspectorIntent.SelectHttpMethod(method = method))
                        },
                    )
                } else if (state.activeFilter == FeedFilter.EVENT) {
                    EventSourceFilterRow(
                        sources = eventSources,
                        activeSource = activeEventSource,
                        listState = eventSourceChipRowState,
                        palette = palette,
                        sourceCount = { src ->
                            if (src == EVENT_SOURCE_ALL) {
                                eventTabEvents.size
                            } else {
                                eventTabEvents.count { event -> eventMatchesSource(event = event, source = src) }
                            }
                        },
                        onSelectSource = { source -> activeEventSource = source },
                    )
                }

                val canGroupCurrentPage = remember(key1 = currentPageFilteredItems) {
                    groupFeedItems(
                        items = currentPageFilteredItems,
                        groupHttp = true,
                        groupEvents = true,
                        groupCrashes = true,
                        groupAnrs = true,
                    ).any { it.isGrouped }
                }

                if (!inSelectionMode) {
                    FeedStatusStrip(
                        unseenCount = currentPageUnseenIds.size,
                        anyExpanded = anyExpanded,
                        showExpandAll = showExpandAll,
                        isCompact = feedSettings.compactFeedEnabled,
                        isGrouped = anyGroupingEnabled,
                        onlyUnseen = onlyUnseen,
                        hasEntries = currentPageFilteredItems.isNotEmpty(),
                        canGroup = canGroupCurrentPage,
                        palette = palette,
                        onToggleExpandAll = {
                            val expandTarget = !anyExpanded
                            if (anyGroupingEnabled) {
                                currentGroupKeys.forEach { key ->
                                    expandedGroups[key] = expandTarget
                                }
                            } else {
                                currentExpandableRowIds.forEach { id ->
                                    expandedRowIds[id] = expandTarget
                                }
                            }
                        },
                        onToggleCompact = {
                            onIntent(
                                InspectorIntent.UpdateSettings { current ->
                                    current.copy(compactFeedEnabled = !current.compactFeedEnabled)
                                },
                            )
                        },
                        onToggleGrouped = {
                            val target = !anyGroupingEnabled
                            onIntent(
                                InspectorIntent.UpdateSettings { current ->
                                    current.copy(
                                        groupHttpItemsEnabled = target,
                                        groupEventItemsEnabled = target,
                                        groupCrashItemsEnabled = target,
                                        groupAnrItemsEnabled = target,
                                    )
                                },
                            )
                        },
                        onToggleUnseenOnly = { onlyUnseen = !onlyUnseen },
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { pageIndex ->
                val rawItems = state.filteredItemsFor(spec = pages[pageIndex])
                val pageFilter = pages[pageIndex].filter
                val items = remember(
                    rawItems,
                    pageFilter,
                    activeEventSource,
                    onlyUnseen,
                    state.seenItemIds,
                ) {
                    val sourceFiltered = if (pageFilter == FeedFilter.EVENT && activeEventSource != "ALL") {
                        rawItems.filter { item ->
                            item is UnifiedFeedItem.Event && eventMatchesSource(event = item.event, source = activeEventSource)
                        }
                    } else {
                        rawItems
                    }
                    sourceFiltered.filter { item ->
                        !onlyUnseen || item.id !in state.seenItemIds
                    }
                }
                val listState = listStates[pageIndex]
                LaunchedEffect(
                    pageIndex,
                    state.feedSearch,
                    state.activeHttpMethod,
                    activeEventSource,
                    onlyUnseen,
                ) {
                    onEvent(FeedEvent.ResetPagination(pageIndex = pageIndex))
                }
                val visibleCount =
                    uiState.pageVisibleCounts[pageIndex] ?: FeedViewModel.DEFAULT_PAGE_SIZE
                val pagedItems =
                    remember(key1 = items, key2 = visibleCount) { items.take(n = visibleCount) }
                val firstItemId = pagedItems.firstOrNull()?.id
                var userScrolledAway by rememberSaveable(pageIndex) { mutableStateOf(value = false) }
                LaunchedEffect(
                    key1 = listState.isScrollInProgress,
                    key2 = remember { derivedStateOf { listState.firstVisibleItemIndex } },
                ) {
                    if (listState.firstVisibleItemIndex == 0) {
                        userScrolledAway = false
                    } else if (listState.isScrollInProgress) {
                        userScrolledAway = true
                    }
                }
                LaunchedEffect(key1 = firstItemId) {
                    if (firstItemId != null && !userScrolledAway) {
                        listState.scrollToItem(index = 0)
                    }
                }
                val shouldLoadMore by remember(
                    key1 = listState,
                    key2 = pagedItems.size,
                    key3 = items.size,
                ) {
                    derivedStateOf {
                        val lastVisible =
                            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        pagedItems.size < items.size && lastVisible >= pagedItems.size - 3
                    }
                }
                LaunchedEffect(key1 = shouldLoadMore) {
                    if (shouldLoadMore) {
                        onEvent(
                            FeedEvent.LoadMore(
                                pageIndex = pageIndex,
                                totalCount = items.size,
                            ),
                        )
                    }
                }

                if (items.isEmpty() && state.isFeedLoading) {
                    CommonFeedListShimmer(palette = palette)
                } else if (items.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.surface)
                            .padding(all = 24.dp),
                    ) {
                        CommonEmptyState(
                            icon = Icons.Rounded.SwapVert,
                            title = stringResource(id = R.string.apptrace_no_matching_actions),
                            subtitle = if (state.feedSearch.isNotBlank() || onlyUnseen) {
                                stringResource(id = R.string.apptrace_feed_empty_filtered_subtitle)
                            } else {
                                stringResource(id = R.string.apptrace_feed_empty_default_subtitle)
                            },
                            palette = palette,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    val groupedItems = remember(
                        pagedItems,
                        anyGroupingEnabled,
                        feedSettings.groupHttpItemsEnabled,
                        feedSettings.groupEventItemsEnabled,
                        feedSettings.groupCrashItemsEnabled,
                        feedSettings.groupAnrItemsEnabled,
                    ) {
                        if (anyGroupingEnabled) {
                            groupFeedItems(
                                items = pagedItems,
                                groupHttp = feedSettings.groupHttpItemsEnabled,
                                groupEvents = feedSettings.groupEventItemsEnabled,
                                groupCrashes = feedSettings.groupCrashItemsEnabled,
                                groupAnrs = feedSettings.groupAnrItemsEnabled,
                            )
                        } else {
                            emptyList()
                        }
                    }
                    LazyColumn(
                        state = listState,
                        contentPadding = if (anyGroupingEnabled) {
                            PaddingValues(vertical = 8.dp)
                        } else {
                            PaddingValues(all = 0.dp)
                        },
                        verticalArrangement = if (anyGroupingEnabled) {
                            Arrangement.spacedBy(space = 8.dp)
                        } else {
                            Arrangement.Top
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                color = if (anyGroupingEnabled) palette.background else palette.surface,
                            )
                            .verticalLazyScrollbar(
                                state = listState,
                                color = palette.primary,
                                alignEnd = true,
                            ),
                    ) {
                        if (anyGroupingEnabled) {
                            itemsIndexed(
                                items = groupedItems,
                                key = { index, group -> "${group.key}_${group.items.firstOrNull()?.id ?: index}" },
                            ) { _, group ->
                                if (!group.isGrouped) {
                                    val single = group.items.firstOrNull() ?: return@itemsIndexed
                                    when (single) {
                                        is UnifiedFeedItem.Network -> NetworkFeedCard(
                                            log = single.log,
                                            palette = palette,
                                            isSeen = single.id in state.seenItemIds,
                                            compact = feedSettings.compactFeedEnabled,
                                            isSelected = single.id in selectedFeedIds,
                                            isExpanded = expandedRowIds[single.id] ?: false,
                                            onClick = {
                                                if (inSelectionMode) {
                                                    selectedFeedIds = toggleSelection(selectedFeedIds, single.id)
                                                } else {
                                                    onEvent(
                                                        FeedEvent.OpenNetwork(
                                                            log = single.log,
                                                            onIntent = onIntent,
                                                        ),
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                selectedFeedIds = toggleSelection(selectedFeedIds, single.id)
                                            },
                                            onToggleExpand = {
                                                expandedRowIds[single.id] = !(expandedRowIds[single.id] ?: false)
                                            },
                                        )

                                        is UnifiedFeedItem.Event -> EventFeedCard(
                                            event = single.event,
                                            palette = palette,
                                            isSeen = single.id in state.seenItemIds,
                                            compact = feedSettings.compactFeedEnabled,
                                            isSelected = single.id in selectedFeedIds,
                                            isExpanded = expandedRowIds[single.id] ?: false,
                                            onClick = {
                                                if (inSelectionMode) {
                                                    selectedFeedIds = toggleSelection(selectedFeedIds, single.id)
                                                } else {
                                                    onEvent(
                                                        FeedEvent.OpenEvent(
                                                            event = single.event,
                                                            onIntent = onIntent,
                                                        ),
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                selectedFeedIds = toggleSelection(selectedFeedIds, single.id)
                                            },
                                            onToggleExpand = {
                                                expandedRowIds[single.id] = !(expandedRowIds[single.id] ?: false)
                                            },
                                        )
                                    }
                                } else {
                                    val isExpanded = expandedGroups[group.key] ?: false
                                    FeedGroupCard(
                                        group = group,
                                        isExpanded = isExpanded,
                                        seenItemIds = state.seenItemIds,
                                        selectedFeedIds = selectedFeedIds,
                                        compact = feedSettings.compactFeedEnabled,
                                        palette = palette,
                                        expandedRowIds = expandedRowIds,
                                        onToggleExpanded = {
                                            expandedGroups[group.key] = !isExpanded
                                        },
                                        onToggleRowExpand = { id ->
                                            expandedRowIds[id] = !(expandedRowIds[id] ?: false)
                                        },
                                        onNetworkClick = { item ->
                                            if (inSelectionMode) {
                                                selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                            } else {
                                                onEvent(
                                                    FeedEvent.OpenNetwork(
                                                        log = item.log,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        },
                                        onEventClick = { item ->
                                            if (inSelectionMode) {
                                                selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                            } else {
                                                onEvent(
                                                    FeedEvent.OpenEvent(
                                                        event = item.event,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        },
                                        onItemLongClick = { item ->
                                            selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                        },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = pagedItems,
                                key = { index, item -> "${item.id}_$index" },
                            ) { _, item ->
                                when (item) {
                                    is UnifiedFeedItem.Network -> NetworkFeedCard(
                                        log = item.log,
                                        palette = palette,
                                        isSeen = item.id in state.seenItemIds,
                                        compact = feedSettings.compactFeedEnabled,
                                        isSelected = item.id in selectedFeedIds,
                                        isExpanded = expandedRowIds[item.id] ?: false,
                                        onClick = {
                                            if (inSelectionMode) {
                                                selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                            } else {
                                                onEvent(
                                                    FeedEvent.OpenNetwork(
                                                        log = item.log,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                        },
                                        onToggleExpand = {
                                            expandedRowIds[item.id] = !(expandedRowIds[item.id] ?: false)
                                        },
                                    )

                                    is UnifiedFeedItem.Event -> EventFeedCard(
                                        event = item.event,
                                        palette = palette,
                                        isSeen = item.id in state.seenItemIds,
                                        compact = feedSettings.compactFeedEnabled,
                                        isSelected = item.id in selectedFeedIds,
                                        isExpanded = expandedRowIds[item.id] ?: false,
                                        onClick = {
                                            if (inSelectionMode) {
                                                selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                            } else {
                                                onEvent(
                                                    FeedEvent.OpenEvent(
                                                        event = item.event,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            selectedFeedIds = toggleSelection(selectedFeedIds, item.id)
                                        },
                                        onToggleExpand = {
                                            expandedRowIds[item.id] = !(expandedRowIds[item.id] ?: false)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showDeleteConfirm && selectedFeedIds.isNotEmpty()) {
            val count = selectedFeedIds.size
            val itemWord = stringResource(
                id = if (count == 1) R.string.apptrace_item_singular else R.string.apptrace_item_plural,
            )
            val entryWord = stringResource(
                id = if (count == 1) R.string.apptrace_entry_singular else R.string.apptrace_entry_plural,
            )
            DeleteConfirmBottomSheet(
                title = stringResource(id = R.string.apptrace_feed_delete_selected_title, count, itemWord),
                message = stringResource(id = R.string.apptrace_feed_delete_selected_message, entryWord),
                palette = palette,
                onConfirm = {
                    val logIds = selectedFeedIds
                        .filter { it.startsWith(prefix = "log_") }
                        .map { it.removePrefix(prefix = "log_") }
                        .toSet()
                    val eventIds = selectedFeedIds
                        .filter { it.startsWith(prefix = "ev_") }
                        .map { it.removePrefix(prefix = "ev_") }
                        .toSet()
                    onIntent(
                        InspectorIntent.DeleteFeedItems(
                            logIds = logIds,
                            eventIds = eventIds,
                        ),
                    )
                    selectedFeedIds = emptySet()
                },
                onDismissRequest = { showDeleteConfirm = false },
            )
        }
    }
}

private fun toggleSelection(current: Set<String>, id: String): Set<String> =
    if (id in current) current - id else current + id

private fun hasInlinePreview(item: UnifiedFeedItem): Boolean = when (item) {
    is UnifiedFeedItem.Network -> {
        item.log.isCached && !item.log.isMocked &&
            buildCacheSummaryLines(responseHeaders = item.log.responseHeaders).isNotEmpty()
    }

    is UnifiedFeedItem.Event -> when (item.event.type) {
        TraceEventType.CRASH, TraceEventType.ANR -> !item.event.stackTrace.isNullOrBlank()
        TraceEventType.EVENT -> !item.event.details.isNullOrBlank()
    }
}

@Preview(name = "FeedContent — Light", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun FeedContentLightPreview() {
    val state = PreviewSampleData.state(themeMode = AppTraceThemeMode.LIGHT)
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeedContent(
            state = state,
            uiState = FeedState(),
            palette = LocalAppTracePalette.current,
            methodCount = { state.logs.size },
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "FeedContent — Dark", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun FeedContentDarkPreview() {
    val state = PreviewSampleData.state(themeMode = AppTraceThemeMode.DARK)
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FeedContent(
            state = state,
            uiState = FeedState(),
            palette = LocalAppTracePalette.current,
            methodCount = { state.logs.size },
            onEvent = {},
            onIntent = {},
        )
    }
}
