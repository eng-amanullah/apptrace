package com.apptrace.domain.model

import kotlinx.serialization.Serializable

/**
 * Delivery mode preference for the AppTrace Dynamic Island overlay.
 */
@Serializable
enum class DynamicIslandMode {
    AUTO,
    ACCESSIBILITY_OVERLAY_ONLY,
    LIVE_UPDATE_ONLY,
    OVERLAY_ONLY,
    NOTIFICATION_ONLY,
}
