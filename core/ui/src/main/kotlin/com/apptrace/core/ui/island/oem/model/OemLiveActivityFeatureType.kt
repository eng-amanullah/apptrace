package com.apptrace.core.ui.island.oem.model

/**
 * Classification of manufacturer-provided live activity or status surface features.
 */
enum class OemLiveActivityFeatureType(val label: String) {
    DYNAMIC_ISLAND(label = "Dynamic Island"),
    LIVE_ACTIVITY_PILL(label = "Live Activity Pill"),
    NOTIFICATION_CAPSULE(label = "Notification Capsule"),
    LIVE_ALERT(label = "Live Alert"),
    LIVE_ACTIVITY_SURFACE(label = "Live Activity Surface"),
    NOTIFICATION_HUB(label = "Notification Hub"),
    SYSTEM_ACTIVITY_INDICATOR(label = "System Indicator"),
    NONE(label = "None"),
    UNKNOWN(label = "Unknown"),
}
