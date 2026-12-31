package com.apptrace.feature.webview.contract

import com.apptrace.domain.model.MockRule
import com.apptrace.feature.webview.model.WebViewAutomationResult
import com.apptrace.feature.webview.model.WebViewAutomationScenario
import com.apptrace.feature.webview.model.WebViewCompatibilityReport
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import com.apptrace.feature.webview.model.WebViewDomNode
import com.apptrace.feature.webview.model.WebViewFileEvent
import com.apptrace.feature.webview.model.WebViewJsBridgeEvent
import com.apptrace.feature.webview.model.WebViewMockExecution
import com.apptrace.feature.webview.model.WebViewMockRuleMeta
import com.apptrace.feature.webview.model.WebViewNavigationEvent
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import com.apptrace.feature.webview.model.WebViewPerformanceMetrics
import com.apptrace.feature.webview.model.WebViewPermissionEvent
import com.apptrace.feature.webview.model.WebViewSecurityFinding
import com.apptrace.feature.webview.model.WebViewSecuritySeverity
import com.apptrace.feature.webview.model.WebViewSession
import com.apptrace.feature.webview.model.WebViewStorageEntry

/** Primary top-level bottom-bar tabs inside the WebView Toolkit (matching Stitch HTML spec 100%). */
enum class WebViewMainTab {
    DASHBOARD,
    DISCOVERY,
    INSPECTOR,
    TOOLS,
}

/** Sub-tabs inside the WebView Inspector view. */
enum class WebViewInspectorTab {
    OVERVIEW,
    CONSOLE,
    NETWORK,
    ELEMENTS,
    STORAGE,
    SECURITY,
    PERF,
    NAVIGATION,
}

/** Sub-sections inside the WebView Tools tab. */
enum class WebViewToolSection {
    MOCKS,
    // MOCK_SITE, // Commented out for now
    JS_BRIDGE,
    FILES_PERMISSIONS,
    AUTOMATION,
    COMPATIBILITY,
    SETTINGS,
}

/** Immutable UI state rendered by [com.apptrace.feature.webview.ui.WebViewToolkitContent]. */
data class WebViewToolkitState(
    val selectedMainTab: WebViewMainTab = WebViewMainTab.DASHBOARD,
    val selectedInspectorTab: WebViewInspectorTab = WebViewInspectorTab.CONSOLE,
    val selectedToolSection: WebViewToolSection = WebViewToolSection.JS_BRIDGE,
    val captureEnabled: Boolean = true,
    val sessions: List<WebViewSession> = emptyList(),
    val selectedSessionId: String? = null,
    val consoleEntries: List<WebViewConsoleEntry> = emptyList(),
    val networkEvents: List<WebViewNetworkEvent> = emptyList(),
    val navigationEvents: List<WebViewNavigationEvent> = emptyList(),
    val domNodes: List<WebViewDomNode> = emptyList(),
    val storageEntries: List<WebViewStorageEntry> = emptyList(),
    val securityFindings: List<WebViewSecurityFinding> = emptyList(),
    val performanceMetrics: WebViewPerformanceMetrics? = null,
    val permissionEvents: List<WebViewPermissionEvent> = emptyList(),
    val fileEvents: List<WebViewFileEvent> = emptyList(),
    val bridgeEvents: List<WebViewJsBridgeEvent> = emptyList(),
    val mockRules: List<MockRule> = emptyList(),
    val mockRuleMeta: Map<String, WebViewMockRuleMeta> = emptyMap(),
    val mockHistory: List<WebViewMockExecution> = emptyList(),
    val scenarios: List<WebViewAutomationScenario> = emptyList(),
    val lastAutomationResult: WebViewAutomationResult? = null,
    val compatibilityReport: WebViewCompatibilityReport? = null,
    val isMockStudioInstalled: Boolean = false,
    val showMockEditor: Boolean = false,
    val showSandboxSheet: Boolean = false,
    val showSessionDetail: Boolean = false,
    val showMockStudioModal: Boolean = false,
    val jsInput: String = "",
    val sandboxUrl: String = "https://example.com",
    val statusBanner: String? = null,
) {
    val selectedSession: WebViewSession?
        get() = sessions.firstOrNull { it.id == selectedSessionId } ?: sessions.firstOrNull()

    val consoleErrorCount: Int
        get() = consoleEntries.count { it.level == WebViewConsoleLevel.ERROR }

    val securityHighCount: Int
        get() = securityFindings.count { it.severity == WebViewSecuritySeverity.HIGH }
}

/** User intents handled by [com.apptrace.feature.webview.ui.WebViewToolkitViewModel]. */
sealed interface WebViewToolkitEvent {
    data class SelectMainTab(val tab: WebViewMainTab) : WebViewToolkitEvent
    data class SelectInspectorTab(val tab: WebViewInspectorTab) : WebViewToolkitEvent
    data class SelectToolSection(val section: WebViewToolSection) : WebViewToolkitEvent
    data class SelectSession(val sessionId: String, val openDetails: Boolean = false) : WebViewToolkitEvent
    data object DismissSessionDetails : WebViewToolkitEvent
    data object ToggleCapture : WebViewToolkitEvent
    data object ClearTelemetry : WebViewToolkitEvent
    data object ScanHierarchy : WebViewToolkitEvent
    data class AttachDelegates(val sessionId: String) : WebViewToolkitEvent
    data class DetachDelegates(val sessionId: String) : WebViewToolkitEvent
    data class ReloadSession(val sessionId: String) : WebViewToolkitEvent
    data class InjectNetworkHook(val sessionId: String) : WebViewToolkitEvent
    data class UpdateJsInput(val value: String) : WebViewToolkitEvent
    data object RunJsExpression : WebViewToolkitEvent
    data object RefreshDomSnapshot : WebViewToolkitEvent
    data object RefreshStorage : WebViewToolkitEvent
    data object ClearCookies : WebViewToolkitEvent
    data object RunSecurityAudit : WebViewToolkitEvent
    data object SamplePerformance : WebViewToolkitEvent
    data object ShowMockEditor : WebViewToolkitEvent
    data object HideMockEditor : WebViewToolkitEvent
    data class SaveMockRule(
        val method: String,
        val pathPattern: String,
        val statusCode: Int,
        val delayMs: Long,
        val priority: Int,
        val responseBody: String,
        val simulateOffline: Boolean,
    ) : WebViewToolkitEvent
    data class ToggleMockRule(val ruleId: String) : WebViewToolkitEvent
    data class DeleteMockRule(val ruleId: String) : WebViewToolkitEvent
    data class MockFromNetworkEvent(val url: String, val method: String) : WebViewToolkitEvent
    data class RunScenario(val scenario: WebViewAutomationScenario) : WebViewToolkitEvent
    data object RefreshCompatibility : WebViewToolkitEvent
    data object OpenSandbox : WebViewToolkitEvent
    data object CloseSandbox : WebViewToolkitEvent
    data class UpdateSandboxUrl(val url: String) : WebViewToolkitEvent
    data object ExportSnapshot : WebViewToolkitEvent
    data object OpenMockStudio : WebViewToolkitEvent
    data object CloseMockStudio : WebViewToolkitEvent
    data object ConsumeBanner : WebViewToolkitEvent
}

/** One-shot side effects emitted by [com.apptrace.feature.webview.ui.WebViewToolkitViewModel]. */
sealed interface WebViewToolkitEffect {
    data class CopyText(val label: String, val text: String) : WebViewToolkitEffect
    data class ShowMessage(val message: String) : WebViewToolkitEffect
}
