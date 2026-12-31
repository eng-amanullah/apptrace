package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** History record emitted whenever a WebView request hits a mock rule. */
@Serializable
data class WebViewMockExecution(
    val id: String,
    val sessionId: String,
    val ruleId: String,
    val method: String,
    val url: String,
    val statusCode: Int,
    val outcome: String,
    val delayMs: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis(),
)
