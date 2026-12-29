package com.apptrace.core.ui.island.oem.model

/**
 * Recommended AppTrace debugging presentation method based on device capabilities and permissions.
 */
enum class AppTracePresentationMethod(val label: String) {
    OEM_NATIVE_INTEGRATION(label = "Native OEM Integration"),
    ANDROID_LIVE_UPDATE(label = "Android Live Update"),
    CUSTOM_OVERLAY(label = "AppTrace Custom Overlay"),
    NOTIFICATION_ONLY(label = "Notification Shade Only"),
    IN_APP_ONLY(label = "In-App Inspector Only"),
}
