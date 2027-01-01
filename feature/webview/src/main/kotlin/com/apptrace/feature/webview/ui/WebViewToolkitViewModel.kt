package com.apptrace.feature.webview.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.webview.WebViewToolkit
import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolSection
import com.apptrace.feature.webview.contract.WebViewToolkitEffect
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.contract.WebViewToolkitState
import com.apptrace.feature.webview.engine.WebViewAutomationRunner
import com.apptrace.feature.webview.engine.WebViewDiagnosticExporter
import com.apptrace.feature.webview.engine.WebViewRegistry
import com.apptrace.feature.webview.model.WebViewCompatibilityReport
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewDomNode
import com.apptrace.feature.webview.model.WebViewMockRuleMeta
import com.apptrace.feature.webview.model.WebViewNavigationEvent
import com.apptrace.feature.webview.model.WebViewNetworkEvent
import com.apptrace.feature.webview.model.WebViewPerformanceMetrics
import com.apptrace.feature.webview.model.WebViewSecurityFinding
import com.apptrace.feature.webview.model.WebViewSession
import com.apptrace.feature.webview.model.WebViewStorageEntry
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * MVI ViewModel uniting [WebViewRegistry], [com.apptrace.feature.webview.engine.WebViewMockAdapter],
 * security audit, automation runner, and runtime compatibility reports.
 */
class WebViewToolkitViewModel : ViewModel() {
    private val mockAdapter = WebViewToolkit.mockAdapter()

    private val _state = MutableStateFlow(
        value = WebViewToolkitState(
            scenarios = WebViewAutomationRunner.defaultScenarios(),
            isMockStudioInstalled = WebViewToolkit.isMockWebsiteStudioInstalled(),
        ),
    )
    val state: StateFlow<WebViewToolkitState> = _state.asStateFlow()

    private val _effects = Channel<WebViewToolkitEffect>(capacity = Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        observeRegistry()
        observeMocks()
    }

