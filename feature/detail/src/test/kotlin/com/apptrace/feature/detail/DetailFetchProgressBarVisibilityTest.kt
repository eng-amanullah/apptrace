package com.apptrace.feature.detail

import com.apptrace.core.ui.components.CompactJsonTreeState
import com.apptrace.feature.detail.network.ui.shouldShowDetailFetchProgressBar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [shouldShowDetailFetchProgressBar] covering hydration and streaming start/end states.
 */
class DetailFetchProgressBarVisibilityTest {

    @Test
    fun `shows immediately while hydrating null bodies`() {
        assertTrue(
            shouldShowDetailFetchProgressBar(
                isLoadingBodies = true,
                requestBody = null,
                responseBody = null,
                requestCompactState = CompactJsonTreeState(),
                responseCompactState = CompactJsonTreeState(),
            ),
        )
    }

    @Test
    fun `shows immediately when streaming starts at zero bytes`() {
        assertTrue(
            shouldShowDetailFetchProgressBar(
                isLoadingBodies = false,
                requestBody = null,
                responseBody = """{"items":[]}""",
                requestCompactState = CompactJsonTreeState(),
                responseCompactState = CompactJsonTreeState(
                    isLoading = true,
                    isComplete = false,
                    bytesProcessed = 0,
                    totalBytes = 10_000_000,
                ),
            ),
        )
    }

    @Test
    fun `hides when both request and response finish loading`() {
        assertFalse(
            shouldShowDetailFetchProgressBar(
                isLoadingBodies = false,
                requestBody = """{"a":1}""",
                responseBody = """{"b":2}""",
                requestCompactState = CompactJsonTreeState(isLoading = false, isComplete = true),
                responseCompactState = CompactJsonTreeState(isLoading = false, isComplete = true),
            ),
        )
    }
}
