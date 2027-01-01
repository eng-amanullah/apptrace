package com.apptrace.core.ui.adaptive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTraceWindowSizeClassTest {

    @Test
    fun classifyAppTraceWidth_correctlyCategorizesBreakpoints() {
        assertEquals(AppTraceWindowWidthClass.COMPACT, classifyAppTraceWidth(390.dp))
        assertEquals(AppTraceWindowWidthClass.COMPACT, classifyAppTraceWidth(599.dp))
        assertEquals(AppTraceWindowWidthClass.MEDIUM, classifyAppTraceWidth(600.dp))
        assertEquals(AppTraceWindowWidthClass.MEDIUM, classifyAppTraceWidth(839.dp))
        assertEquals(AppTraceWindowWidthClass.EXPANDED, classifyAppTraceWidth(840.dp))
        assertEquals(AppTraceWindowWidthClass.EXPANDED, classifyAppTraceWidth(1199.dp))
        assertEquals(AppTraceWindowWidthClass.LARGE, classifyAppTraceWidth(1200.dp))
    }

    @Test
    fun classifyAppTraceHeight_correctlyCategorizesHeights() {
        assertEquals(AppTraceWindowHeightClass.COMPACT, classifyAppTraceHeight(400.dp))
        assertEquals(AppTraceWindowHeightClass.MEDIUM, classifyAppTraceHeight(640.dp))
        assertEquals(AppTraceWindowHeightClass.EXPANDED, classifyAppTraceHeight(900.dp))
    }

    @Test
    fun windowInfo_helpersReflectClassifications() {
        val compact = AppTraceWindowInfo(
            widthClass = AppTraceWindowWidthClass.COMPACT,
            heightClass = AppTraceWindowHeightClass.MEDIUM,
            widthDp = 390.dp,
            heightDp = 844.dp,
            isLandscape = false,
        )
        assertFalse(compact.isWideWidth)
        assertFalse(compact.isExpandedWidth)

        val medium = AppTraceWindowInfo(
            widthClass = AppTraceWindowWidthClass.MEDIUM,
            heightClass = AppTraceWindowHeightClass.MEDIUM,
            widthDp = 720.dp,
            heightDp = 900.dp,
            isLandscape = true,
        )
        assertTrue(medium.isWideWidth)
        assertFalse(medium.isExpandedWidth)

        val expanded = AppTraceWindowInfo(
            widthClass = AppTraceWindowWidthClass.EXPANDED,
            heightClass = AppTraceWindowHeightClass.EXPANDED,
            widthDp = 960.dp,
            heightDp = 1200.dp,
            isLandscape = true,
        )
        assertTrue(expanded.isWideWidth)
        assertTrue(expanded.isExpandedWidth)
    }

    @Test
    fun navigationAndLayoutModes_alignWithWindowClasses() {
        assertEquals(AppTraceNavigationMode.BOTTOM_BAR, navigationModeFor(AppTraceWindowWidthClass.COMPACT))
        assertEquals(AppTraceNavigationMode.NAVIGATION_RAIL, navigationModeFor(AppTraceWindowWidthClass.MEDIUM))
        assertEquals(AppTraceNavigationMode.PERSISTENT_SIDEBAR, navigationModeFor(AppTraceWindowWidthClass.EXPANDED))

        assertEquals(AppTraceInspectorLayoutMode.SINGLE_PANE, inspectorLayoutModeFor(AppTraceWindowWidthClass.COMPACT))
        assertEquals(AppTraceInspectorLayoutMode.DUAL_PANE, inspectorLayoutModeFor(AppTraceWindowWidthClass.MEDIUM))
        assertEquals(AppTraceInspectorLayoutMode.MULTI_PANE, inspectorLayoutModeFor(AppTraceWindowWidthClass.LARGE))
    }

    @Test
    fun gridColumns_scaleWithAvailableWidth() {
        assertEquals(1, AppTraceGridColumns.forWidth(AppTraceWindowWidthClass.COMPACT))
        assertEquals(2, AppTraceGridColumns.forWidth(AppTraceWindowWidthClass.MEDIUM))
        assertEquals(3, AppTraceGridColumns.forWidth(AppTraceWindowWidthClass.EXPANDED))
        assertEquals(4, AppTraceGridColumns.forWidth(AppTraceWindowWidthClass.LARGE))
    }
}
