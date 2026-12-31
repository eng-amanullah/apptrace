package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Recorded lifecycle/navigation transition for a WebView session. */
@Serializable
data class WebViewNavigationEvent(
    val id: String,
    val sessionId: String,
    val eventType: String,
    val url: String,
    val statusNote: String = "",
    val durationMs: Long? = null,
    val timestampMs: Long = System.currentTimeMillis(),
)
