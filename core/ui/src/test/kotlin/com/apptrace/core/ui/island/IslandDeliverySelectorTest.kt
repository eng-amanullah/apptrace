package com.apptrace.core.ui.island

import com.apptrace.core.ui.island.model.AppTraceIslandMode
import com.apptrace.core.ui.island.model.IslandDeliveryTier
import com.apptrace.core.ui.island.util.IslandDeliverySelector
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [IslandDeliverySelector] covering all modes and Android SDK tiers (API 24–36+).
 */
class IslandDeliverySelectorTest {

    @Test
    fun autoMode_whenAccessibilityEnabled_prefersAccessibilityOverlayEvenOnApi36() {
        val tierApi36 = IslandDeliverySelector.selectTier(
            mode = AppTraceIslandMode.AUTO,
            sdkInt = 36,
            canPostPromotedNotifications = true,
            isAccessibilityOverlayEnabled = true,
            canDrawOverlays = true,
        )
        val tierApi24 = IslandDeliverySelector.selectTier(
            mode = AppTraceIslandMode.AUTO,
            sdkInt = 24,
            canPostPromotedNotifications = true,
            isAccessibilityOverlayEnabled = true,
            canDrawOverlays = true,
        )
        assertEquals(IslandDeliveryTier.ACCESSIBILITY_OVERLAY, tierApi36)
        assertEquals(IslandDeliveryTier.ACCESSIBILITY_OVERLAY, tierApi24)
    }

    @Test
    fun autoMode_whenDrawOverlaysGrantedWithoutAccessibility_prefersBelowStatusBarOverlay() {
        val tierApi36 = IslandDeliverySelector.selectTier(
            mode = AppTraceIslandMode.AUTO,
            sdkInt = 36,
            canPostPromotedNotifications = true,
            isAccessibilityOverlayEnabled = false,
            canDrawOverlays = true,
        )
        val tierApi34 = IslandDeliverySelector.selectTier(
            mode = AppTraceIslandMode.AUTO,
            sdkInt = 34,
            canPostPromotedNotifications = false,
            isAccessibilityOverlayEnabled = false,
            canDrawOverlays = true,
        )
        assertEquals(IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR, tierApi36)
        assertEquals(IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR, tierApi34)
    }

    @Test
    fun autoMode_onApi36WithOnlyPromotedNotifications_usesLiveUpdate() {
        val tier = IslandDeliverySelector.selectTier(
            mode = AppTraceIslandMode.AUTO,
            sdkInt = 36,
            canPostPromotedNotifications = true,
            isAccessibilityOverlayEnabled = false,
            canDrawOverlays = false,
        )
        assertEquals(IslandDeliveryTier.LIVE_UPDATE, tier)
    }

    @Test
    fun autoMode_whenNoPermissionsGranted_fallsBackToNotification() {
        val tier = IslandDeliverySelector.selectTier(
            mode = AppTraceIslandMode.AUTO,
            sdkInt = 36,
            canPostPromotedNotifications = false,
            isAccessibilityOverlayEnabled = false,
            canDrawOverlays = false,
        )
        assertEquals(IslandDeliveryTier.NOTIFICATION, tier)
    }

    @Test
    fun explicitModes_enforceRequestedTierWithSafeFallback() {
        assertEquals(
            IslandDeliveryTier.LIVE_UPDATE,
            IslandDeliverySelector.selectTier(
                mode = AppTraceIslandMode.LIVE_UPDATE_ONLY,
                sdkInt = 36,
                canPostPromotedNotifications = true,
                isAccessibilityOverlayEnabled = true,
                canDrawOverlays = true,
            ),
        )
        assertEquals(
            IslandDeliveryTier.NOTIFICATION,
            IslandDeliverySelector.selectTier(
                mode = AppTraceIslandMode.LIVE_UPDATE_ONLY,
                sdkInt = 35,
                canPostPromotedNotifications = true,
                isAccessibilityOverlayEnabled = true,
                canDrawOverlays = true,
            ),
        )
        assertEquals(
            IslandDeliveryTier.ACCESSIBILITY_OVERLAY,
            IslandDeliverySelector.selectTier(
                mode = AppTraceIslandMode.ACCESSIBILITY_OVERLAY_ONLY,
                sdkInt = 36,
                canPostPromotedNotifications = true,
                isAccessibilityOverlayEnabled = true,
                canDrawOverlays = false,
            ),
        )
        assertEquals(
            IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR,
            IslandDeliverySelector.selectTier(
                mode = AppTraceIslandMode.OVERLAY_ONLY,
                sdkInt = 36,
                canPostPromotedNotifications = true,
                isAccessibilityOverlayEnabled = false,
                canDrawOverlays = true,
            ),
        )
        assertEquals(
            IslandDeliveryTier.NOTIFICATION,
            IslandDeliverySelector.selectTier(
                mode = AppTraceIslandMode.NOTIFICATION_ONLY,
                sdkInt = 36,
                canPostPromotedNotifications = true,
                isAccessibilityOverlayEnabled = true,
                canDrawOverlays = true,
            ),
        )
    }
}
