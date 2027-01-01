package com.apptrace.core.common.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [shouldPrefetchNextPage].
 */
class PaginationUtilsTest {

    @Test
    fun triggersAt80thItemForDefaultPageSize100() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 79, loadedCount = 100, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 80, loadedCount = 100, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 90, loadedCount = 100, hasMore = true))
    }

    @Test
    fun triggersAt180When200ItemsAreLoaded() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 179, loadedCount = 200, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 180, loadedCount = 200, hasMore = true))
    }

    @Test
    fun returnsFalseWhenNoMoreItemsOrEmpty() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 99, loadedCount = 100, hasMore = false))
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 0, loadedCount = 0, hasMore = true))
    }

    @Test
    fun triggersAt80PercentForSmallerLoadedLists() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 15, loadedCount = 20, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 16, loadedCount = 20, hasMore = true))
    }
}
