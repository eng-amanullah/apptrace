package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Severity level of a captured WebView console message or evaluation result. */
@Serializable
enum class WebViewConsoleLevel {
    LOG,
    DEBUG,
    INFO,
    WARN,
    ERROR,
    RESULT,
}

/** Captured console message from a WebView via `WebChromeClient.onConsoleMessage` or JS eval. */
@Serializable
data class WebViewConsoleEntry(
    val id: String,
    val sessionId: String,
    val level: WebViewConsoleLevel,
    val message: String,
    val sourceId: String = "",
    val lineNumber: Int = 0,
    val timestampMs: Long = System.currentTimeMillis(),
)
