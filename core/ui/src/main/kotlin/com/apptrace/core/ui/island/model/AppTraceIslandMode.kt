package com.apptrace.core.ui.island.model

/**
 * Operating mode for the AppTrace Dynamic Island developer debugging interface.
 */
enum class AppTraceIslandMode {
    /** Uses WindowManager overlay when permission is granted; falls back to notification shade. */
    AUTO,

    /** Strict WindowManager floating overlay mode. */
    OVERLAY_ONLY,

    /** Notification shade indicator only. */
    NOTIFICATION_ONLY,
}
