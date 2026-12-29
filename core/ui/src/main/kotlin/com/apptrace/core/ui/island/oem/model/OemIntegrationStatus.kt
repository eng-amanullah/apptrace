package com.apptrace.core.ui.island.oem.model

/**
 * Public integration capability of an OEM feature for third-party SDKs.
 */
enum class OemIntegrationStatus(val label: String) {
    OFFICIAL_PUBLIC_API(label = "Official Public API"),
    STANDARD_ANDROID_NOTIFICATION(label = "Standard Notification Shade"),
    ANDROID_LIVE_UPDATE(label = "Android Live Update API"),
    OEM_PARTNER_API(label = "OEM Partner API"),
    SYSTEM_APP_ONLY(label = "System App Only (No Public API)"),
    NO_PUBLIC_INTEGRATION(label = "No Public API"),
    UNKNOWN(label = "Integration Status Unknown"),
}
