package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Flattened or hierarchical node from an opt-in DOM snapshot. */
@Serializable
data class WebViewDomNode(
    val id: String,
    val tag: String,
    val depth: Int = 0,
    val domId: String = "",
    val className: String = "",
    val textPreview: String = "",
    val attributes: Map<String, String> = emptyMap(),
)
