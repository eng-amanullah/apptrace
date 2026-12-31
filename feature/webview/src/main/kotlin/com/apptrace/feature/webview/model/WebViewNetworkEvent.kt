package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/**
 * Network request observed from a WebView via `shouldInterceptRequest` or opt-in JS fetch/XHR hook.
 */
@Serializable
data class WebViewNetworkEvent(
    val id: String,
    val sessionId: String,
    val method: String,
    val url: String,
    val source: String = "shouldInterceptRequest",
    val requestHeaders: Map<String, String> = emptyMap(),
    val statusCode: Int? = null,
    val mimeType: String = "",
    val durationMs: Long? = null,
    val isMainFrame: Boolean = false,
    val isMocked: Boolean = false,
    val matchedMockRuleId: String? = null,
    val error: String? = null,
    val requestBodyNote: String = "Unavailable in shouldInterceptRequest",
    val responseBodyPreview: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
)
