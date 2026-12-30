package com.apptrace.core.ui.island.util

import com.apptrace.core.ui.island.model.AppTraceIslandMode
import com.apptrace.core.ui.island.model.IslandDeliveryTier

/**
 * Selects the best available Dynamic Island delivery tier for the current Android SDK,
 * requested mode, and granted system capabilities.
 */
internal object IslandDeliverySelector {

    const val ANDROID_16_API_LEVEL = 36

    /**
     * Resolves the runtime [IslandDeliveryTier] using the 4-tier fallback hierarchy:
     * - [AppTraceIslandMode.AUTO]: Accessibility camera-hole overlay → Below-StatusBar overlay
     *   → Android 16+ Live Update → Notification.
     *
     * Interactive Compose overlays take priority over Live Updates in `AUTO` mode because
     * OEM skins (such as HyperOS) may accept `PROMOTED_ONGOING` without rendering a status chip.
     */
    fun selectTier(
        mode: AppTraceIslandMode,
        sdkInt: Int,
        canPostPromotedNotifications: Boolean,
        isAccessibilityOverlayEnabled: Boolean,
        canDrawOverlays: Boolean,
    ): IslandDeliveryTier {
        val supportsLiveUpdate = sdkInt >= ANDROID_16_API_LEVEL && canPostPromotedNotifications
        return when (mode) {
            AppTraceIslandMode.AUTO -> when {
                isAccessibilityOverlayEnabled -> IslandDeliveryTier.ACCESSIBILITY_OVERLAY
                canDrawOverlays -> IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR
                supportsLiveUpdate -> IslandDeliveryTier.LIVE_UPDATE
                else -> IslandDeliveryTier.NOTIFICATION
            }

            AppTraceIslandMode.LIVE_UPDATE_ONLY -> {
                if (supportsLiveUpdate) {
                    IslandDeliveryTier.LIVE_UPDATE
                } else {
                    IslandDeliveryTier.NOTIFICATION
                }
            }

            AppTraceIslandMode.ACCESSIBILITY_OVERLAY_ONLY -> when {
                isAccessibilityOverlayEnabled -> IslandDeliveryTier.ACCESSIBILITY_OVERLAY
                canDrawOverlays -> IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR
                else -> IslandDeliveryTier.NOTIFICATION
            }

            AppTraceIslandMode.OVERLAY_ONLY -> when {
                isAccessibilityOverlayEnabled -> IslandDeliveryTier.ACCESSIBILITY_OVERLAY
                canDrawOverlays -> IslandDeliveryTier.APPLICATION_OVERLAY_BELOW_STATUS_BAR
                else -> IslandDeliveryTier.NOTIFICATION
            }

            AppTraceIslandMode.NOTIFICATION_ONLY -> IslandDeliveryTier.NOTIFICATION
        }
    }
}
