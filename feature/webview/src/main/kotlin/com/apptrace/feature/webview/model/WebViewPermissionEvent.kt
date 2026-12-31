package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** WebChromeClient permission request event recorded for inspection. */
@Serializable
data class WebViewPermissionEvent(
    val id: String,
    val sessionId: String,
    val origin: String,
    val resources: List<String>,
    val decision: String,
    val timestampMs: Long = System.currentTimeMillis(),
)
