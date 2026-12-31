package com.apptrace.feature.webview.model

/**
 * How a WebView instance became known to [com.apptrace.feature.webview.engine.WebViewRegistry].
 */
enum class WebViewRegistrationMode {
    MANAGED,
    REGISTERED,
    DISCOVERED,
    DELEGATED,
    UNATTACHED,
}
