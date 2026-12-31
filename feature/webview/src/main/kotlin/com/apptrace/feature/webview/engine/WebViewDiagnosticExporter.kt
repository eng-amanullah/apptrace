package com.apptrace.feature.webview.engine

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.feature.webview.model.WebViewCompatibilityReport
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewMockExecution
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import com.apptrace.feature.webview.model.WebViewSecurityFinding
import com.apptrace.feature.webview.model.WebViewSession
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class WebViewDiagnosticSnapshot(
    val sessions: List<WebViewSession>,
    val consoleEntries: List<WebViewConsoleEntry>,
    val networkEvents: List<WebViewNetworkEvent>,
    val securityFindings: List<WebViewSecurityFinding>,
    val mockHistory: List<WebViewMockExecution>,
    val compatibility: WebViewCompatibilityReport?,
)

/**
 * Exports a redacted JSON diagnostic snapshot of WebView sessions, telemetry,
 * security findings, and compatibility status reusing [AppTraceConfig] sanitization.
 */
object WebViewDiagnosticExporter {
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun exportJson(
        sessions: List<WebViewSession>,
        consoleEntries: List<WebViewConsoleEntry>,
        networkEvents: List<WebViewNetworkEvent>,
        securityFindings: List<WebViewSecurityFinding>,
        mockHistory: List<WebViewMockExecution>,
        compatibility: WebViewCompatibilityReport?,
        config: AppTraceConfig = AppTraceConfig(),
    ): String {
        val redactedNetwork = networkEvents.map { event ->
            event.copy(
                url = config.sanitizeUrl(url = event.url),
                requestHeaders = config.sanitizeHeaders(headers = event.requestHeaders),
            )
        }
        val redactedSessions = sessions.map { session ->
            session.copy(currentUrl = config.sanitizeUrl(url = session.currentUrl))
        }
        val snapshot = WebViewDiagnosticSnapshot(
            sessions = redactedSessions,
            consoleEntries = consoleEntries,
            networkEvents = redactedNetwork,
            securityFindings = securityFindings,
            mockHistory = mockHistory,
            compatibility = compatibility,
        )
        return prettyJson.encodeToString(value = snapshot)
    }
}
