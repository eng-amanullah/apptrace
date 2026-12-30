package com.apptrace.core.ui.island.model

/**
 * Operating mode for the AppTrace Dynamic Island developer debugging interface.
 */
enum class AppTraceIslandMode {
    /**
     * Automatically selects the best available tier:
     * Accessibility camera-hole overlay → Below-StatusBar overlay → Android 16+ Live Update → Notification.
     */
    AUTO,

    /** Uses Android 16+ (API 36+) promoted Live Updates; falls back to standard notification. */
    LIVE_UPDATE_ONLY,

    /** Uses the camera-hole Accessibility overlay when enabled; falls back to overlay or notification. */
    ACCESSIBILITY_OVERLAY_ONLY,

    /** Prefers floating WindowManager overlay (Accessibility if enabled, else below StatusBar). */
    OVERLAY_ONLY,

    /** Notification shade indicator only. */
    NOTIFICATION_ONLY,
}
