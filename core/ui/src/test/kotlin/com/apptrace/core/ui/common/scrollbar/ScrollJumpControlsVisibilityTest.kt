package com.apptrace.core.ui.common.scrollbar

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.ItemPosition
import com.apptrace.domain.model.withScrollJumpEnabled
import com.apptrace.domain.model.withScrollJumpPosition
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

    @Test
    fun togglingOffThenOnRestoresLastSelectedPosition() {
        val selectedTop = AppTraceSettings().withScrollJumpPosition(ItemPosition.TOP)
        assertEquals(ItemPosition.TOP, selectedTop.actionItemPosition)
        assertEquals(ItemPosition.TOP, selectedTop.lastActionItemPosition)

        val disabled = selectedTop.withScrollJumpEnabled(false)
        assertEquals(ItemPosition.OFF, disabled.actionItemPosition)
        assertEquals(ItemPosition.TOP, disabled.lastActionItemPosition)

        val reEnabled = disabled.withScrollJumpEnabled(true)
        assertEquals(ItemPosition.TOP, reEnabled.actionItemPosition)
        assertEquals(ItemPosition.TOP, reEnabled.lastActionItemPosition)
    }

    @Test
    fun togglingOnWithInvalidCachedOffFallsBackToCenter() {
        val legacyOff = AppTraceSettings(
            actionItemPosition = ItemPosition.OFF,
            lastActionItemPosition = ItemPosition.OFF,
        )
        val enabled = legacyOff.withScrollJumpEnabled(true)
        assertEquals(ItemPosition.CENTER, enabled.actionItemPosition)
        assertEquals(ItemPosition.CENTER, enabled.lastActionItemPosition)
    }
}
