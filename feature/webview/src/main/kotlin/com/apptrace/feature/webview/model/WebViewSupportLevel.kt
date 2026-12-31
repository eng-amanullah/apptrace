package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/**
 * Honest classification of how a WebView Toolkit capability is backed on Android.
 */
@Serializable
enum class WebViewSupportLevel {
    REAL,
    MOCKED,
    SIMULATED,
    UNSUPPORTED,
}
