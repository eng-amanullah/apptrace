package com.apptrace.core.ui.permissions.overlay

/**
 * Structured result returned by [Overlay Permission Navigator] indicating the outcome
 * of an overlay permission navigation attempt.
 */
enum class OverlayPermissionResult {
    /** Overlay permission is already granted. */
    ALREADY_GRANTED,

    /** Successfully launched an OEM-specific app permission screen (e.g. Xiaomi MIUI/HyperOS Permission Editor). */
    OPENED_OEM_APP_PERMISSION,

    /** Successfully launched Android's package-specific overlay permission screen. */
    OPENED_STANDARD_APP_PERMISSION,

    /** Successfully launched host application's App Info settings page. */
    OPENED_APP_INFO,

    /** Opened system general "Display over other apps" list screen. */
    OPENED_GENERAL_PERMISSION_LIST,

    /** Device does not have an activity handler for system settings. */
    NO_SETTINGS_HANDLER,

    /** Navigation failed on all primary and fallback intents. */
    NAVIGATION_FAILED,
}
