package com.apptrace.core.common.utils

import com.apptrace.core.common.constants.AppTraceConstants

/**
 * Returns `true` when a scrollable list should automatically load the next page.
 * With the default 100-item page size and 20-item prefetch threshold (index 80 out of 100),
 * scrolling to index 80 of 100 (or 180 of 200, etc.) triggers the next page fetch.
 * For smaller loaded counts, it triggers when reaching the 80% mark.
 */
fun shouldPrefetchNextPage(
    lastVisibleIndex: Int,
    loadedCount: Int,
    hasMore: Boolean,
    prefetchThreshold: Int = AppTraceConstants.DEFAULT_PAGE_PREFETCH_THRESHOLD,
): Boolean {
    if (!hasMore || loadedCount <= 0) return false
    val effectiveThreshold = minOf(prefetchThreshold, loadedCount / 2)
    val triggerIndex = (loadedCount - effectiveThreshold).coerceAtLeast(minimumValue = 0)
    return lastVisibleIndex >= triggerIndex
}
