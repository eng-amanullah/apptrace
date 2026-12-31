package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Snapshot of page-load timings and JVM memory usage for a WebView session. */
@Serializable
data class WebViewPerformanceMetrics(
    val sessionId: String,
    val url: String = "",
    val pageLoadMs: Long? = null,
    val ttfbMs: Long? = null,
    val domContentLoadedMs: Long? = null,
    val resourceCount: Int? = null,
    val errorCount: Int = 0,
    val jvmUsedMb: Double = 0.0,
    val jvmMaxMb: Double = 0.0,
    val sampledAtMs: Long = System.currentTimeMillis(),
)
