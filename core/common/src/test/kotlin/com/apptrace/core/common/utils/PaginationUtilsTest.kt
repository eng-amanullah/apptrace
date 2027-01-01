package com.apptrace.core.common.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [shouldPrefetchNextPage].
 */
class PaginationUtilsTest {

    @Test
    fun triggersAtHalfwayForDefaultPageSize100() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 49, loadedCount = 100, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 50, loadedCount = 100, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 75, loadedCount = 100, hasMore = true))
    }

    @Test
    fun triggersAt150When200ItemsAreLoaded() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 149, loadedCount = 200, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 150, loadedCount = 200, hasMore = true))
    }

    @Test
    fun returnsFalseWhenNoMoreItemsOrEmpty() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 99, loadedCount = 100, hasMore = false))
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 0, loadedCount = 0, hasMore = true))
    }

    @Test
    fun triggersHalfwayForSmallerLoadedLists() {
        assertFalse(shouldPrefetchNextPage(lastVisibleIndex = 9, loadedCount = 20, hasMore = true))
        assertTrue(shouldPrefetchNextPage(lastVisibleIndex = 10, loadedCount = 20, hasMore = true))
    }
}
