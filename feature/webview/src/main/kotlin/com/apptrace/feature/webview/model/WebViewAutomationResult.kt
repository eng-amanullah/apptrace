package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Result of executing one [WebViewAutomationStep]. */
@Serializable
data class WebViewAutomationStepResult(
    val stepId: String,
    val stepLabel: String,
    val passed: Boolean,
    val detail: String,
)

/** Structured execution report produced after running a [WebViewAutomationScenario]. */
@Serializable
data class WebViewAutomationResult(
    val scenarioId: String,
    val scenarioName: String,
    val sessionId: String,
    val passed: Boolean,
    val durationMs: Long,
    val stepResults: List<WebViewAutomationStepResult>,
    val executedAtMs: Long = System.currentTimeMillis(),
)
