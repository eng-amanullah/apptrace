package com.apptrace.feature.webview.engine

import android.webkit.WebSettings
import com.apptrace.feature.webview.model.WebViewSecurityFinding
import com.apptrace.feature.webview.model.WebViewSecuritySeverity
import com.apptrace.feature.webview.model.WebViewSession
import com.apptrace.feature.webview.model.WebViewSupportLevel
import java.util.Locale
import java.util.UUID

/**
 * Inspects a [WebViewSession] for common Android WebView security misconfigurations
 * (file/content access, mixed content, cleartext HTTP, debuggable flags, JS bridges).
 */
object WebViewSecurityAnalyzer {

    fun analyze(session: WebViewSession): List<WebViewSecurityFinding> {
        val findings = mutableListOf<WebViewSecurityFinding>()

        if (session.javaScriptEnabled && session.allowFileAccess) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_FILE_ACCESS_WITH_JS",
                    title = "File access enabled with JavaScript",
                    description = "allowFileAccess=true combined with JavaScript can expose local app files to untrusted scripts.",
                    recommendation = "Disable allowFileAccess and serve local content through WebViewAssetLoader over virtual HTTPS.",
                    severity = WebViewSecuritySeverity.HIGH,
                ),
            )
        }

        if (session.allowContentAccess) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_CONTENT_ACCESS",
                    title = "Content provider access enabled",
                    description = "allowContentAccess=true lets the WebView read content:// URIs exposed by the app.",
                    recommendation = "Set allowContentAccess = false unless explicitly required by the screen.",
                    severity = WebViewSecuritySeverity.MEDIUM,
                ),
            )
        }

        if (session.mixedContentMode == WebSettings.MIXED_CONTENT_ALWAYS_ALLOW) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_MIXED_CONTENT_ALWAYS_ALLOW",
                    title = "Mixed HTTP/HTTPS content allowed",
                    description = "MIXED_CONTENT_ALWAYS_ALLOW permits HTTPS pages to load unencrypted HTTP subresources.",
                    recommendation = "Use MIXED_CONTENT_NEVER_ALLOW (or COMPATIBILITY_MODE only when unavoidable).",
                    severity = WebViewSecuritySeverity.HIGH,
                ),
            )
        }

        val urlLower = session.currentUrl.lowercase(Locale.US)
        if (urlLower.startsWith("http://") && !urlLower.startsWith("http://localhost") &&
            !urlLower.startsWith("http://127.0.0.1")
        ) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_CLEARTEXT_HTTP",
                    title = "Cleartext HTTP page loaded",
                    description = "Current URL uses HTTP without TLS transport encryption.",
                    recommendation = "Prefer HTTPS endpoints and enforce networkSecurityConfig cleartext restrictions.",
                    severity = WebViewSecuritySeverity.HIGH,
                ),
            )
        }

        if (session.jsBridgeNames.isNotEmpty()) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_JS_BRIDGE_EXPOSED",
                    title = "JavaScript bridge registered (${session.jsBridgeNames.joinToString()})",
                    description = "Native bridge interfaces can be called from loaded web content if not origin-restricted.",
                    recommendation = "Prefer WebViewCompat.addWebMessageListener with strict allowedOriginRules for production builds.",
                    severity = WebViewSecuritySeverity.MEDIUM,
                ),
            )
        }

        if (session.webContentsDebuggingEnabled) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_REMOTE_DEBUG_ENABLED",
                    title = "Remote WebContents debugging active",
                    description = "WebView.setWebContentsDebuggingEnabled(true) is fine in debug builds but must never ship in release.",
                    recommendation = "Guard setWebContentsDebuggingEnabled behind BuildConfig.DEBUG.",
                    severity = WebViewSecuritySeverity.INFO,
                ),
            )
        }

        if (findings.isEmpty()) {
            findings.add(
                WebViewSecurityFinding(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.id,
                    ruleCode = "WV_BASELINE_OK",
                    title = "No high-risk settings detected",
                    description = "Current WebSettings snapshot passed App Trace static baseline checks.",
                    recommendation = "Verify SSL error handlers still call handler.cancel() and keep WebView updated.",
                    severity = WebViewSecuritySeverity.LOW,
                    supportLevel = WebViewSupportLevel.REAL,
                ),
            )
        }

        return findings
    }
}
