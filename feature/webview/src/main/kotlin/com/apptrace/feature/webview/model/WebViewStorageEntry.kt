package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Storage bucket captured for a WebView session. */
@Serializable
enum class WebViewStorageType {
    COOKIE,
    LOCAL_STORAGE,
    SESSION_STORAGE,
    INDEXED_DB,
    CACHE_STORAGE,
}

/** Single key/value entry inside WebView storage or cookies. */
@Serializable
data class WebViewStorageEntry(
    val id: String,
    val sessionId: String,
    val type: WebViewStorageType,
    val key: String,
    val value: String,
    val origin: String = "",
    val isRedacted: Boolean = false,
)
