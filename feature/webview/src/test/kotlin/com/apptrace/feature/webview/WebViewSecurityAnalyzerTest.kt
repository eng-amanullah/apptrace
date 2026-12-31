package com.apptrace.feature.webview

import android.webkit.WebSettings
import com.apptrace.feature.webview.engine.WebViewSecurityAnalyzer
import com.apptrace.feature.webview.model.WebViewRegistrationMode
import com.apptrace.feature.webview.model.WebViewSecuritySeverity
import com.apptrace.feature.webview.model.WebViewSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests covering security rule analysis in [WebViewSecurityAnalyzer].
 */
class WebViewSecurityAnalyzerTest {

    @Test
    fun analyze_flagsInsecureMixedContentAndFileAccess() {
        val session = WebViewSession(
            id = "test_sec",
            label = "Test WV",
            mode = WebViewRegistrationMode.REGISTERED,
        ).copy(
            currentUrl = "http://insecure-http.com",
            javaScriptEnabled = true,
            allowFileAccess = true,
            allowContentAccess = true,
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW,
            jsBridgeNames = listOf("AndroidNativeBridge"),
            webContentsDebuggingEnabled = true,
        )

        val findings = WebViewSecurityAnalyzer.analyze(session)
        val ruleCodes = findings.map { it.ruleCode }
        assertTrue("Rule codes: $ruleCodes", findings.any { it.ruleCode.startsWith("WV_") && it.ruleCode != "WV_BASELINE_OK" })

        val bridgeFinding = findings.firstOrNull { it.ruleCode == "WV_JS_BRIDGE_EXPOSED" }
        assertTrue(bridgeFinding != null)
        assertEquals(WebViewSecuritySeverity.MEDIUM, bridgeFinding?.severity)
    }

    @Test
    fun analyze_passesSecureConfiguration() {
        val secureSession = WebViewSession(
            id = "secure_sec",
            label = "Secure WV",
            mode = WebViewRegistrationMode.MANAGED,
            currentUrl = "https://secure-site.com",
            title = "",
            screenName = "",
            isActive = true,
            isAttached = true,
            isLoading = false,
            progress = 100,
            javaScriptEnabled = false,
            domStorageEnabled = false,
            allowFileAccess = false,
            allowContentAccess = false,
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW,
            jsBridgeNames = emptyList(),
            webViewPackage = "com.google.android.webview",
            webViewVersion = "120.0",
            registeredAtMs = System.currentTimeMillis(),
            lastActivityMs = System.currentTimeMillis(),
        )

        val findings = WebViewSecurityAnalyzer.analyze(secureSession)
        val highOrMedium = findings.filter { it.severity == WebViewSecuritySeverity.HIGH || it.severity == WebViewSecuritySeverity.MEDIUM }
        assertTrue(highOrMedium.isEmpty())
    }
}
