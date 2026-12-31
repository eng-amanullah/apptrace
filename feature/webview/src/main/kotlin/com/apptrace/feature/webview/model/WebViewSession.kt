package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/**
 * Snapshot representing a single discovered or registered WebView session.
 */
@Serializable
data class WebViewSession(
    val id: String,
    val label: String,
    val mode: WebViewRegistrationMode,
    val currentUrl: String = "",
    val title: String = "",
    val screenName: String = "",
    val isActive: Boolean = true,
    val isAttached: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val javaScriptEnabled: Boolean = false,
    val domStorageEnabled: Boolean = false,
    val allowFileAccess: Boolean = false,
    val allowContentAccess: Boolean = false,
    val mixedContentMode: Int = 0,
    val webContentsDebuggingEnabled: Boolean = false,
    val jsBridgeNames: List<String> = emptyList(),
    val webViewPackage: String = "",
    val webViewVersion: String = "",
    val registeredAtMs: Long = System.currentTimeMillis(),
    val lastActivityMs: Long = System.currentTimeMillis(),
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val jsHookInjected: Boolean = false,
    val capabilities: Map<String, WebViewSupportLevel> = emptyMap(),
)
