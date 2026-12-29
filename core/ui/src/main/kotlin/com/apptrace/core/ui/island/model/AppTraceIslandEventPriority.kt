package com.apptrace.core.ui.island.model

/**
 * Priority classification for aggregated developer debugging events.
 */
enum class AppTraceIslandEventPriority {
    /** Crashes and ANR events requiring immediate developer attention. */
    CRITICAL,

    /** HTTP 4xx/5xx errors, slow network calls (> 1000ms), and memory leak warnings. */
    HIGH,

    /** HTTP 2xx/3xx calls, database queries, and custom events. */
    NORMAL,

    /** Informational background logs and metric updates. */
    LOW,
}
