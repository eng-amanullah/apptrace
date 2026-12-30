package com.apptrace.core.ui.island.model

/**
 * Visual morph states for the Dynamic Island capsule overlay.
 */
internal enum class IslandPresentation {
    /** Compact pill showing the live logo dot and API/Crash/Event counters. */
    COMPACT,

    /** Transient live peek pill highlighting the latest captured event. */
    PEEK,

    /** Expanded telemetry card with counters, latest event, pause toggle, and Open button. */
    EXPANDED,
}
