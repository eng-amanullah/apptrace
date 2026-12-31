package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Recorded JavaScript bridge call or origin-validated WebMessage event. */
@Serializable
data class WebViewJsBridgeEvent(
    val id: String,
    val sessionId: String,
    val channelName: String,
    val direction: String,
    val origin: String = "",
    val payloadPreview: String = "",
    val allowed: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis(),
)