    private fun observeRegistry() {
        viewModelScope.launch {
            combine(
                WebViewRegistry.captureEnabled,
                WebViewRegistry.sessions,
                WebViewRegistry.consoleEntries,
                WebViewRegistry.networkEvents,
                WebViewRegistry.navigationEvents,
            ) { capture, sessions, console, network, nav ->
                RegistryBatch(capture, sessions, console, network, nav)
            }.collect { batch ->
                _state.update { current ->
                    val resolvedId = current.selectedSessionId?.takeIf { id ->
                        batch.sessions.any { it.id == id }
                    } ?: batch.sessions.firstOrNull()?.id
                    current.copy(
                        captureEnabled = batch.capture,
                        sessions = batch.sessions,
                        selectedSessionId = resolvedId,
                        consoleEntries = batch.console,
                        networkEvents = batch.network,
                        navigationEvents = batch.nav,
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                WebViewRegistry.domSnapshots,
                WebViewRegistry.storageEntries,
                WebViewRegistry.securityFindings,
                WebViewRegistry.performanceMetrics,
            ) { doms, storage, security, perf ->
                InspectorBatch(doms, storage, security, perf)
            }.collect { batch ->
                _state.update { current ->
                    val sid = current.selectedSession?.id
                    current.copy(
                        domNodes = sid?.let { batch.doms[it] }.orEmpty(),
                        storageEntries = sid?.let { batch.storage[it] }.orEmpty(),
                        securityFindings = sid?.let { batch.security[it] }.orEmpty(),
                        performanceMetrics = sid?.let { batch.perf[it] },
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                WebViewRegistry.permissionEvents,
                WebViewRegistry.fileEvents,
                WebViewRegistry.bridgeEvents,
            ) { perms, files, bridge ->
                Triple(perms, files, bridge)
            }.collect { (perms, files, bridge) ->
                _state.update {
                    it.copy(
                        permissionEvents = perms,
                        fileEvents = files,
                        bridgeEvents = bridge,
                    )
                }
            }
        }
    }

    private fun observeMocks() {
        viewModelScope.launch {
            combine(
                mockAdapter.rules,
                mockAdapter.ruleMeta,
                mockAdapter.history,
            ) { rules, meta, history ->
                Triple(rules, meta, history)
            }.collect { (rules, meta, history) ->
                _state.update {
                    it.copy(
                        mockRules = rules,
                        mockRuleMeta = meta,
                        mockHistory = history,
                    )
                }
            }
        }
    }

    fun onEvent(
        event: WebViewToolkitEvent,
        compatibilityReportProvider: (() -> WebViewCompatibilityReport)? = null,
    ) {
        when (event) {
            is WebViewToolkitEvent.SelectMainTab -> {
                _state.update { it.copy(selectedMainTab = event.tab) }
                if (event.tab == WebViewMainTab.TOOLS && compatibilityReportProvider != null && _state.value.compatibilityReport == null) {
                    refreshCompatibility(compatibilityReportProvider)
                }
            }
            is WebViewToolkitEvent.SelectInspectorTab -> _state.update { it.copy(selectedInspectorTab = event.tab) }
            is WebViewToolkitEvent.SelectToolSection -> {
                _state.update { it.copy(selectedToolSection = event.section) }
                if (event.section == WebViewToolSection.COMPATIBILITY && compatibilityReportProvider != null) {
                    refreshCompatibility(compatibilityReportProvider)
                }
            }
            is WebViewToolkitEvent.SelectSession -> {
                val sid = event.sessionId
                _state.update { current ->
                    current.copy(
                        selectedSessionId = sid,
                        showSessionDetail = event.openDetails,
                        domNodes = WebViewRegistry.domSnapshots.value[sid].orEmpty(),
                        storageEntries = WebViewRegistry.storageEntries.value[sid].orEmpty(),
                        securityFindings = WebViewRegistry.securityFindings.value[sid].orEmpty(),
                        performanceMetrics = WebViewRegistry.performanceMetrics.value[sid],
                    )
                }
            }
            WebViewToolkitEvent.DismissSessionDetails -> _state.update { it.copy(showSessionDetail = false) }
            WebViewToolkitEvent.ToggleCapture -> {
                val next = !_state.value.captureEnabled
                WebViewRegistry.setCaptureEnabled(next)
            }
            WebViewToolkitEvent.ClearTelemetry -> WebViewRegistry.clearTelemetry()
            WebViewToolkitEvent.ScanHierarchy -> {
                val added = WebViewRegistry.scanViewHierarchy()
                val msg = if (added > 0) "Discovered $added new WebView(s)" else "View hierarchy scanned"
                _state.update { it.copy(statusBanner = msg) }
            }
            is WebViewToolkitEvent.AttachDelegates -> {
                val ok = WebViewRegistry.attachDelegates(sessionId = event.sessionId)
                _state.update {
                    it.copy(statusBanner = if (ok) "Delegates attached" else "WebView reference no longer alive")
                }
            }
            is WebViewToolkitEvent.DetachDelegates -> {
                WebViewRegistry.detachDelegates(sessionId = event.sessionId)
                _state.update { it.copy(statusBanner = "Delegates detached") }
            }
            is WebViewToolkitEvent.ReloadSession -> WebViewRegistry.reload(sessionId = event.sessionId)
            is WebViewToolkitEvent.InjectNetworkHook -> WebViewRegistry.injectNetworkObserver(sessionId = event.sessionId)
            is WebViewToolkitEvent.UpdateJsInput -> _state.update { it.copy(jsInput = event.value) }
            WebViewToolkitEvent.RunJsExpression -> {
                val sid = _state.value.selectedSession?.id ?: return
                val expr = _state.value.jsInput
                if (expr.isNotBlank()) {
                    WebViewRegistry.evaluateJs(sessionId = sid, script = expr)
                    _state.update { it.copy(jsInput = "") }
                }
            }
            WebViewToolkitEvent.RefreshDomSnapshot -> {
                val sid = _state.value.selectedSession?.id ?: return
                WebViewRegistry.captureDomSnapshot(sessionId = sid)
            }
            WebViewToolkitEvent.RefreshStorage -> {
                val sid = _state.value.selectedSession?.id ?: return
                WebViewRegistry.captureStorageSnapshot(sessionId = sid)
            }
            WebViewToolkitEvent.ClearCookies -> {
                val sid = _state.value.selectedSession?.id ?: return
                WebViewRegistry.clearCookiesForSession(sessionId = sid)
            }
            WebViewToolkitEvent.RunSecurityAudit -> {
                val sid = _state.value.selectedSession?.id ?: return
                WebViewRegistry.runSecurityAudit(sessionId = sid)
            }
            WebViewToolkitEvent.SamplePerformance -> {
                val sid = _state.value.selectedSession?.id ?: return
                WebViewRegistry.samplePerformance(sessionId = sid)
            }
            WebViewToolkitEvent.ShowMockEditor -> _state.update { it.copy(showMockEditor = true) }
            WebViewToolkitEvent.HideMockEditor -> _state.update { it.copy(showMockEditor = false) }
            is WebViewToolkitEvent.SaveMockRule -> {
                val ruleId = UUID.randomUUID().toString()
                val rule = MockRule(
                    id = ruleId,
                    method = event.method,
                    pathPattern = event.pathPattern.trim(),
                    statusCode = event.statusCode.coerceIn(100, 599),
                    delayMs = event.delayMs.coerceAtLeast(0L),
                    responseBody = event.responseBody.ifBlank { "{}" },
                    enabled = true,
                )
                val meta = WebViewMockRuleMeta(
                    ruleId = ruleId,
                    priority = event.priority,
                    simulateOffline = event.simulateOffline,
                )
                mockAdapter.saveRule(rule = rule, meta = meta)
                _state.update { it.copy(showMockEditor = false, statusBanner = "Saved mock rule") }
            }
            is WebViewToolkitEvent.ToggleMockRule -> mockAdapter.toggleRule(ruleId = event.ruleId)
            is WebViewToolkitEvent.DeleteMockRule -> mockAdapter.removeRule(ruleId = event.ruleId)
            is WebViewToolkitEvent.MockFromNetworkEvent -> {
                val rule = mockAdapter.createRuleFromUrl(url = event.url, method = event.method)
                mockAdapter.saveRule(rule = rule, meta = WebViewMockRuleMeta(ruleId = rule.id))
                _state.update { it.copy(selectedMainTab = WebViewMainTab.TOOLS, selectedToolSection = WebViewToolSection.MOCKS, statusBanner = "Mock created from request") }
            }
            is WebViewToolkitEvent.RunScenario -> {
                val session = _state.value.selectedSession ?: return
                val result = WebViewAutomationRunner.evaluate(
                    scenario = event.scenario,
                    session = session,
                    consoleEntries = _state.value.consoleEntries,
                    mockHistory = _state.value.mockHistory,
                    onEvalJs = { script -> WebViewRegistry.evaluateJs(session.id, script) },
                )
                _state.update { it.copy(lastAutomationResult = result) }
            }
            WebViewToolkitEvent.RefreshCompatibility -> {
                if (compatibilityReportProvider != null) refreshCompatibility(compatibilityReportProvider)
            }
            WebViewToolkitEvent.OpenSandbox -> _state.update { it.copy(showSandboxSheet = true) }
            WebViewToolkitEvent.CloseSandbox -> _state.update { it.copy(showSandboxSheet = false) }
            is WebViewToolkitEvent.UpdateSandboxUrl -> _state.update { it.copy(sandboxUrl = event.url) }
            WebViewToolkitEvent.ExportSnapshot -> {
                val current = _state.value
                val json = WebViewDiagnosticExporter.exportJson(
                    sessions = current.sessions,
                    consoleEntries = current.consoleEntries,
                    networkEvents = current.networkEvents,
                    securityFindings = current.securityFindings,
                    mockHistory = current.mockHistory,
                    compatibility = current.compatibilityReport,
                )
                viewModelScope.launch {
                    _effects.send(WebViewToolkitEffect.CopyText(label = "WebView Snapshot", text = json))
                }
            }
            WebViewToolkitEvent.OpenMockStudio -> {
                if (_state.value.isMockStudioInstalled) {
                    _state.update { it.copy(showMockStudioModal = true) }
                } else {
                    _state.update { it.copy(statusBanner = "Add :feature:mockstudio to enable Mock Website Studio") }
                }
            }
            WebViewToolkitEvent.CloseMockStudio -> _state.update { it.copy(showMockStudioModal = false) }
            WebViewToolkitEvent.ConsumeBanner -> _state.update { it.copy(statusBanner = null) }
        }
    }

    private fun refreshCompatibility(provider: () -> WebViewCompatibilityReport) {
        val report = provider()
        _state.update { it.copy(compatibilityReport = report) }
    }

    private data class RegistryBatch(
        val capture: Boolean,
        val sessions: List<WebViewSession>,
        val console: List<WebViewConsoleEntry>,
        val network: List<WebViewNetworkEvent>,
        val nav: List<WebViewNavigationEvent>,
    )

    private data class InspectorBatch(
        val doms: Map<String, List<WebViewDomNode>>,
        val storage: Map<String, List<WebViewStorageEntry>>,
        val security: Map<String, List<WebViewSecurityFinding>>,
        val perf: Map<String, WebViewPerformanceMetrics>,
    )
}
