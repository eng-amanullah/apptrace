package com.apptrace.core.ui.common.scrollbar

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.ItemPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollJumpControlsVisibilityTest {

    @Test
    fun offIsFirstOptionAndCenterRemainsDefault() {
        assertEquals(
            listOf(ItemPosition.OFF, ItemPosition.TOP, ItemPosition.CENTER, ItemPosition.BOTTOM),
            ItemPosition.entries,
        )
        assertEquals(ItemPosition.CENTER, AppTraceSettings().actionItemPosition)
    }

    @Test
    fun globalOffHidesControlsEverywhereEvenWithOverride() {
        ItemPosition.entries.forEach { override ->
            assertFalse(
                shouldShowScrollJumpControls(
                    enabled = true,
                    globalPosition = ItemPosition.OFF,
                    overridePosition = override,
                ),
            )
        }
        assertFalse(
            shouldShowScrollJumpControls(
                enabled = true,
                globalPosition = ItemPosition.OFF,
                overridePosition = null,
            ),
        )
    }

    @Test
    fun overrideOffOrDisabledHidesControls() {
        assertFalse(
            shouldShowScrollJumpControls(
                enabled = true,
                globalPosition = ItemPosition.CENTER,
                overridePosition = ItemPosition.OFF,
            ),
        )
        assertFalse(
            shouldShowScrollJumpControls(
                enabled = false,
                globalPosition = ItemPosition.CENTER,
                overridePosition = ItemPosition.TOP,
            ),
        )
    }

    @Test
    fun visiblePositionsShowControlsWhenEnabled() {
        listOf(ItemPosition.TOP, ItemPosition.CENTER, ItemPosition.BOTTOM).forEach { pos ->
            assertTrue(
                shouldShowScrollJumpControls(
                    enabled = true,
                    globalPosition = pos,
                ),
            )
        }
    }
}
