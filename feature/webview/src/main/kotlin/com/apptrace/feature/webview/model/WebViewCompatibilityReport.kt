package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Single feature availability entry in [WebViewCompatibilityReport]. */
@Serializable
data class WebViewFeatureStatus(
    val featureName: String,
    val supported: Boolean,
    val note: String = "",
)

/** Runtime snapshot of the device's Android System WebView provider and feature support. */
@Serializable
data class WebViewCompatibilityReport(
    val androidApiLevel: Int,
    val manufacturer: String,
    val model: String,
    val webViewPackage: String,
    val webViewVersion: String,
    val features: List<WebViewFeatureStatus>,
    val oemNotes: List<String>,
    val generatedAtMs: Long = System.currentTimeMillis(),
)
