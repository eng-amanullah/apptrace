package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Risk severity level for a WebView security audit finding. */
@Serializable
enum class WebViewSecuritySeverity {
    HIGH,
    MEDIUM,
    LOW,
    INFO,
}

/** Result of inspecting a WebView's settings, SSL handling, or exposed JS bridges. */
@Serializable
data class WebViewSecurityFinding(
    val id: String,
    val sessionId: String,
    val ruleCode: String,
    val title: String,
    val description: String,
    val recommendation: String,
    val severity: WebViewSecuritySeverity,
    val supportLevel: WebViewSupportLevel = WebViewSupportLevel.REAL,
)
