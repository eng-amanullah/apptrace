package com.apptrace.core.ui.island.model

/**
 * Configuration settings for the AppTrace Dynamic Island developer debugging interface.
 * Enabled by default for supported devices.
 */
data class AppTraceIslandConfig(
    val enabled: Boolean = true,
    val mode: AppTraceIslandMode = AppTraceIslandMode.AUTO,
    val showNetworkEvents: Boolean = true,
    val showErrorEventsOnly: Boolean = false,
    val showCrashAndAnrEvents: Boolean = true,
    val showDatabaseEvents: Boolean = true,
    val showAnalyticsEvents: Boolean = true,
    val showPerformanceWarnings: Boolean = true,
    val redactSensitiveData: Boolean = true,
    val autoCollapseDelayMs: Long = 4000L,
)
