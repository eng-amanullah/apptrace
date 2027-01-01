package com.apptrace.core.ui.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.utils.shouldPrefetchNextPage

/**
 * Watches a [LazyListState] and triggers [onLoadMore] automatically when scrolling crosses
 * the prefetch threshold (halfway through the current page by default).
 */
@Composable
fun AutoPrefetchOnScrollEffect(
    listState: LazyListState,
    loadedCount: Int,
    hasMore: Boolean,
    enabled: Boolean = true,
    prefetchThreshold: Int = AppTraceConstants.DEFAULT_PAGE_PREFETCH_THRESHOLD,
    triggerKey: Any? = Unit,
    onLoadMore: () -> Unit,
) {
    val currentOnLoadMore by rememberUpdatedState(newValue = onLoadMore)
    val shouldLoadMore by remember(
        listState,
        loadedCount,
        hasMore,
        enabled,
        prefetchThreshold,
    ) {
        derivedStateOf {
            if (!enabled) return@derivedStateOf false
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            shouldPrefetchNextPage(
                lastVisibleIndex = lastVisible,
                loadedCount = loadedCount,
                hasMore = hasMore,
                prefetchThreshold = prefetchThreshold,
            )
        }
    }
    LaunchedEffect(shouldLoadMore, triggerKey) {
        if (shouldLoadMore) {
            currentOnLoadMore()
        }
    }
}
