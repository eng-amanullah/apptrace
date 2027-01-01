package com.apptrace.feature.curl.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonSelectionBar
import com.apptrace.core.ui.common.CommonStripIconButton
import com.apptrace.core.ui.common.CommonSummaryBar
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.common.SaveableBooleanMap
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.curl.data.CurlEndpointGroup
import com.apptrace.feature.curl.data.StoredCurlRequest
import com.apptrace.feature.curl.data.groupCurlRequestsByEndpoint

@Composable
internal fun CurlSavedTab(
    history: List<StoredCurlRequest>,
    groupByEndpoint: Boolean,
    palette: AppTracePalette,
    onOpen: (StoredCurlRequest) -> Unit,
    onDeleteSelected: (Set<Long>) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    searchQuery: String = "",
    onToggleGrouped: () -> Unit = {},
    onLoad: ((StoredCurlRequest) -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    val filteredHistory = remember(history, searchQuery) {
        filterSavedCurlRequests(history = history, searchQuery = searchQuery)
    }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val expandedItemIds = rememberSaveable(saver = SaveableBooleanMap.saver) { mutableStateMapOf<String, Boolean>() }
    val expandedGroups = rememberSaveable(saver = SaveableBooleanMap.saver) { mutableStateMapOf<String, Boolean>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val rawGroupedRequests = remember(filteredHistory) {
        groupCurlRequestsByEndpoint(filteredHistory)
    }
    val canGroup = remember(rawGroupedRequests) {
        rawGroupedRequests.any { it.requests.size > 1 }
    }
    val groupedRequests = remember(filteredHistory, groupByEndpoint) {
        if (groupByEndpoint) rawGroupedRequests else emptyList()
    }
    val multiItemGroupKeys = remember(groupedRequests) {
        groupedRequests.filter(::shouldShowCurlGroup).map(CurlEndpointGroup::key)
    }
    val allIds = remember(filteredHistory) { filteredHistory.map(StoredCurlRequest::id).toSet() }
    val allSelected = allIds.isNotEmpty() && selectedIds.containsAll(allIds)
    val handleLoad = onLoad ?: onOpen
    val handleDelete: (StoredCurlRequest) -> Unit = { target ->
        expandedItemIds.remove(target.id.toString())
        onDeleteSelected(setOf(target.id))
    }

    LaunchedEffect(allIds) {
        selectedIds = selectedIds.intersect(allIds)
    }
    BackHandler(enabled = selectedIds.isNotEmpty()) {
        selectedIds = emptySet()
    }

    if (history.isEmpty()) {
        CommonEmptyState(
            icon = Icons.Rounded.Code,
            title = stringResource(id = R.string.apptrace_curl_saved_empty_title),
            subtitle = stringResource(id = R.string.apptrace_curl_saved_empty_subtitle),
            palette = palette,
            modifier = Modifier.fillMaxSize(),
        )
    } else if (filteredHistory.isEmpty()) {
        CommonEmptyState(
            icon = Icons.Rounded.Code,
            title = stringResource(id = R.string.apptrace_curl_search_empty_title),
            subtitle = stringResource(id = R.string.apptrace_curl_search_empty_subtitle),
            palette = palette,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            if (selectedIds.isNotEmpty()) {
                CommonSelectionBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    palette = palette,
                    onToggleSelectAll = {
                        selectedIds = if (allSelected) emptySet() else allIds
                    },
                    onDeleteClick = { showDeleteConfirm = true },
                )
            } else {
                val anyExpanded = multiItemGroupKeys.isNotEmpty() && multiItemGroupKeys.any { expandedGroups[it] == true }
                val isExpandEnabled = groupByEndpoint && multiItemGroupKeys.isNotEmpty()
                CommonSummaryBar(
                    title = stringResource(id = R.string.apptrace_curl_saved_count, filteredHistory.size),
                    palette = palette,
                    verticalPadding = 4.dp,
                    trailing = {
                        CommonStripIconButton(
                            modifier = Modifier
                                .padding(end = 4.dp),
                            icon = if (anyExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                            contentDescription = stringResource(
                                id = if (anyExpanded) {
                                    R.string.apptrace_feed_collapse_all
                                } else {
                                    R.string.apptrace_feed_expand_all
                                },
                            ),
                            active = false,
                            enabled = isExpandEnabled,
                            palette = palette,
                            onClick = {
                                if (!isExpandEnabled) return@CommonStripIconButton
                                val expandTarget = !anyExpanded
                                multiItemGroupKeys.forEach { key ->
                                    expandedGroups[key] = expandTarget
                                }
                            },
                        )
                        CommonStripIconButton(
                            icon = Icons.Rounded.Layers,
                            contentDescription = stringResource(id = R.string.apptrace_feed_toggle_grouped),
                            active = groupByEndpoint && canGroup,
                            enabled = canGroup,
                            palette = palette,
                            onClick = onToggleGrouped,
                        )
                    },
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
            }
            LazyColumn(
                state = listState,
                contentPadding = if (groupByEndpoint) {
                    PaddingValues(vertical = 8.dp)
                } else {
                    PaddingValues(all = 0.dp)
                },
                verticalArrangement = if (groupByEndpoint) {
                    Arrangement.spacedBy(space = 8.dp)
                } else {
                    Arrangement.Top
                },
                modifier = Modifier
                    .fillMaxSize()
                    .weight(weight = 1f)
                    .background(
                        color = if (groupByEndpoint) palette.background else palette.surface,
                    )
                    .verticalLazyScrollbar(
                        state = listState,
                        color = palette.primary,
                        alignEnd = true,
                    ),
            ) {
                val onItemClick: (StoredCurlRequest) -> Unit = { item ->
                    if (selectedIds.isNotEmpty()) {
                        selectedIds = selectedIds.toggle(item.id)
                    } else {
                        val key = item.id.toString()
                        expandedItemIds[key] = !(expandedItemIds[key] ?: false)
                    }
                }
                val onItemLongClick: (StoredCurlRequest) -> Unit = { item ->
                    selectedIds = selectedIds.toggle(item.id)
                }

                if (groupByEndpoint) {
                    itemsIndexed(
                        items = groupedRequests,
                        key = { index, group -> "${group.key}_$index" },
                    ) { _, group ->
                        if (shouldShowCurlGroup(group = group)) {
                            val isGroupExpanded = expandedGroups[group.key] == true
                            CurlEndpointGroupCard(
                                group = group,
                                palette = palette,
                                selectedIds = selectedIds,
                                isItemExpanded = { id -> expandedItemIds[id.toString()] == true },
                                isExpanded = isGroupExpanded,
                                onToggleExpanded = {
                                    expandedGroups[group.key] = !isGroupExpanded
                                },
                                onItemClick = onItemClick,
                                onItemLongClick = onItemLongClick,
                                onLoad = handleLoad,
                                onDelete = handleDelete,
                                onCopy = onCopy,
                            )
                        } else {
                            val singleItem = group.requests.firstOrNull() ?: return@itemsIndexed
                            CurlHistoryItem(
                                item = singleItem,
                                palette = palette,
                                isSelected = singleItem.id in selectedIds,
                                isExpanded = expandedItemIds[singleItem.id.toString()] == true,
                                onClick = { onItemClick(singleItem) },
                                onLongClick = { onItemLongClick(singleItem) },
                                onLoad = handleLoad,
                                onDelete = handleDelete,
                                onCopy = onCopy,
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = filteredHistory,
                        key = { index, item -> "${item.id}_$index" },
                    ) { _, item ->
                        CurlHistoryItem(
                            item = item,
                            palette = palette,
                            isSelected = item.id in selectedIds,
                            isExpanded = expandedItemIds[item.id.toString()] == true,
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongClick(item) },
                            onLoad = handleLoad,
                            onDelete = handleDelete,
                            onCopy = onCopy,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        val selectedCount = selectedIds.size
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_curl_delete_selected_title, selectedCount),
            message = stringResource(id = R.string.apptrace_curl_delete_selected_message),
            palette = palette,
            onConfirm = {
                showDeleteConfirm = false
                selectedIds.forEach { id -> expandedItemIds.remove(id.toString()) }
                onDeleteSelected(selectedIds)
                selectedIds = emptySet()
            },
            onDismissRequest = { showDeleteConfirm = false },
        )
    }
}

/**
 * Filters saved cURL commands by a case-insensitive substring query against the command text.
 */
internal fun filterSavedCurlRequests(
    history: List<StoredCurlRequest>,
    searchQuery: String,
): List<StoredCurlRequest> {
    val query = searchQuery.trim()
    if (query.isEmpty()) return history
    return history.filter { request ->
        request.command.containsIgnoreCase(other = query) ||
            request.state.containsIgnoreCase(other = query)
    }
}

/**
 * Returns true only when [group] has multiple saved cURL items that warrant a collapsible group card.
 */
internal fun shouldShowCurlGroup(group: CurlEndpointGroup): Boolean =
    group.requests.size > 1

/**
 * Toggles the single expanded saved cURL item ID so expanding a new item collapses the previous one.
 */
internal fun toggleExpandedCurlId(currentExpandedId: Long?, clickedId: Long): Long? =
    if (currentExpandedId == clickedId) null else clickedId

private fun Set<Long>.toggle(id: Long): Set<Long> =
    if (id in this) this - id else this + id

@Preview(name = "CurlSavedTab — Empty Light", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun CurlSavedTabEmptyPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlSavedTab(
            history = emptyList(),
            groupByEndpoint = false,
            palette = LocalAppTracePalette.current,
            onOpen = {},
            onDeleteSelected = {},
        )
    }
}

@Preview(name = "CurlSavedTab — Light", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun CurlSavedTabPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlSavedTab(
            history = listOf(
                StoredCurlRequest(1, "curl https://api.example.com/users", "saved", 2),
                StoredCurlRequest(2, "curl -X POST https://api.example.com/users", "executed", 1),
            ),
            groupByEndpoint = true,
            palette = LocalAppTracePalette.current,
            onOpen = {},
            onDeleteSelected = {},
        )
    }
}

@Preview(name = "CurlSavedTab — Dark", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun CurlSavedTabDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CurlSavedTab(
            history = listOf(
                StoredCurlRequest(1, "curl https://api.example.com/users", "saved", 2),
                StoredCurlRequest(2, "curl -X POST https://api.example.com/users", "executed", 1),
            ),
            groupByEndpoint = true,
            palette = LocalAppTracePalette.current,
            onOpen = {},
            onDeleteSelected = {},
        )
    }
}
