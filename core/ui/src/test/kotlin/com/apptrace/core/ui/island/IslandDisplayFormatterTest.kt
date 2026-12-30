package com.apptrace.core.ui.island

import com.apptrace.core.ui.island.model.AppTraceIslandCategory
import com.apptrace.core.ui.island.model.AppTraceIslandEvent
import com.apptrace.core.ui.island.model.AppTraceIslandEventPriority
import com.apptrace.core.ui.island.model.IslandCompactLabels
import com.apptrace.core.ui.island.util.IslandDisplayFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [IslandDisplayFormatter] compact labels and cutout positioning helpers.
 */
class IslandDisplayFormatterTest {

    @Test
    fun formatCompactLabelsHandlesHttpStatusAndMethodShortening() {
        val getEvent = AppTraceIslandEvent(
            id = "1",
            category = AppTraceIslandCategory.HTTP_SUCCESS,
            priority = AppTraceIslandEventPriority.NORMAL,
            title = "GET /products/1",
            subtitle = "HTTP 200 · 42 ms",
            statusCode = 200,
        )
        val getLabels = IslandDisplayFormatter.formatCompactLabels(event = getEvent, eventCount = 1)
        assertEquals("GET", getLabels.leftLabel)
        assertEquals("200", getLabels.rightLabel)

        val deleteEvent = getEvent.copy(
            id = "2",
            category = AppTraceIslandCategory.HTTP_ERROR,
            title = "DELETE /session",
            statusCode = 401,
        )
        val deleteLabels = IslandDisplayFormatter.formatCompactLabels(event = deleteEvent, eventCount = 3)
        assertEquals("DEL", deleteLabels.leftLabel)
        assertEquals("401", deleteLabels.rightLabel)
    }

    @Test
    fun formatCompactLabelsHandlesCrashAnrMockAndIdleState() {
        val crash = AppTraceIslandEvent(
            id = "c1",
            category = AppTraceIslandCategory.CRASH,
            priority = AppTraceIslandEventPriority.CRITICAL,
            title = "IllegalStateException",
            subtitle = "MainActivity.kt:12",
        )
        assertEquals("CRASH", IslandDisplayFormatter.formatCompactLabels(crash, 1).leftLabel)
        assertEquals("ERR", IslandDisplayFormatter.formatCompactLabels(crash, 1).rightLabel)
        assertEquals("×4", IslandDisplayFormatter.formatCompactLabels(crash, 4).rightLabel)

        val mock = crash.copy(category = AppTraceIslandCategory.MOCK, title = "POST /mock", statusCode = null)
        assertEquals("POST", IslandDisplayFormatter.formatCompactLabels(mock, 1).leftLabel)
        assertEquals("MOCK", IslandDisplayFormatter.formatCompactLabels(mock, 1).rightLabel)

        val analytics = crash.copy(category = AppTraceIslandCategory.ANALYTICS, title = "screen_view")
        assertEquals("EVENT", IslandDisplayFormatter.formatCompactLabels(analytics, 1).leftLabel)
        assertEquals("NEW", IslandDisplayFormatter.formatCompactLabels(analytics, 1).rightLabel)

        val idle = IslandDisplayFormatter.formatCompactLabels(event = null, eventCount = 0)
        assertEquals("LIVE", idle.leftLabel)
        assertEquals("ON", idle.rightLabel)
    }

    @Test
    fun computeOverlayTopOffsetPxCentersCapsuleInCutout() {
        // Xiaomi Redmi Note 13 Pro+: cutoutHeight=122px, capsuleHeight=34dp*3=102px -> offset=10px
        assertEquals(
            10,
            IslandDisplayFormatter.computeOverlayTopOffsetPx(
                cutoutHeightPx = 122,
                statusBarHeightPx = 122,
                capsuleHeightPx = 102,
            ),
        )
        // Taller capsule never returns negative offset
        assertEquals(
            0,
            IslandDisplayFormatter.computeOverlayTopOffsetPx(
                cutoutHeightPx = 80,
                statusBarHeightPx = 80,
                capsuleHeightPx = 102,
            ),
        )
    }

    @Test
    fun computeBelowStatusBarOffsetPxPlacesCapsuleSafelyBelowStatusBar() {
        assertEquals(
            134,
            IslandDisplayFormatter.computeBelowStatusBarOffsetPx(
                statusBarHeightPx = 122,
                gapPx = 12,
            ),
        )
        assertEquals(
            0,
            IslandDisplayFormatter.computeBelowStatusBarOffsetPx(
                statusBarHeightPx = -10,
                gapPx = -4,
            ),
        )
    }

    @Test
    fun formatShortChipTextAvoidsTruncatingStatusCode() {
        assertEquals(
            "GET 200",
            IslandDisplayFormatter.formatShortChipText(
                labels = IslandCompactLabels("GET", "200"),
            ),
        )
        assertEquals(
            "POST200",
            IslandDisplayFormatter.formatShortChipText(
                labels = IslandCompactLabels("POST", "200"),
            ),
        )
        assertEquals(
            "ERR",
            IslandDisplayFormatter.formatShortChipText(
                labels = IslandCompactLabels("CRASH", "ERR"),
            ),
        )
    }

    @Test
    fun computeCutoutClearanceDpAddsSafetyBufferAndEnforcesMinimum() {
        assertEquals(28, IslandDisplayFormatter.computeCutoutClearanceDp(cutoutWidthDp = 22))
        assertEquals(
            IslandDisplayFormatter.MIN_CUTOUT_GAP_DP,
            IslandDisplayFormatter.computeCutoutClearanceDp(cutoutWidthDp = 0),
        )
    }

    @Test
    fun formatPeekBadgeMetaAndCompactCountWorkAsExpected() {
        val httpEvent = AppTraceIslandEvent(
            id = "h1",
            category = AppTraceIslandCategory.HTTP_ERROR,
            priority = AppTraceIslandEventPriority.HIGH,
            title = "POST /oauth2/token",
            subtitle = "HTTP 406",
            statusCode = 406,
            durationMs = 321L,
        )
        assertEquals("406", IslandDisplayFormatter.formatPeekBadge(event = httpEvent))
        assertEquals("321ms", IslandDisplayFormatter.formatPeekMeta(event = httpEvent))

        val mockEvent = httpEvent.copy(category = AppTraceIslandCategory.MOCK, statusCode = 200, durationMs = null)
        assertEquals("MOCK", IslandDisplayFormatter.formatPeekBadge(event = mockEvent))
        assertEquals(null, IslandDisplayFormatter.formatPeekMeta(event = mockEvent))

        val crashEvent = httpEvent.copy(category = AppTraceIslandCategory.CRASH, statusCode = null)
        assertEquals("CRASH", IslandDisplayFormatter.formatPeekBadge(event = crashEvent))

        val analyticsEvent = httpEvent.copy(category = AppTraceIslandCategory.ANALYTICS, statusCode = null)
        assertEquals("EVENT", IslandDisplayFormatter.formatPeekBadge(event = analyticsEvent))

        assertEquals("0", IslandDisplayFormatter.formatCompactCount(count = -3))
        assertEquals("14", IslandDisplayFormatter.formatCompactCount(count = 14))
        assertEquals("99", IslandDisplayFormatter.formatCompactCount(count = 99))
        assertEquals("99+", IslandDisplayFormatter.formatCompactCount(count = 100))
    }
}
