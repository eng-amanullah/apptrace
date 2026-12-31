package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** File chooser or download request triggered inside a WebView. */
@Serializable
data class WebViewFileEvent(
    val id: String,
    val sessionId: String,
    val kind: String,
    val detail: String,
    val mimeType: String = "",
    val status: String = "RECORDED",
    val timestampMs: Long = System.currentTimeMillis(),
)
