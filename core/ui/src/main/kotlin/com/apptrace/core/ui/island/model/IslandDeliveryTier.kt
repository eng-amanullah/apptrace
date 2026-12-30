package com.apptrace.core.ui.island.model

/**
 * Runtime presentation tier selected for the AppTrace Dynamic Island across Android SDKs.
 */
enum class IslandDeliveryTier {
    /** Tier 1: Android 16+ (API 36+) promoted Live Update status chip & card. */
    LIVE_UPDATE,

    /** Tier 2: Accessibility overlay drawn directly above the StatusBar around the camera hole. */
    ACCESSIBILITY_OVERLAY,

    /** Tier 3: Standard overlay positioned below the StatusBar so every tap is received cleanly. */
    APPLICATION_OVERLAY_BELOW_STATUS_BAR,

    /** Tier 4: Notification shade fallback requiring zero overlay or accessibility permissions. */
    NOTIFICATION,
}
