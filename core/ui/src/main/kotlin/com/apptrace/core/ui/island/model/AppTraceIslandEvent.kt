package com.apptrace.core.ui.island.model

/**
 * Aggregated event model delivered to the Dynamic Island interface for developer inspection.
 */
data class AppTraceIslandEvent(
    val id: String,
    val category: AppTraceIslandCategory,
    val priority: AppTraceIslandEventPriority,
    val title: String,
    val subtitle: String,
    val statusCode: Int? = null,
    val durationMs: Long? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val targetLogId: String? = null,
    val targetEventId: String? = null,
)
