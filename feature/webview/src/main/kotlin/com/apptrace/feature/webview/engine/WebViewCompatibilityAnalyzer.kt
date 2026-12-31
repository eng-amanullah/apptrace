package com.apptrace.feature.webview.engine

import android.content.Context
import android.os.Build
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.apptrace.feature.webview.model.WebViewCompatibilityReport
import com.apptrace.feature.webview.model.WebViewFeatureStatus
import java.util.Locale

/**
 * Inspects Android System WebView provider metadata and `androidx.webkit` feature flags
 * to report exact runtime capabilities and OEM quirks honestly.
 */
object WebViewCompatibilityAnalyzer {

    private val trackedFeatures: List<Pair<String, String>> = listOf(
        WebViewFeature.WEB_MESSAGE_LISTENER to "Origin-restricted native JS messaging",
        WebViewFeature.DOCUMENT_START_SCRIPT to "Inject script before page scripts run",
        WebViewFeature.SAFE_BROWSING_ENABLE to "Google Safe Browsing protection",
        WebViewFeature.VISUAL_STATE_CALLBACK to "First-frame visual commit callbacks",
        WebViewFeature.WEB_RESOURCE_ERROR_GET_DESCRIPTION to "Detailed main/subframe load errors",
        WebViewFeature.RECEIVE_HTTP_ERROR to "HTTP 4xx/5xx error callbacks",
        WebViewFeature.POST_WEB_MESSAGE to "Structured WebMessage posting",
        WebViewFeature.FORCE_DARK to "Legacy algorithmic dark mode",
        WebViewFeature.ALGORITHMIC_DARKENING to "Modern Android 13+ algorithmic darkening",
        WebViewFeature.PROXY_OVERRIDE to "Process-wide WebView HTTP proxy override",
        WebViewFeature.GET_VARIATIONS_HEADER to "WebView Variations header inspection",
    )

    fun analyze(context: Context): WebViewCompatibilityReport {
        val pkgInfo = runCatching { WebViewCompat.getCurrentWebViewPackage(context) }.getOrNull()
        val packageName = pkgInfo?.packageName ?: "Unknown"
        val versionName = pkgInfo?.versionName ?: "Unknown"

        val features = trackedFeatures.map { (feature, note) ->
            val supported = runCatching { WebViewFeature.isFeatureSupported(feature) }.getOrDefault(false)
            WebViewFeatureStatus(featureName = feature, supported = supported, note = note)
        }

        val oemNotes = buildOemNotes(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            webViewPackage = packageName,
        )

        return WebViewCompatibilityReport(
            androidApiLevel = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            webViewPackage = packageName,
            webViewVersion = versionName,
            features = features,
            oemNotes = oemNotes,
        )
    }

    internal fun buildOemNotes(
        manufacturer: String,
        brand: String,
        apiLevel: Int,
        webViewPackage: String,
    ): List<String> {
        val notes = mutableListOf<String>()
        val vendor = "$manufacturer $brand".lowercase(Locale.US)
        if ("xiaomi" in vendor || "redmi" in vendor || "poco" in vendor) {
            notes.add("MIUI/HyperOS devices may aggressively apply system dark mode overrides or background WebView throttling.")
        }
        if ("samsung" in vendor) {
            notes.add("Samsung devices occasionally ship separate WebView updates; verify WebView provider version in Play Store.")
        }
        if (apiLevel < Build.VERSION_CODES.O) {
            notes.add("WebViewCompat.getCurrentWebViewPackage requires Chrome/WebView provider fallback on API < 26.")
        }
        if (webViewPackage == "Unknown") {
            notes.add("Could not resolve active WebView provider package; WebView may be disabled or updating.")
        }
        if (notes.isEmpty()) {
            notes.add("Standard Android System WebView behavior expected. Keep provider up to date for security patches.")
        }
        return notes
    }
}
